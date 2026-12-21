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
                if (on) "Encrypted backup every day around 3:00 AM" else "Sign in to back up your encrypted vault daily at 3:00 AM",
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
