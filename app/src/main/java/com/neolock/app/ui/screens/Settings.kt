package com.neolock.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.neolock.app.AppViewModel
import com.neolock.app.Route
import com.neolock.app.data.AutofillHelper
import com.neolock.app.data.BiometricHelper
import com.neolock.app.data.Strength
import com.neolock.app.ui.GhostButton
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassSwitch
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.IconWell
import com.neolock.app.ui.PrimaryButton
import com.neolock.app.ui.ScreenFrame
import com.neolock.app.ui.SectionLabel
import com.neolock.app.ui.StrengthMeter
import com.neolock.app.ui.theme.DarkNeoPalette
import com.neolock.app.ui.theme.LightNeoPalette
import com.neolock.app.ui.theme.NeoSans
import com.neolock.app.ui.theme.NeoTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val LOCK_OPTIONS = listOf(
    0 to "As soon as I leave the app",
    30 to "After 30 seconds",
    60 to "After 1 minute",
    120 to "After 2 minutes",
    300 to "After 5 minutes",
    900 to "After 15 minutes",
)
private val CLIP_OPTIONS = listOf(
    15 to "15 seconds", 30 to "30 seconds", 60 to "1 minute", 120 to "2 minutes", 0 to "Never",
)

@Composable
private fun AppearanceCard(
    lightMode: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    val c = NeoTheme.colors
    GlassCard(
        Modifier.fillMaxWidth(),
        corner = 22.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IconWell(vector = Icons.Rounded.Palette, tint = c.OrangeBright, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    "Appearance",
                    color = c.TextPrimary,
                    fontFamily = NeoSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (lightMode) "Light mode active" else "Dark mode active (default)",
                    color = c.TextSecondary,
                    fontFamily = NeoSans,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ThemeOptionTile(
                label = "Dark mode",
                subtitle = "Obsidian",
                icon = Icons.Rounded.DarkMode,
                previewBg = DarkNeoPalette.Bg0,
                previewCard = DarkNeoPalette.SurfaceRaisedTop,
                previewAccent = DarkNeoPalette.Orange,
                selected = !lightMode,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(false) },
            )
            ThemeOptionTile(
                label = "Light mode",
                subtitle = "Porcelain",
                icon = Icons.Rounded.LightMode,
                previewBg = LightNeoPalette.Bg0,
                previewCard = LightNeoPalette.Surface,
                previewAccent = LightNeoPalette.Orange,
                selected = lightMode,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(true) },
            )
        }
    }
}

@Composable
private fun AutofillCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    val c = NeoTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var systemActive by remember { mutableStateOf(AutofillHelper.isSystemServiceEnabled(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                systemActive = AutofillHelper.isSystemServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val active = enabled && systemActive
    val subtitle = when {
        active -> "Active · Neolock will suggest saved logins in apps & browsers"
        enabled && !systemActive -> "Tap to select Neolock as your phone’s autofill service"
        else -> "Suggest and fill logins without opening or copying from Neolock"
    }

    GlassCard(
        Modifier.fillMaxWidth(),
        corner = 22.dp,
        onClick = {
            if (enabled && !systemActive) onOpenSystemSettings() else onToggle(!enabled)
        },
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IconWell(
                vector = Icons.Rounded.Password,
                tint = if (active) c.Mint else c.OrangeBright,
                size = 40.dp,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "Auto fill",
                    color = c.TextPrimary,
                    fontFamily = NeoSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    color = if (enabled && !systemActive) c.Amber else c.TextSecondary,
                    fontFamily = NeoSans,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                )
            }
            GlassSwitch(enabled, onToggle)
        }
    }
}

