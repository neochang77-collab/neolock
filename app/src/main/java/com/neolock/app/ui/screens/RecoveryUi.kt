package com.neolock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.neolock.app.AppViewModel
import com.neolock.app.data.Clip
import com.neolock.app.ui.GhostButton
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.StatusDotLabel
import com.neolock.app.ui.theme.NeoColors
import com.neolock.app.ui.theme.NeoMono
import com.neolock.app.ui.theme.NeoSans

/** Shown once after a recovery key is made. Cannot be dismissed until the person confirms. */
@Composable
fun RecoveryKeyDialog(vm: AppViewModel) {
    val key = vm.recoveryKeyToShow ?: return
    val context = LocalContext.current
    var saved by remember(key) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        containerColor = NeoColors.SurfaceDialog,
        title = { Text("Your recovery key", color = NeoColors.TextPrimary, fontFamily = NeoSans, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "If you forget your master password, this key is the only way back into your vault. " +
                        "Write it on paper and keep it somewhere safe. It is shown only once and is not saved on Google Drive.",
                    color = NeoColors.TextSecondary,
                    fontFamily = NeoSans,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )
                SelectionContainer {
                    Text(
                        key,
                        color = NeoColors.OrangeBright,
                        fontFamily = NeoMono,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                TextButton(onClick = { Clip.copy(context, "Recovery key", key, vm.settings.clipSec) }) {
                    Text("Copy (clears automatically)", color = NeoColors.OrangeBright, fontFamily = NeoSans, fontWeight = FontWeight.SemiBold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        saved,
                        { saved = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = NeoColors.Orange,
                            checkmarkColor = NeoColors.OnBrand,
                            uncheckedColor = NeoColors.TextTertiary,
                        ),
                    )
                    Text("I have written down my recovery key", color = NeoColors.TextPrimary, fontFamily = NeoSans, fontSize = 13.5.sp)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = saved, onClick = { vm.acknowledgeRecoveryKey() }) {
                Text("Done", color = if (saved) NeoColors.OrangeBright else NeoColors.TextTertiary, fontWeight = FontWeight.Bold)
            }
        },
    )
}

/** Settings card: shows recovery status and makes a new key (needs the current password). */
@Composable
fun RecoveryCard(vm: AppViewModel) {
    var ask by remember { mutableStateOf(false) }
    GlassCard(Modifier.fillMaxWidth(), corner = 22.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Recovery key",
                    color = NeoColors.TextPrimary,
                    fontFamily = NeoSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                StatusDotLabel(
                    text = if (vm.hasRecovery) "Active" else "Not set",
                    dotColor = if (vm.hasRecovery) NeoColors.Mint else NeoColors.Danger,
                )
            }
            Text(
                if (vm.hasRecovery) "Lets you reset a forgotten master password, also on a restored backup."
                else "Not set up. Without it a forgotten master password cannot be recovered.",
                color = if (vm.hasRecovery) NeoColors.TextSecondary else NeoColors.Danger,
                fontFamily = NeoSans,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            GhostButton(
                if (vm.hasRecovery) "Make a new recovery key" else "Set up recovery key",
                { ask = true },
            )
        }
    }
    if (ask) {
        var pw by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { ask = false },
            containerColor = NeoColors.SurfaceDialog,
            title = { Text("Confirm master password", color = NeoColors.TextPrimary, fontFamily = NeoSans, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        if (vm.hasRecovery) {
                            "A new key replaces the old one, and old backups keep their old key. " +
                                "Biometric unlock is switched off and can be turned on again."
                        } else "Biometric unlock stays on.",
                        color = NeoColors.TextSecondary,
                        fontFamily = NeoSans,
                        fontSize = 13.5.sp,
                    )
                    GlassTextField(pw, { pw = it }, "Master password", password = true, imeAction = ImeAction.Done)
                }
            },
            confirmButton = {
                TextButton(enabled = pw.isNotEmpty() && !vm.busy, onClick = { vm.regenerateRecovery(pw.toCharArray()); ask = false }) {
                    Text("Continue", color = NeoColors.OrangeBright, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { ask = false }) { Text("Cancel", color = NeoColors.TextSecondary) } },
        )
    }
}

/** Restore a backup file with its master password, or with its recovery key plus a new password. */
@Composable
fun RestoreDialog(
    vm: AppViewModel,
    note: String,
    onDismiss: () -> Unit,
    go: (secret: CharArray, recovery: Boolean, newPw: CharArray?) -> Unit,
) {
    var useRecovery by remember { mutableStateOf(false) }
    var secret by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val ok = secret.isNotEmpty() && (!useRecovery || (newPw.length >= 8 && newPw == confirm))
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeoColors.SurfaceDialog,
        title = { Text("Restore backup", color = NeoColors.TextPrimary, fontFamily = NeoSans, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (useRecovery) "$note Enter the recovery key of this backup and choose a new master password."
                    else "$note Enter the master password the backup was created with.",
                    color = NeoColors.TextSecondary,
                    fontFamily = NeoSans,
                    fontSize = 13.5.sp,
                )
                if (useRecovery) {
                    GlassTextField(secret, { secret = it }, "Recovery key", mono = true, placeholder = "XXXX-XXXX-XXXX-XXXX-XXXX-XXXX")
                    GlassTextField(newPw, { newPw = it }, "New master password (8+ characters)", password = true)
                    GlassTextField(
                        confirm, { confirm = it }, "Confirm new password", password = true,
                        imeAction = ImeAction.Done, isError = confirm.isNotEmpty() && confirm != newPw,
                    )
                } else {
                    GlassTextField(secret, { secret = it }, "Backup master password", password = true, imeAction = ImeAction.Done)
                }
                TextButton(onClick = { useRecovery = !useRecovery; secret = "" }) {
                    Text(
                        if (useRecovery) "Use master password instead" else "Forgot the password? Use recovery key",
                        color = NeoColors.OrangeBright,
                        fontFamily = NeoSans,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = ok && !vm.busy, onClick = {
                go(secret.toCharArray(), useRecovery, if (useRecovery) newPw.toCharArray() else null)
                onDismiss()
            }) { Text("Restore", color = if (ok && !vm.busy) NeoColors.OrangeBright else NeoColors.TextTertiary, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = NeoColors.TextSecondary) } },
    )
}

/** Lock screen: forgot password -> recovery key + new password. */
@Composable
fun RecoveryUnlockDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    var rk by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val valid = rk.isNotEmpty() && newPw.length >= 8 && newPw == confirm && !vm.busy
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeoColors.SurfaceDialog,
        title = { Text("Use recovery key", color = NeoColors.TextPrimary, fontFamily = NeoSans, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Enter the recovery key you wrote down and choose a new master password.",
                    color = NeoColors.TextSecondary,
                    fontFamily = NeoSans,
                    fontSize = 13.5.sp,
                )
                GlassTextField(rk, { rk = it }, "Recovery key", mono = true, placeholder = "XXXX-XXXX-XXXX-XXXX-XXXX-XXXX")
                GlassTextField(newPw, { newPw = it }, "New master password (8+ characters)", password = true)
                GlassTextField(
                    confirm, { confirm = it }, "Confirm new password", password = true,
                    imeAction = ImeAction.Done, isError = confirm.isNotEmpty() && confirm != newPw,
                )
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                vm.recoverWithKey(rk, newPw.toCharArray()); onDismiss()
            }) { Text("Recover", color = if (valid) NeoColors.OrangeBright else NeoColors.TextTertiary, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = NeoColors.TextSecondary) } },
    )
}
