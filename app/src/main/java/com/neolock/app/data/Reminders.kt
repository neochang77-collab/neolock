package com.neolock.app.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import com.neolock.app.MainActivity
import com.neolock.app.R
import java.util.concurrent.TimeUnit

/** Weekly "add your new logins" reminder, and a daily one while Google Drive is full. */
object Reminders {
    private fun prefs(c: Context) = c.getSharedPreferences("reminders", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("on", true)
    fun setEnabled(c: Context, on: Boolean) = prefs(c).edit().putBoolean("on", on).apply()

    fun schedule(c: Context) {
        val p = prefs(c)
        if (!p.contains("lastAdd")) p.edit().putLong("lastAdd", System.currentTimeMillis()).apply()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(
            "reminders", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS).setInitialDelay(1, TimeUnit.DAYS).build(),
        )
    }

    fun daily(c: Context) {
        if (!enabled(c)) return
        if (DriveBackup.enabled(c) && DriveBackup.prefs(c).getBoolean("isFull", false)) driveFull(c)
        val p = prefs(c)
        if (System.currentTimeMillis() - p.getLong("lastAdd", 0L) >= 7 * 86_400_000L) {
            notify(c, 1, "Created any new logins?", "Add them to your Neolock vault so they are not lost.")
            p.edit().putLong("lastAdd", System.currentTimeMillis()).apply()
        }
    }

    fun driveFull(c: Context) {
        if (enabled(c)) notify(c, 2, "Google Drive storage is full", "Please delete some files to make space so backup can continue.")
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun notify(c: Context, id: Int, title: String, text: String) {
        val manager = NotificationManagerCompat.from(c)
        if (!manager.areNotificationsEnabled()) return
        c.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("reminders", "Reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.notify(id, NotificationCompat.Builder(c, "reminders")
            .setSmallIcon(R.drawable.ic_launcher_monochrome).setContentTitle(title).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true).build())
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Reminders.daily(applicationContext)
        return Result.success()
    }
}
