package com.neolock.app.data

import android.content.Context
import androidx.work.*
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Daily upload of the already-encrypted vault file to the user's Google Drive. */
object DriveBackup {
    private const val DAILY = "drive_daily"
    private const val NOW = "drive_now"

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
        WorkManager.getInstance(c).cancelUniqueWork(DAILY)
        WorkManager.getInstance(c).cancelUniqueWork(NOW)
    }

    fun ensureScheduled(c: Context) {
        if (enabled(c)) schedule(c, ExistingWorkPolicy.KEEP)
    }

    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun schedule(c: Context, policy: ExistingWorkPolicy) {
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 3); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
        }
        val work = OneTimeWorkRequestBuilder<DriveWorker>()
            .setInitialDelay(next.timeInMillis - System.currentTimeMillis(), TimeUnit.MILLISECONDS)
            .setConstraints(online)
            .setInputData(workDataOf("daily" to true))
            .build()
        WorkManager.getInstance(c).enqueueUniqueWork(DAILY, policy, work)
    }

    fun backupNow(c: Context) {
        status(c, "Waiting to back up…")
        val work = OneTimeWorkRequestBuilder<DriveWorker>().setConstraints(online).build()
        WorkManager.getInstance(c).enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, work)
    }

    private fun raw(token: String, method: String, url: String, type: String? = null, body: ByteArray? = null): ByteArray {
        val con = URL(url).openConnection() as HttpURLConnection
        try {
            con.connectTimeout = 30_000
            con.readTimeout = 30_000
            // HttpURLConnection has no PATCH; Google APIs accept this override.
            con.requestMethod = if (method == "PATCH") "POST" else method
            if (method == "PATCH") con.setRequestProperty("X-HTTP-Method-Override", "PATCH")
            con.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                con.doOutput = true
                con.setRequestProperty("Content-Type", type)
                con.outputStream.use { it.write(body) }
            }
            check(con.responseCode in 200..299) { "Drive error ${con.responseCode}" }
            return con.inputStream.use { it.readBytes() }
        } finally {
            con.disconnect()
        }
    }

    private fun http(token: String, method: String, url: String, type: String? = null, body: ByteArray? = null) =
        JSONObject(String(raw(token, method, url, type, body)))

    private const val FOLDER = "Neolock_Backup"
    private const val API = "https://www.googleapis.com/drive/v3/files"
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

    /** Newest backup in the folder as (file name, bytes), or null if there is none. */
    fun latest(token: String): Pair<String, ByteArray>? {
        val folder = findFolder(token) ?: return null
        val q = enc("'$folder' in parents and name contains 'Backup_Neolock_' and trashed=false")
        val files = http(token, "GET", "$API?q=$q&orderBy=${enc("modifiedTime desc")}&pageSize=1&fields=files(id,name)").getJSONArray("files")
        if (files.length() == 0) return null
        val f = files.getJSONObject(0)
        return f.getString("name") to raw(token, "GET", "$API/${f.getString("id")}?alt=media")
    }

    /** Uploads today's file, overwriting it if it already exists. Returns the file name. */
    fun upload(token: String, bytes: ByteArray): String {
        val name = "Backup_Neolock_" + SimpleDateFormat("dd_MM_yyyy", Locale.US).format(Date()) + ".nlk"
        val folder = folderId(token)
        val q = enc("name='$name' and '$folder' in parents and trashed=false")
        val found = http(token, "GET", "$API?q=$q&fields=files(id)").getJSONArray("files")
        val base = "https://www.googleapis.com/upload/drive/v3/files"
        if (found.length() > 0) {
            val id = found.getJSONObject(0).getString("id")
            http(token, "PATCH", "$base/$id?uploadType=media", "application/octet-stream", bytes)
        } else {
            val b = "neolock-boundary"
            val head = "--$b\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" +
                JSONObject().put("name", name).put("parents", org.json.JSONArray().put(folder)) +
                "\r\n--$b\r\nContent-Type: application/octet-stream\r\n\r\n"
            http(token, "POST", "$base?uploadType=multipart", "multipart/related; boundary=$b",
                head.toByteArray() + bytes + "\r\n--$b--".toByteArray())
        }
        return name
    }

    suspend fun run(c: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val auth = Tasks.await(Identity.getAuthorizationClient(c).authorize(request))
            val token = auth.accessToken
            if (auth.hasResolution() || token == null) {
                status(c, "Sign in again to resume backups")
                return@withContext true
            }
            val store = VaultStore(c.filesDir)
            if (!store.exists()) return@withContext true
            val name = upload(token, store.exportBytes())
            val at = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date())
            status(c, "Saved $name on $at")
            true
        } catch (e: Exception) {
            status(c, "Last backup failed: ${e.message}")
            false
        }
    }
}

class DriveWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!DriveBackup.enabled(applicationContext)) return Result.success()
        if (!DriveBackup.run(applicationContext) && runAttemptCount < 3) return Result.retry()
        if (inputData.getBoolean("daily", false)) {
            DriveBackup.schedule(applicationContext, ExistingWorkPolicy.APPEND_OR_REPLACE)
        }
        return Result.success()
    }
}
