package com.neolock.app.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class PeriodicNotificationManager(private val context: Context) {

    private const val CHANNEL_ID = "neolock"
    private const val PREF_KEY = "last_notification_check"
    private const val COOLDOWN_MS = 10 * 60 * 1000 // 10 minutes

    private fun preferences() = context.getSharedPreferences("notifications", Context.MODE_PRIVATE)

    /** Called after vault changes - schedules notifications if needed */
    fun checkAndNotify(
        entriesCount: Int,
        newLoginsCount: Int,
        driveStorageFull: Boolean
    ) {
        val now = System.currentTimeMillis()
        val lastCheck = preferences().getLong(PREF_KEY, 0L)
        if (now - lastCheck < COOLDOWN_MS) return
        preferences().edit().putLong(PREF_KEY, now).apply()

        if (newLoginsCount > 0) {
            showNotification(
                id = 1,
                title = "New login activity",
                message = "$newLoginsCount new login item(s) added to your vault."
            )
        }

        if (driveStorageFull) {
            showNotification(
                id = 2,
                title = "Google Drive storage full",
                message = "Neolock could not back up your vault. Free up space in your Drive to resume auto-backups.",
                channelId = "neolock.drive"
            )
        }
    }

    private fun showNotification(
        id: Int,
        title: String,
        message: String,
        channelId: String = CHANNEL_ID
    ) {
        val intent = Intent(context, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        val pending = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pending)

        NotificationManagerCompat.from(context).notify(id, builder.build())
    }
}