@Composable
private fun ThemeOptionTile(
    label: String,
    subtitle: String,
    icon: ImageVector,
    previewBg: Color,
    previewCard: Color,
    previewAccent: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = NeoTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = if (selected) {
        Brush.verticalGradient(listOf(c.Orange.copy(alpha = if (c.isDark) 0.20f else 0.12f), c.SurfaceInset))
    } else {
        Brush.verticalGradient(listOf(c.SurfaceInset, c.SurfaceInsetDeep))
    }
    Column(
        modifier
            .clip(shape)
            .background(bgBrush)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) c.Orange else c.PickerUnselectedBorder,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Mini live UI swatch showing canvas, card, and orange accent
        Box(
            Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(previewBg)
                .border(0.8.dp, c.PickerUnselectedBorder, RoundedCornerShape(10.dp))
                .padding(7.dp),
        ) {
            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(previewAccent.copy(alpha = 0.22f))
                        .border(1.dp, previewAccent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = previewAccent, modifier = Modifier.size(12.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(previewCard)
                    )
                    Box(
                        Modifier
                            .fillMaxWidth(0.62f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(previewAccent.copy(alpha = 0.72f))
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    color = c.TextPrimary,
                    fontFamily = NeoSans,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                )
                Text(
                    subtitle,
                    color = c.TextTertiary,
                    fontFamily = NeoSans,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
            if (selected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = c.OrangeBright,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .border(1.4.dp, c.TextTertiary.copy(alpha = 0.55f), CircleShape)
                )
            }
        }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val c = NeoTheme.colors
    val resolvedTint = if (tint == Color.Unspecified) c.OrangeBright else tint
    GlassCard(
        Modifier.fillMaxWidth(),
        corner = 22.dp,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IconWell(vector = icon, tint = resolvedTint, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = if (resolvedTint == c.Danger) c.Danger else c.TextPrimary,
                    fontFamily = NeoSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        subtitle,
                        color = c.TextSecondary,
                        fontFamily = NeoSans,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                    )
                }
            }
            trailing()
        }
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = NeoTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.SurfaceDialog,
        title = { Text(title, color = c.TextPrimary, fontFamily = NeoSans, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                options.forEach { (v, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSelect(v) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = v == selected,
                            onClick = { onSelect(v) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = c.Orange,
                                unselectedColor = c.TextTertiary,
                            ),
                        )
                        Text(label, color = c.TextPrimary, fontFamily = NeoSans, fontSize = 14.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = c.TextSecondary) } },
    )
}

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val c = NeoTheme.colors
    val s = vm.settings
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    var lockDialog by remember { mutableStateOf(false) }
    var clipDialog by remember { mutableStateOf(false) }
    var resetDialog by remember { mutableStateOf(false) }
    var xmlWarn by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }

    val stamp = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }

    val backupOut = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val restoreIn = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = uri
    }
    val xmlOut = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/xml")) { uri ->
        if (uri != null) vm.exportXml(uri)
    }
    val xmlIn = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importXml(uri)
    }

    var autofillHelp by remember { mutableStateOf(false) }
    if (autofillHelp) AlertDialog(
        onDismissRequest = { autofillHelp = false },
        title = { androidx.compose.material3.Text("Set up Autofill") },
        text = {
            androidx.compose.material3.Text(
                "1. On your phone: in Passwords, passkeys & autofill, change the service to Neolock. " +
                    "Menu names vary by phone.\n\n" +
                    "2. Chrome: Settings > Autofill services > Autofill using another service, then restart Chrome.\n\n" +
                    "3. Brave and other browsers: open the browser’s Settings, find Autofill or Passwords, " +
                    "and choose another service if offered.\n\n" +
                    "4. Firefox: in Settings, open Passwords and turn on autofill if it is off.",
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                autofillHelp = false
                if (!AutofillHelper.isSystemServiceEnabled(context)) {
                    vm.suppressNextLock()
                    AutofillHelper.openSystemAutofillSettings(context)
                }
            }) { androidx.compose.material3.Text("Continue") }
        },
    )

    ScreenFrame("Settings", { vm.back() }) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionLabel("Appearance")
            AppearanceCard(
                lightMode = s.lightMode,
                onSelect = { isLight -> vm.updateSettings(s.copy(lightMode = isLight)) },
            )

            SectionLabel("Autofill")
            AutofillCard(
                enabled = s.autofillEnabled,
                onToggle = { on ->
                    vm.updateSettings(s.copy(autofillEnabled = on))
                    if (on) {
                        if (AutofillHelper.isSupported(context)) {
                            autofillHelp = true
                        } else {
                            vm.showToast("Autofill is not supported on this device")
                        }
                    } else {
                        AutofillHelper.disableSystemAutofill(context)
                        vm.showToast("Autofill turned off")
                    }
                },
                onOpenSystemSettings = {
                    vm.suppressNextLock()
                    AutofillHelper.openSystemAutofillSettings(context)
                },
            )

            SectionLabel("Security")
            SettingRow(
                Icons.Rounded.Timer, "Auto‑lock",
                LOCK_OPTIONS.first { it.first == s.lockSec }.second,
                onClick = { lockDialog = true },
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.TextTertiary, modifier = Modifier.size(20.dp))
            }
            SettingRow(
                Icons.Rounded.ContentPaste, "Clear clipboard",
                "Copied secrets vanish " + (CLIP_OPTIONS.first { it.first == s.clipSec }.second.let { if (s.clipSec == 0) "never" else "after $it" }),
                onClick = { clipDialog = true },
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.TextTertiary, modifier = Modifier.size(20.dp))
            }
            SettingRow(
                Icons.Rounded.ScreenLockPortrait, "Block screenshots",
                "Hides Neolock in recent apps and screen recordings",
                tint = c.Mint,
                onClick = { vm.updateSettings(s.copy(blockScreenshots = !s.blockScreenshots)) },
            ) {
                GlassSwitch(s.blockScreenshots) { vm.updateSettings(s.copy(blockScreenshots = it)) }
            }
            if (vm.biometricAvailable() && activity != null) {
                val toggle: (Boolean) -> Unit = { on ->
                    if (!on) vm.disableBiometric() else {
                        val cipher = vm.biometricEnableCipher()
                        if (cipher != null) {
                            vm.suppressNextLock()
                            BiometricHelper.prompt(
                                activity, "Enable biometric unlock", "Confirm to protect your vault key", cipher,
                                onSuccess = { vm.finishBiometricEnable(it) },
                                onError = { vm.showToast(it) },
                            )
                        }
                    }
                }
                SettingRow(
                    Icons.Rounded.Fingerprint, "Biometric unlock",
                    "Unlock with fingerprint or face",
                    tint = c.Mint,
                    onClick = { toggle(!s.biometric) },
                ) { GlassSwitch(s.biometric, toggle) }
            }
            SettingRow(
                Icons.Rounded.Key, "Change master password", null,
                onClick = { vm.navigate(Route.ChangePassword) },
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.TextTertiary, modifier = Modifier.size(20.dp))
            }
            RecoveryCard(vm)

            SectionLabel("Display")
            SettingRow(
                Icons.Rounded.SortByAlpha, "Sort groups A–Z",
                "Otherwise groups stay in creation order",
                onClick = { vm.updateSettings(s.copy(alphaGroups = !s.alphaGroups)) },
            ) {
                GlassSwitch(s.alphaGroups) { vm.updateSettings(s.copy(alphaGroups = it)) }
            }
            SettingRow(
                Icons.Rounded.SortByAlpha, "Sort items A–Z",
                "Turn off to arrange items by long-press and drag",
                onClick = { vm.updateSettings(s.copy(alphaEntries = !s.alphaEntries)) },
            ) {
                GlassSwitch(s.alphaEntries) { vm.updateSettings(s.copy(alphaEntries = it)) }
            }
            SettingRow(
                Icons.Rounded.SortByAlpha, "Sort fields A–Z",
                "Applies when viewing an item",
                onClick = { vm.updateSettings(s.copy(alphaFields = !s.alphaFields)) },
            ) {
                GlassSwitch(s.alphaFields) { vm.updateSettings(s.copy(alphaFields = it)) }
            }

            SectionLabel("Backup & transfer")
            SettingRow(
                Icons.Rounded.Backup, "Export encrypted backup",
                "Same master password protects the file",
                onClick = { vm.suppressNextLock(); backupOut.launch("neolock-backup-$stamp.nlk") },
            )
            SettingRow(
                Icons.Rounded.Restore, "Restore encrypted backup",
                "Replaces everything in this vault",
                onClick = { vm.suppressNextLock(); restoreIn.launch(arrayOf("*/*")) },
            )
            SettingRow(
                Icons.Rounded.Upload, "Export XML (unencrypted)",
                "Wallet-compatible groups, fields and items",
                tint = c.Amber,
                onClick = { xmlWarn = true },
            )
            SettingRow(
                Icons.Rounded.Download, "Import XML",
                "Wallet XML: adds groups, fields and items",
                onClick = { vm.suppressNextLock(); xmlIn.launch(arrayOf("text/xml", "application/xml", "*/*")) },
            )

            DriveBackupCard(vm)

            SectionLabel("About")
            SettingRow(
                Icons.Rounded.Info, "Help & about", null,
                onClick = { vm.navigate(Route.Help) },
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.TextTertiary, modifier = Modifier.size(20.dp))
            }

            SectionLabel("Danger zone")
            SettingRow(
                Icons.Rounded.DeleteForever, "Reset vault",
                "Permanently delete everything on this device",
                tint = c.Danger,
                onClick = { resetDialog = true },
            )
            Spacer(Modifier.height(32.dp))
        }
    }

    if (lockDialog) ChoiceDialog(
        "Auto‑lock", LOCK_OPTIONS, s.lockSec,
        { vm.updateSettings(s.copy(lockSec = it)); lockDialog = false }, { lockDialog = false },
    )
    if (clipDialog) ChoiceDialog(
        "Clear clipboard", CLIP_OPTIONS, s.clipSec,
        { vm.updateSettings(s.copy(clipSec = it)); clipDialog = false }, { clipDialog = false },
    )

    if (xmlWarn) AlertDialog(
        onDismissRequest = { xmlWarn = false },
        containerColor = c.SurfaceDialog,
        title = { Text("Export unencrypted XML?", color = c.TextPrimary, fontFamily = NeoSans, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "The file will contain every password in plain text. Store it somewhere safe and delete it after use.",
                color = c.TextSecondary, fontFamily = NeoSans,
            )
        },
        confirmButton = {
            TextButton(onClick = { xmlWarn = false; vm.suppressNextLock(); xmlOut.launch("neolock-export-$stamp.xml") }) {
                Text("Export", color = c.Amber, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = { xmlWarn = false }) { Text("Cancel", color = c.TextSecondary) } },
    )

    if (resetDialog) AlertDialog(
        onDismissRequest = { resetDialog = false },
        containerColor = c.SurfaceDialog,
        title = { Text("Reset vault?", color = c.TextPrimary, fontFamily = NeoSans, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "This permanently deletes all groups and items on this device. Export a backup first if you might need them.",
                color = c.TextSecondary, fontFamily = NeoSans,
            )
        },
        confirmButton = {
            TextButton(onClick = { resetDialog = false; vm.resetVault() }) {
                Text("Delete everything", color = c.Danger, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = { resetDialog = false }) { Text("Cancel", color = c.TextSecondary) } },
    )

    pendingRestore?.let { uri ->
        RestoreDialog(vm, "This replaces your current vault.", { pendingRestore = null }) { s, r, n -> vm.restoreBackup(uri, s, r, n) }
    }
}

@Composable
fun ChangePasswordScreen(vm: AppViewModel) {
    val c = NeoTheme.colors
    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var bioOk by remember { mutableStateOf(false) }
    val activity = LocalContext.current as? FragmentActivity
    val valid = (bioOk || old.isNotEmpty()) && new.length >= 8 && new == confirm

    fun reauth() {
        val act = activity ?: return
        val cipher = vm.biometricUnlockCipher() ?: return
        vm.suppressNextLock()
        BiometricHelper.prompt(
            act, "Confirm it's you", "Needed to set a new master password", cipher,
            onSuccess = { if (vm.finishBiometricReauth(it)) bioOk = true else vm.showToast("Biometric check failed") },
            onError = { vm.showToast(it) },
        )
    }

    ScreenFrame("Change master password", { vm.back() }) {
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!bioOk) GlassTextField(old, { old = it }, "Current master password", password = true)
            if (!bioOk && vm.settings.biometric && activity != null) {
                GhostButton("Forgot it? Confirm with biometrics", { reauth() }, icon = Icons.Rounded.Fingerprint)
            }
            if (bioOk) {
                Text(
                    "Confirmed with biometrics. Choose a new master password.",
                    color = c.Mint,
                    fontFamily = NeoSans,
                    fontSize = 13.sp,
                )
            }
            GlassTextField(new, { new = it }, "New master password", password = true)
            if (new.isNotEmpty()) StrengthMeter(Strength.level(new), Modifier.fillMaxWidth())
            GlassTextField(
                confirm, { confirm = it }, "Confirm new password", password = true,
                imeAction = ImeAction.Done, isError = confirm.isNotEmpty() && confirm != new,
            )
            Text(
                "Your vault is re‑encrypted with a new key and you get a new recovery key to write down. " +
                    "Biometric unlock will be switched off and can be re‑enabled in Settings.",
                color = c.TextSecondary,
                fontFamily = NeoSans,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
            Spacer(Modifier.height(4.dp))
            PrimaryButton(
                "Change password",
                enabled = valid,
                loading = vm.busy,
                onClick = { vm.changeMasterPassword(if (bioOk) null else old.toCharArray(), new.toCharArray()) },
            )
            Spacer(Modifier.height(32.dp).navigationBarsPadding())
        }
    }
}
