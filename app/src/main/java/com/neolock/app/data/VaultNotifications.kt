package com.neolock.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.neolock.app.MainActivity
import com.neolock.app.R
import java.util.concurrent.TimeUnit

/**
 * Manages periodic system notification panel reminders:
 * 1. Vault update reminder (every 3 days): reminds the user to save any newly created logins/cards/etc.
 * 2. Google Drive full reminder (every 12 hours while storage is full): reminds the user to delete files
 *    to free space so cloud backups can continue.
 */
object VaultNotifications {
    private const val CHANNEL_REMINDER = "neolock_vault_reminder"
    private const val CHANNEL_DRIVE_FULL = "neolock_drive_full"

    private const val NOTIF_ID_REMINDER = 1001
    private const val NOTIF_ID_DRIVE_FULL = 1002

    private const val WORK_REMINDER = "neolock_periodic_vault_reminder"
    private const val WORK_DRIVE_FULL = "neolock_periodic_drive_full"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDER,
                "Vault reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Periodic reminders to save newly created logins and accounts in Neolock."
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_DRIVE_FULL,
                "Google Drive backup alerts",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts when Google Drive storage is full and backups cannot continue."
            }
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /** Ensures the periodic vault update reminder is scheduled (runs every 3 days). */
    fun ensureVaultReminderScheduled(context: Context) {
        ensureChannels(context)
        val req = PeriodicWorkRequestBuilder<VaultReminderWorker>(3, TimeUnit.DAYS)
            .setInitialDelay(3, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_REMINDER,
            ExistingPeriodicWorkPolicy.KEEP,
            req,
        )
    }

    /** Starts periodic Google Drive full reminders (every 12 hours) while Drive remains full. */
    fun scheduleDriveFullReminder(context: Context) {
        ensureChannels(context)
        val req = PeriodicWorkRequestBuilder<DriveFullReminderWorker>(12, TimeUnit.HOURS)
            .setInitialDelay(12, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_DRIVE_FULL,
            ExistingPeriodicWorkPolicy.UPDATE,
            req,
        )
    }

    /** Cancels Google Drive full reminders and removes any active Drive-full notification. */
    fun cancelDriveFullReminder(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_DRIVE_FULL)
        try {
            NotificationManagerCompat.from(context).cancel(NOTIF_ID_DRIVE_FULL)
        } catch (_: Exception) {
            // ignore
        }
    }

    fun showVaultReminder(context: Context) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val pi = openAppPendingIntent(context, NOTIF_ID_REMINDER)
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Update your Neolock vault")
            .setContentText("Created any new login or account recently? Please update it in your vault.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("If you created any new login, password, or bank account recently, please update it in your Neolock vault so it stays safely backed up.")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_REMINDER, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun showDriveFullNotification(context: Context) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val pi = openAppPendingIntent(context, NOTIF_ID_DRIVE_FULL)
        val notification = NotificationCompat.Builder(context, CHANNEL_DRIVE_FULL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Google Drive is full")
            .setContentText("Please delete some files to make space and continue backing up your vault.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Your Google Drive storage is full. Please delete files to free up space so Neolock can continue backing up your vault automatically.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_DRIVE_FULL, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}

class VaultReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        if (VaultStore(c.filesDir).exists()) {
            VaultNotifications.showVaultReminder(c)
        }
        return Result.success()
    }
}

class DriveFullReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        if (DriveBackup.enabled(c) && DriveBackup.prefs(c).getBoolean("fullPending", false)) {
            VaultNotifications.showDriveFullNotification(c)
        } else {
            VaultNotifications.cancelDriveFullReminder(c)
        }
        return Result.success()
    }
}
