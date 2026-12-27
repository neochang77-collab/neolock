package com.neolock.app.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.neolock.app.AppViewModel
import com.neolock.app.ui.GlassIconButton
import com.neolock.app.ui.GlassTextField
import com.neolock.app.ui.IconWell
import com.neolock.app.ui.IconWell
import com.neolock.app.ui.theme.NeoTheme
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.concurrent.TimeUnit

class PeriodicNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters,
    vm: AppViewModel
) : CoroutineWorker(appContext, workerParams) {

    private val vm by inject()
    private val appContext by inject()

    override suspend fun doWork(): Result {
        val currentTime = System.currentTimeMillis()
        val lastCheckTime = getPreferences().getLong("last_notification_check", 0L)
        val cooldownMs = 10 * 60 * 1000 // 10 minutes

        // Check if we need to send notifications
        if (currentTime - lastCheckTime >= cooldownMs) {
            checkForNewLogins()
            checkForDriveStorageIssues()
            getPreferences().edit().putLong("last_notification_check", currentTime).apply()
        }

        Result.success()
    }

    private fun checkForNewLogins() {
        // Get current vault state
        val vault = vm.vault
        val settings = vm.settings
        
        // We'd need to track login creation events - for now we'll check for any recent entries
        // This is a simplified version - in a real app we'd track entry creation timestamps
        
        // For demonstration, we'll check if there are any entries that were created recently
        val entries = vault.entries
        if (entries.isNotEmpty()) {
            // In a real implementation, we'd check timestamps of entries
            // For now, we'll just show a generic notification if there are entries
            sendNotification("New activity detected", "Your vault has ${entries.size} items. Consider reviewing recent logins.")
        }
    }

    private fun checkForDriveStorageIssues() {
        // Check if Drive backup is enabled and if there are any issues
        val prefs = appContext.getSharedPreferences("drive_backup", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("enabled", false)
        val isStorageFull = prefs.getBoolean("storageFull", false)
        
        if (isEnabled && isStorageFull) {
            sendNotification("Drive Storage Full", "Neolock could not back up your vault. Please free up space in your Google Drive.")
        }
    }

    private fun sendNotification(title: String, message: String) {
        val notificationId = 1001
        val notification = NotificationCompat.Builder(appContext, "neolock")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(android.app.Notification.PRIORITY_DEFAULT)
            .setAutoCancel(true)
        val notificationManager = NotificationManagerCompat.from(appContext)
        notificationManager.notify(notificationId, notification.build())
    }
}