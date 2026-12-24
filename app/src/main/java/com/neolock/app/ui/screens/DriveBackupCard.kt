package com.neolock.app.ui.screens

import android.app.Activity
import android.content.SharedPreferences
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.identity.Identity
import com.neolock.app.AppViewModel
import com.neolock.app.data.DriveBackup
import com.neolock.app.ui.GhostButton
import com.neolock.app.ui.GlassCard
import com.neolock.app.ui.PrimaryButton
import com.neolock.app.ui.theme.NeoColors

@Composable
fun DriveBackupCard(vm: AppViewModel) {
    val context = LocalContext.current
    val app = context.applicationContext
    val prefs = remember { DriveBackup.prefs(app) }
    var on by remember { mutableStateOf(DriveBackup.enabled(app)) }
    var status by remember { mutableStateOf(prefs.getString("status", null)) }

    DisposableEffect(Unit) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            on = DriveBackup.enabled(app)
            status = prefs.getString("status", null)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun connected() {
        DriveBackup.enable(app)
        vm.showToast("Google Drive connected")
    }

    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        try {
            check(result.resultCode == Activity.RESULT_OK) { "Sign-in cancelled" }
            val auth = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(result.data)
            check(auth.accessToken != null) { "No access granted" }
            connected()
        } catch (e: Exception) {
            vm.showToast("Google sign-in failed: ${e.message}")
        }
    }

    fun signIn() {
        Identity.getAuthorizationClient(context).authorize(DriveBackup.request)
            .addOnSuccessListener { auth ->
                val pending = auth.pendingIntent
                if (auth.hasResolution() && pending != null) {
                    vm.suppressNextLock()
                    consent.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                } else connected()
            }
            .addOnFailureListener { vm.showToast("Google sign-in failed: ${it.message}") }
    }

    GlassCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Backup to Google Drive", color = NeoColors.TextPrimary, fontWeight = FontWeight.Medium)
            Text(
                if (on) "One encrypted backup, updated after every change and checked daily around 3:00 AM" else "Sign in to keep one encrypted backup of your vault in Google Drive, updated automatically",
                color = NeoColors.TextSecondary, fontSize = 13.sp,
            )
            status?.let { Text(it, color = NeoColors.Cyan, fontSize = 13.sp) }
            if (on) {
                PrimaryButton("Back up now", onClick = { DriveBackup.backupNow(app) })
                if (status?.startsWith("Sign in") == true) GhostButton("Sign in again", { signIn() })
                TextButton(onClick = { DriveBackup.disable(app) }) {
                    Text("Turn off Drive backup", color = NeoColors.TextSecondary)
                }
            } else {
                PrimaryButton("Sign in with Google", onClick = { signIn() })
            }
        }
    }
}

/** Popup shown when Google Drive has no room for the backup. */
@Composable
fun DriveStorageFullDialog() {
    val context = LocalContext.current.applicationContext
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    LaunchedEffect(Unit) { DriveBackup.restorePendingAlert(context) }
    if (!DriveBackup.storageFull) return
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { DriveBackup.dismissStorageFull(context) },
        containerColor = NeoColors.Surface,
        title = { Text("Google Drive storage is full", color = NeoColors.TextPrimary) },
        text = {
            Text(
                "Neolock could not back up your vault because your Google account has no free space left. " +
                    "Free up some space (delete files or emails you don't need) and backups will resume automatically.",
                color = NeoColors.TextSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = {
                DriveBackup.dismissStorageFull(context)
                try { uri.openUri("https://drive.google.com/drive/quota") } catch (e: Exception) { }
            }) { Text("Manage storage", color = NeoColors.Cyan) }
        },
        dismissButton = {
            TextButton(onClick = { DriveBackup.dismissStorageFull(context) }) { Text("OK", color = NeoColors.TextSecondary) }
        },
    )
}
