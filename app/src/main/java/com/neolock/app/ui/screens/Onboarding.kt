package com.neolock.app.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.Identity
import com.neolock.app.data.DriveBackup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.neolock.app.AppViewModel
import com.neolock.app.data.BiometricHelper
import com.neolock.app.data.Strength
import com.neolock.app.ui.GhostButton
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassSwitch
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.NeoLogo
import com.neolock.app.ui.PrimaryButton
import com.neolock.app.ui.StrengthMeter
import com.neolock.app.ui.theme.BrandBrush
import com.neolock.app.ui.theme.NeoColors

@Composable
fun OnboardingScreen(vm: AppViewModel) {
    var step by remember { mutableIntStateOf(0) }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var defaults by remember { mutableStateOf(true) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    var pickSource by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val driveConsent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        try {
            check(result.resultCode == Activity.RESULT_OK) { "Sign-in cancelled" }
            val token = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(result.data).accessToken
            vm.fetchDriveBackup(checkNotNull(token) { "No access granted" })
        } catch (e: Exception) {
            vm.showToast("Google sign-in failed: ${e.message}")
        }
    }

    fun fromDrive() {
        Identity.getAuthorizationClient(context).authorize(DriveBackup.request)
            .addOnSuccessListener { auth ->
                val pending = auth.pendingIntent
                val token = auth.accessToken
                if (auth.hasResolution() && pending != null) {
                    vm.suppressNextLock()
                    driveConsent.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                } else if (token != null) vm.fetchDriveBackup(token)
            }
            .addOnFailureListener { vm.showToast("Google sign-in failed: ${it.message}") }
    }

    BackHandler(enabled = step > 0 && !vm.busy) { step -= 1 }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = uri
    }

    AnimatedContent(
        targetState = step,
        transitionSpec = {
            if (targetState > initialState)
                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
            else
                (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
        },
        label = "onboarding",
    ) { s ->
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (s) {
                0 -> WelcomeStep(
                    onStart = { step = 1 },
                    onRestore = { pickSource = true },
                )
                1 -> PasswordStep(
                    password = password,
                    confirm = confirm,
                    onPassword = { password = it },
                    onConfirm = { confirm = it },
                    onNext = { step = 2 },
                )
                else -> FinishStep(
                    defaults = defaults,
                    onDefaults = { defaults = it },
                    busy = vm.busy,
                    onCreate = { vm.createVault(password.toCharArray(), defaults) },
                )
            }
        }
    }

    pendingRestore?.let { uri ->
        RestoreDialog(vm, "Restore a backup from this phone.", { pendingRestore = null }) { s, r, n -> vm.restoreBackup(uri, s, r, n) }
    }

    vm.driveBackup?.let { f ->
        RestoreDialog(vm, "Latest Google Drive backup: ${f.name}.", { vm.clearDriveBackup() }) { s, r, n -> vm.restoreBytes(f.bytes, s, r, n) }
    }

    if (pickSource) {
        AlertDialog(
            onDismissRequest = { pickSource = false },
            containerColor = NeoColors.Surface,
            title = { Text("Restore backup", color = NeoColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton("From internal storage", {
                        pickSource = false; vm.suppressNextLock(); picker.launch(arrayOf("*/*"))
                    }, icon = Icons.Rounded.Backup)
                    GhostButton("From Google Drive", { pickSource = false; fromDrive() }, icon = Icons.Rounded.Backup)
                    Text("Google Drive: sign in and the newest backup in your Neolock_Backup folder is downloaded.",
                        color = NeoColors.TextSecondary, fontSize = 13.sp)
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pickSource = false }) { Text("Cancel", color = NeoColors.TextSecondary) } },
        )
    }
}

@Composable
private fun WelcomeStep(onStart: () -> Unit, onRestore: () -> Unit) {
    Spacer(Modifier.height(28.dp))
    NeoLogo(132.dp)
    Spacer(Modifier.height(8.dp))
    Text(
        "Neolock",
        style = androidx.compose.material3.MaterialTheme.typography.displaySmall.copy(brush = BrandBrush),
        fontWeight = FontWeight.ExtraBold,
    )
    Text(
        "Your passwords, sealed on this device.",
        color = NeoColors.TextSecondary,
        fontSize = 16.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 6.dp),
    )
    Spacer(Modifier.height(28.dp))
    GlassCard(Modifier.fillMaxWidth()) {
        Feature(Icons.Rounded.Shield, "AES‑256 encryption", "Vault sealed with a key derived from your master password.")
        Spacer(Modifier.height(14.dp))
        Feature(Icons.Rounded.VisibilityOff, "Offline by default", "No ads or tracking. Google Drive backup is optional.")
        Spacer(Modifier.height(14.dp))
        Feature(Icons.Rounded.Fingerprint, "Biometric unlock", "Optional fingerprint or face unlock after setup.")
        Spacer(Modifier.height(14.dp))
        Feature(Icons.Rounded.Backup, "Portable backups", "Export an encrypted backup and restore it anywhere.")
    }
    Spacer(Modifier.height(28.dp))
    PrimaryButton("Create my vault", onStart, icon = Icons.Rounded.Lock)
    Spacer(Modifier.height(12.dp))
    GhostButton("Restore from backup", onRestore, icon = Icons.Rounded.Backup)
}

@Composable
private fun Feature(icon: ImageVector, title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = NeoColors.Cyan, modifier = Modifier.width(26.dp).height(26.dp))
        Column {
            Text(title, color = NeoColors.TextPrimary, fontWeight = FontWeight.SemiBold)
            Text(body, color = NeoColors.TextSecondary, fontSize = 13.sp)
        }
    }
}

