package com.neolock.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.work.*
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class DriveException(val code: Int, val reason: String, val storageFull: Boolean) : Exception("Drive error $code")

/**
 * Keeps ONE encrypted backup of the vault in Google Drive (folder Neolock_Backup).
 * - Every vault change triggers a backup a few seconds later (changes close together become one upload).
 * - At about 3:00 AM each day the app checks whether the vault changed since the last backup.
 * - A backup overwrites the existing file and only renames its date: Backup_Neolock_DD_MM_YYYY.nlk
 */
object DriveBackup {
    private const val DAILY = "drive_daily"
    private const val INSTANT = "drive_instant"
    private const val NOW = "drive_now"

    /** True while the "Google Drive storage is full" popup should be shown. */
    var storageFull by mutableStateOf(false)

    /** drive.file: the app can only see files it created itself. */
    val request: AuthorizationRequest = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.file")))
        .build()

    fun prefs(c: Context) = c.getSharedPreferences("drive_backup", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun status(c: Context, text: String) = prefs(c).edit().putString("status", text).apply()

    fun enable(c: Context) {
        prefs(c).edit().putBoolean("enabled", true).apply()
        schedule(c, ExistingWorkPolicy.REPLACE)
        backupNow(c)
    }

    fun disable(c: Context) {
        prefs(c).edit().clear().apply()
        storageFull = false
        val wm = WorkManager.getInstance(c)
        wm.cancelUniqueWork(DAILY); wm.cancelUniqueWork(INSTANT); wm.cancelUniqueWork(NOW)
    }

    fun ensureScheduled(c: Context) {
        if (enabled(c)) schedule(c, ExistingWorkPolicy.KEEP)
    }

    fun dismissStorageFull(c: Context) {
        storageFull = false
        prefs(c).edit().putBoolean("fullPending", false).apply()
    }

    /** Shows the popup that a background backup could not show because the app was closed. */
    fun restorePendingAlert(c: Context) {
        if (prefs(c).getBoolean("fullPending", false)) storageFull = true
    }

    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    private fun workRequest(mode: String, delaySec: Long = 0) = OneTimeWorkRequestBuilder<DriveWorker>()
        .setInitialDelay(delaySec, TimeUnit.SECONDS)
        .setConstraints(online)
        .setInputData(workDataOf("mode" to mode))
        .build()

    fun schedule(c: Context, policy: ExistingWorkPolicy) {
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 3); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
        }
        val delay = (next.timeInMillis - System.currentTimeMillis()) / 1000
        WorkManager.getInstance(c).enqueueUniqueWork(DAILY, policy, workRequest("daily", delay))
    }

    /** Called after every saved vault change. */
    fun onVaultChanged(c: Context) {
        if (!enabled(c)) return
        // REPLACE restarts the short timer, so a burst of edits becomes a single upload.
        WorkManager.getInstance(c).enqueueUniqueWork(INSTANT, ExistingWorkPolicy.REPLACE, workRequest("instant", 15))
    }

    fun backupNow(c: Context) {
        status(c, "Waiting to back up…")
        WorkManager.getInstance(c).enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, workRequest("now"))
    }

    private fun raw(token: String, method: String, url: String, type: String? = null, body: ByteArray? = null): ByteArray {
        val con = URL(url).openConnection() as HttpURLConnection
        try {
            con.connectTimeout = 30_000
            con.readTimeout = 60_000
            // HttpURLConnection has no PATCH; Google APIs accept this override.
            con.requestMethod = if (method == "PATCH") "POST" else method
            if (method == "PATCH") con.setRequestProperty("X-HTTP-Method-Override", "PATCH")
            con.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                con.doOutput = true
                con.setRequestProperty("Content-Type", type)
                con.outputStream.use { it.write(body) }
            }
            if (con.responseCode !in 200..299) throw driveError(con)
            return con.inputStream.use { it.readBytes() }
        } finally {
            con.disconnect()
        }
    }

    private fun driveError(con: HttpURLConnection): DriveException {
        val text = try { con.errorStream?.use { String(it.readBytes()) } ?: "" } catch (e: Exception) { "" }
        val reason = try {
            JSONObject(text).getJSONObject("error").getJSONArray("errors").getJSONObject(0).optString("reason")
        } catch (e: Exception) { "" }
        val full = reason == "storageQuotaExceeded" || text.contains("storage quota", ignoreCase = true)
        return DriveException(con.responseCode, reason, full)
    }

    private fun http(token: String, method: String, url: String, type: String? = null, body: ByteArray? = null) =
        JSONObject(String(raw(token, method, url, type, body)))

    private const val FOLDER = "Neolock_Backup"
    private const val API = "https://www.googleapis.com/drive/v3/files"
    private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun findFolder(token: String): String? {
        val q = enc("name='$FOLDER' and mimeType='application/vnd.google-apps.folder' and trashed=false")
        val f = http(token, "GET", "$API?q=$q&fields=files(id)").getJSONArray("files")
        return if (f.length() > 0) f.getJSONObject(0).getString("id") else null
    }

    /** The backup folder, created on the first backup (and again if it was deleted). */
    private fun folderId(token: String): String = findFolder(token) ?: http(
        token, "POST", "$API?fields=id", "application/json; charset=UTF-8",
        JSONObject().put("name", FOLDER).put("mimeType", "application/vnd.google-apps.folder").toString().toByteArray(),
    ).getString("id")

    /** Backup files in the folder, newest first, as (id, name). */
    private fun backups(token: String, folder: String): List<Pair<String, String>> {
        val q = enc("'$folder' in parents and name contains 'Backup_Neolock_' and trashed=false")
        val files = http(token, "GET", "$API?q=$q&orderBy=${enc("modifiedTime desc")}&fields=files(id,name)").getJSONArray("files")
        return (0 until files.length()).map { files.getJSONObject(it).let { f -> f.getString("id") to f.getString("name") } }
    }

    /** Newest backup in the folder as (file name, bytes), or null if there is none. */
    fun latest(token: String): Pair<String, ByteArray>? {
        val folder = findFolder(token) ?: return null
        val f = backups(token, folder).firstOrNull() ?: return null
        return f.second to raw(token, "GET", "$API/${f.first}?alt=media")
    }

    private fun multipart(meta: JSONObject, bytes: ByteArray, boundary: String): ByteArray {
        val head = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" + meta +
            "\r\n--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n"
        return head.toByteArray() + bytes + "\r\n--$boundary--".toByteArray()
    }

    /** Overwrites the single backup file (creating it if needed) and renames it to today's date. */
    fun upload(token: String, bytes: ByteArray): String {
        val name = "Backup_Neolock_" + SimpleDateFormat("dd_MM_yyyy", Locale.US).format(Date()) + ".nlk"
        val folder = folderId(token)
        val files = backups(token, folder)
        val b = "neolock-boundary"
        val type = "multipart/related; boundary=$b"
        if (files.isEmpty()) {
            val meta = JSONObject().put("name", name).put("parents", JSONArray().put(folder))
            http(token, "POST", "$UPLOAD?uploadType=multipart", type, multipart(meta, bytes, b))
        } else {
            http(token, "PATCH", "$UPLOAD/${files[0].first}?uploadType=multipart", type,
                multipart(JSONObject().put("name", name), bytes, b))
            // Backups from older versions: move extra copies to the Drive trash so only one remains.
            for (extra in files.drop(1)) {
                try {
                    http(token, "PATCH", "$API/${extra.first}", "application/json; charset=UTF-8",
                        JSONObject().put("trashed", true).toString().toByteArray())
                } catch (e: Exception) { /* not important */ }
            }
        }
        return name
    }

    private fun sha(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun fullAlert(c: Context, manual: Boolean) {
        val p = prefs(c)
        val now = System.currentTimeMillis()
        status(c, "Google Drive storage is full. Free up space to resume backups.")
        // Automatic backups show the popup at most every 6 hours; "Back up now" always shows it.
        if (manual || now - p.getLong("fullAlertAt", 0L) > 6 * 3_600_000L) {
            p.edit().putLong("fullAlertAt", now).putBoolean("fullPending", true).apply()
            storageFull = true
            VaultNotifications.showDriveFullNotification(c)
            VaultNotifications.scheduleDriveFullReminder(c)
        }
    }

    /** [force] = back up even if nothing changed. Returns false when a retry may help. */
    suspend fun run(c: Context, force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        try {
            val auth = Tasks.await(Identity.getAuthorizationClient(c).authorize(request))
            val token = auth.accessToken
            if (auth.hasResolution() || token == null) {
                status(c, "Sign in again to resume backups")
                return@withContext true
            }
            val store = VaultStore(c.filesDir)
            if (!store.exists()) return@withContext true
            val bytes = store.exportBytes()
            val hash = sha(bytes)
            if (!force && hash == prefs(c).getString("lastHash", null)) {
                val folder = findFolder(token)
                if (folder != null && backups(token, folder).isNotEmpty()) return@withContext true // no changes
            }
            val name = upload(token, bytes)
            val at = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date())
            prefs(c).edit().putString("lastHash", hash).putBoolean("fullPending", false).apply()
            storageFull = false
            VaultNotifications.cancelDriveFullReminder(c)
            status(c, "Saved $name on $at")
            true
        } catch (e: DriveException) {
            if (e.storageFull) {
                fullAlert(c, force)
                true // retrying cannot help until the person frees space
            } else {
                status(c, "Last backup failed (${e.code}). Will try again.")
                false
            }
        } catch (e: Exception) {
            status(c, "Last backup failed: ${e.message}")
            false
        }
    }
}

class DriveWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        if (!DriveBackup.enabled(c)) return Result.success()
        val mode = inputData.getString("mode") ?: "instant"
        val ok = DriveBackup.run(c, force = mode == "now")
        if (!ok && runAttemptCount < 3) return Result.retry()
        if (mode == "daily") DriveBackup.schedule(c, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }
}