@Composable
private fun PasswordStep(
    password: String,
    confirm: String,
    onPassword: (String) -> Unit,
    onConfirm: (String) -> Unit,
    onNext: () -> Unit,
) {
    val level = Strength.level(password)
    val valid = password.length >= 8 && password == confirm
    Spacer(Modifier.height(24.dp))
    Icon(Icons.Rounded.Key, null, tint = NeoColors.Cyan, modifier = Modifier.width(48.dp).height(48.dp))
    Spacer(Modifier.height(12.dp))
    Text("Choose a master password", color = NeoColors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    Text(
        "It unlocks everything. Use a long passphrase you will remember.",
        color = NeoColors.TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
    )
    GlassTextField(password, onPassword, "Master password", password = true)
    Spacer(Modifier.height(10.dp))
    if (password.isNotEmpty()) StrengthMeter(level, Modifier.fillMaxWidth().padding(horizontal = 4.dp))
    Spacer(Modifier.height(14.dp))
    GlassTextField(
        confirm, onConfirm, "Confirm password", password = true, imeAction = ImeAction.Done,
        isError = confirm.isNotEmpty() && confirm != password,
        onDone = { if (valid) onNext() },
    )
    Spacer(Modifier.height(16.dp))
    GlassCard(Modifier.fillMaxWidth()) {
        Text(
            "⚠️  There is no recovery. If you forget this password your data cannot be restored — not even by us.",
            color = NeoColors.Amber, fontSize = 13.sp,
        )
    }
    Spacer(Modifier.height(28.dp))
    PrimaryButton("Continue", onNext, enabled = valid)
    if (password.isNotEmpty() && password.length < 8) {
        Text("At least 8 characters", color = NeoColors.TextTertiary, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun FinishStep(defaults: Boolean, onDefaults: (Boolean) -> Unit, busy: Boolean, onCreate: () -> Unit) {
    Spacer(Modifier.height(24.dp))
    NeoLogo(96.dp)
    Spacer(Modifier.height(12.dp))
    Text("Almost there", color = NeoColors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    Text(
        "Start with ready-made groups or build your own from scratch.",
        color = NeoColors.TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
    )
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Create default groups", color = NeoColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(
                    "🔑 Logins · 💳 Cards · 🏦 Banks · 📶 Wi‑Fi · 📧 Email · 🪪 Identity · 🧾 Licences · 📝 Notes",
                    color = NeoColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp),
                )
            }
            GlassSwitch(defaults, onDefaults)
        }
    }
    Spacer(Modifier.height(28.dp))
    PrimaryButton(if (busy) "Securing…" else "Seal my vault", onCreate, loading = busy, icon = Icons.Rounded.Lock)
    if (busy) Text("Deriving encryption key…", color = NeoColors.TextTertiary, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
}

// ---------------------------------------------------------------- Unlock

@Composable
fun UnlockScreen(vm: AppViewModel) {
    var password by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }
    var useRecovery by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    fun tryBiometric() {
        val act = activity ?: return
        if (!vm.biometricAllowed() || vm.busy) return
        val cipher = vm.biometricUnlockCipher() ?: return
        BiometricHelper.prompt(
            act, "Unlock Neolock", "Confirm it's you", cipher,
            onSuccess = { vm.finishBiometricUnlock(it) },
            onError = { },
        )
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { tryBiometric() }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        NeoLogo(128.dp)
        Text(
            "Neolock",
            style = androidx.compose.material3.MaterialTheme.typography.displaySmall.copy(brush = BrandBrush),
            fontWeight = FontWeight.ExtraBold,
        )
        Text("Enter your master password", color = NeoColors.TextSecondary, modifier = Modifier.padding(top = 6.dp, bottom = 28.dp))
        GlassTextField(
            password, { password = it }, "Master password", password = true,
            imeAction = ImeAction.Go,
            isError = vm.unlockError != null,
            onDone = { if (password.isNotEmpty()) { vm.unlock(password.toCharArray()); password = "" } },
        )
        vm.unlockError?.let {
            Text(it, color = NeoColors.Danger, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp).fillMaxWidth())
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            "Unlock", onClick = { vm.unlock(password.toCharArray()); password = "" },
            enabled = password.isNotEmpty(), loading = vm.busy, icon = Icons.Rounded.Lock,
        )
        if (vm.biometricAllowed()) {
            Spacer(Modifier.height(12.dp))
            GhostButton("Use biometrics", { tryBiometric() }, icon = Icons.Rounded.Fingerprint)
        } else if (vm.settings.biometric) {
            Text("For your security, please type your master password now. Biometrics work again afterwards.",
                color = NeoColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
        }
        Spacer(Modifier.height(24.dp))
        TextButton(onClick = { useRecovery = true }) {
            Text("Forgot password? Use recovery key", color = NeoColors.Cyan)
        }
        TextButton(onClick = { confirmReset = true }) {
            Text("No recovery key? Reset vault", color = NeoColors.TextTertiary)
        }
    }

    if (useRecovery) RecoveryUnlockDialog(vm) { useRecovery = false }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = NeoColors.Surface,
            title = { Text("Reset vault?", color = NeoColors.TextPrimary) },
            text = {
                Text(
                    "Your master password cannot be recovered. Resetting permanently deletes every group and entry on this device. " +
                        "If you have an encrypted backup you can restore it afterwards.",
                    color = NeoColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; vm.resetVault() }) { Text("Delete everything", color = NeoColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel", color = NeoColors.TextSecondary) } },
        )
    }
}
