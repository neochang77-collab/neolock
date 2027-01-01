package com.neolock.app

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.neolock.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.crypto.Cipher

sealed interface Route {
    data object Search : Route
    data object Generator : Route
    data object Settings : Route
    data object ChangePassword : Route
    data object Help : Route
    data class GroupView(val id: String) : Route
    data class EntryView(val id: String) : Route
    data class EntryEdit(val entryId: String?, val groupId: String) : Route
    data class GroupEdit(val groupId: String?) : Route
}

enum class Phase { Loading, Onboarding, Locked, Unlocked }

data class Toast(val text: String, val id: Long = System.nanoTime())

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = VaultStore(app.filesDir)
    private val settingsStore = SettingsStore(app)
    private val saveMutex = Mutex()
    private var key: ByteArray? = null

    var phase by mutableStateOf(Phase.Loading)
        private set
    var vault by mutableStateOf(Vault())
        private set
    var settings by mutableStateOf(settingsStore.load())
        private set
    var busy by mutableStateOf(false)
        private set

    /** True while the unlock animation plays, just before the vault screen opens. */
    var opening by mutableStateOf(false)
        private set
    var toast by mutableStateOf<Toast?>(null)
        private set
    var unlockError by mutableStateOf<String?>(null)
        private set
    /** Freshly made recovery key, shown once until the person confirms they saved it. */
    var recoveryKeyToShow by mutableStateOf<String?>(null)
        private set
    var hasRecovery by mutableStateOf(false)
        private set
    private var reauthAt = 0L

    /** Navigation back stack. Empty = Home (groups list). */
    val stack = mutableStateListOf<Route>()

    private var failures = 0
    private var lockedUntil = 0L
    private var lastTouch = SystemClock.elapsedRealtime()
    private var backgroundedAt = 0L
    private var suppressLock = false
    private var ticker: Job? = null

    init {
        phase = if (store.exists()) Phase.Locked else Phase.Onboarding
        DriveBackup.ensureScheduled(app)
        VaultNotifications.ensureVaultReminderScheduled(app)
    }

    fun showToast(text: String) {
        toast = Toast(text)
    }

    fun clearToast() {
        toast = null
    }

    // ---------------- navigation ----------------
    fun navigate(r: Route) {
        stack.add(r)
    }

    fun back() {
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
    }

    fun popToHome() {
        stack.clear()
    }

    /** Pops the top [n] routes. */
    fun pop(n: Int) {
        repeat(n) { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    }

    // ---------------- lifecycle / auto-lock ----------------
    fun touch() {
        lastTouch = SystemClock.elapsedRealtime()
    }

    /** Call before launching a system picker so leaving the app does not lock the vault. */
    fun suppressNextLock() {
        suppressLock = true
    }

    fun onBackground(changingConfig: Boolean) {
        if (changingConfig || phase != Phase.Unlocked) return
        backgroundedAt = SystemClock.elapsedRealtime()
        if (settings.lockSec == 0 && !suppressLock) lock()
    }

    fun onForeground() {
        if (phase == Phase.Unlocked && backgroundedAt > 0 && !suppressLock && settings.lockSec > 0) {
            if (SystemClock.elapsedRealtime() - backgroundedAt >= settings.lockSec * 1000L) lock()
        }
        suppressLock = false
        backgroundedAt = 0
        touch()
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (true) {
                delay(1000)
                val t = settings.lockSec
                if (phase == Phase.Unlocked && t > 0 && !busy &&
                    SystemClock.elapsedRealtime() - lastTouch >= t * 1000L
                ) lock()
            }
        }
    }

    private fun enterUnlocked(v: Vault, k: ByteArray, byPassword: Boolean = false) {
        if (byPassword) settingsStore.setPasswordUsedNow()
        hasRecovery = store.hasRecovery
        key = k
        vault = v
        stack.clear()
        unlockError = null
        failures = 0
        if (settings.autofillEnabled) AutofillSessionCache.setUnlocked(v) else AutofillSessionCache.clear()
        phase = Phase.Unlocked
        touch()
        startTicker()
    }

    fun lock() {
        ticker?.cancel()
        key?.fill(0)
        key = null
        vault = Vault()
        AutofillSessionCache.clear()
        stack.clear()
        recoveryKeyToShow = null
        Clip.clearNow(getApplication<Application>())
        if (phase == Phase.Unlocked) phase = Phase.Locked
    }

    // ---------------- vault creation / unlock ----------------
    fun createVault(pw: CharArray, withDefaults: Boolean) {
        viewModelScope.launch {
            busy = true
            try {
                val v = if (withDefaults) Vault(groups = DefaultGroups.create()) else Vault()
                val (k, rk) = withContext(Dispatchers.Default) { store.create(pw, v) }
                enterUnlocked(v, k, byPassword = true)
                recoveryKeyToShow = rk
            } catch (e: Exception) {
                showToast("Could not create vault: ${e.message}")
            } finally {
                pw.fill('\u0000')
                busy = false
            }
        }
    }

    fun unlock(pw: CharArray) {
        if (busy) return
        val now = SystemClock.elapsedRealtime()
        if (now < lockedUntil) {
            unlockError = "Too many attempts. Try again in ${(lockedUntil - now) / 1000 + 1}s"
            pw.fill('\u0000')
            return
        }
        viewModelScope.launch {
            busy = true
            unlockError = null
            try {
                val (v, k) = withContext(Dispatchers.Default) { store.open(pw) }
                opening = true
                delay(950)
                enterUnlocked(v, k, byPassword = true)
                if (!store.hasRecovery) showToast("Set up a recovery key in Settings")
            } catch (e: WrongPasswordException) {
                failures++
                if (failures >= 3) {
                    val wait = minOf(30L, 1L shl (failures - 2))
                    lockedUntil = SystemClock.elapsedRealtime() + wait * 1000
                }
                unlockError = "Incorrect master password"
            } catch (e: Exception) {
                unlockError = e.message ?: "Could not open the vault"
            } finally {
                pw.fill('\u0000')
                opening = false
                busy = false
            }
        }
    }

    // ---------------- persistence ----------------
    private fun persist() {
        val v = vault
        val k = key?.copyOf() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                try {
                    store.save(v, k)
                    DriveBackup.onVaultChanged(getApplication<Application>())
                } catch (e: Exception) {
                    showToast("Could not save: ${e.message}")
                } finally {
                    k.fill(0)
                }
            }
        }
    }

    private fun commit(v: Vault) {
        vault = v
        if (settings.autofillEnabled && phase == Phase.Unlocked) AutofillSessionCache.setUnlocked(v)
        persist()
    }

    // ---------------- groups ----------------
    fun saveGroup(g: Group) {
        val exists = vault.groups.any { it.id == g.id }
        commit(
            vault.copy(
                groups = if (exists) vault.groups.map { if (it.id == g.id) g else it } else vault.groups + g
            )
        )
    }

    /** Saves a new group order (ids from the drag-and-drop list on the home screen). */
    fun setGroupOrder(ids: List<String>) {
        val byId = vault.groups.associateBy { it.id }
        val idSet = ids.toSet()
        val list = ids.mapNotNull { byId[it] } + vault.groups.filter { it.id !in idSet }
        if (list.map { it.id } != vault.groups.map { it.id }) commit(vault.copy(groups = list))
    }

    /** Saves a new item order inside one group; entries of other groups keep their places. */
    fun setEntryOrder(groupId: String, ids: List<String>) {
        val byId = vault.entries.filter { it.groupId == groupId }.associateBy { it.id }
        val ordered = ids.mapNotNull { byId[it] }
        if (ordered.size != byId.size) return
        val it = ordered.iterator()
        val list = vault.entries.map { e -> if (e.groupId == groupId) it.next() else e }
        if (list.map { e -> e.id } != vault.entries.map { e -> e.id }) commit(vault.copy(entries = list))
    }

    fun deleteGroup(id: String) {
        commit(Vault(vault.groups.filterNot { it.id == id }, vault.entries.filterNot { it.groupId == id }))
    }

    // ---------------- entries ----------------
    fun saveEntry(e: Entry) {
        val updated = e.copy(updatedAt = System.currentTimeMillis())
        val exists = vault.entries.any { it.id == e.id }
        commit(
            vault.copy(
                entries = if (exists) vault.entries.map { if (it.id == e.id) updated else it } else vault.entries + updated
            )
        )
    }

    fun deleteEntry(id: String) {
        commit(vault.copy(entries = vault.entries.filterNot { it.id == id }))
    }

    // ---------------- settings ----------------
    fun updateSettings(s: Settings) {
        settings = s
        settingsStore.save(s)
        if (s.autofillEnabled && phase == Phase.Unlocked) {
            AutofillSessionCache.setUnlocked(vault)
        } else if (!s.autofillEnabled) {
            AutofillSessionCache.clear()
        }
    }

    fun acknowledgeRecoveryKey() {
        recoveryKeyToShow = null
    }

    /** Re-keys the open vault under [pw]; shows the new recovery key. Biometric must be set up again. */
    private suspend fun rekeyNow(pw: CharArray) {
        val v = vault
        val (newKey, rk) = saveMutex.withLock { withContext(Dispatchers.Default) { store.changePassword(v, pw) } }
        key?.fill(0)
        key = newKey
        hasRecovery = true
        disableBiometric()
        settingsStore.setPasswordUsedNow()
        recoveryKeyToShow = rk
        DriveBackup.onVaultChanged(getApplication<Application>())
    }

    /** [old] = current password, or null right after a fresh biometric check ([finishBiometricReauth]). */
    fun changeMasterPassword(old: CharArray?, new: CharArray) {
        val current = key ?: return
        viewModelScope.launch {
            busy = true
            try {
                val ok = if (old == null) SystemClock.elapsedRealtime() - reauthAt < 120_000
                else withContext(Dispatchers.Default) { store.verify(old, current) }
                if (!ok) {
                    showToast(if (old == null) "Confirm with biometrics again" else "Current master password is incorrect")
                    return@launch
                }
                reauthAt = 0
                rekeyNow(new)
                showToast("Master password changed")
                back()
            } catch (e: Exception) {
                showToast("Could not change password: ${e.message}")
            } finally {
                old?.fill('\u0000'); new.fill('\u0000')
                busy = false
            }
        }
    }

    /**
     * Sets up a recovery key (needs the current password).
     * First-time setup keeps the data key, so biometric unlock stays on.
     * Making a replacement key creates a new data key (the old key could otherwise still open new backups)
     * and switches biometric unlock off.
     */
    fun regenerateRecovery(pw: CharArray) {
        val current = key ?: return
        viewModelScope.launch {
            busy = true
            try {
                if (!withContext(Dispatchers.Default) { store.verify(pw, current) }) {
                    showToast("Master password is incorrect")
                    return@launch
                }
                if (!store.hasRecovery) {
                    val v = vault
                    val rk = saveMutex.withLock { withContext(Dispatchers.Default) { store.addRecovery(v, pw, current) } }
                    hasRecovery = true
                    recoveryKeyToShow = rk
                    DriveBackup.onVaultChanged(getApplication<Application>())
                    showToast("Recovery key set up")
                } else {
                    rekeyNow(pw.copyOf())
                    showToast("Biometric unlock was switched off. Turn it on again in Settings.")
                }
            } catch (e: Exception) {
                showToast("Could not create recovery key: ${e.message}")
            } finally {
                pw.fill('\u0000')
                busy = false
            }
        }
    }

    /** Forgot the password on a locked device: recovery key opens the vault, then a new password is set. */
    fun recoverWithKey(recovery: String, newPw: CharArray) {
        viewModelScope.launch {
            busy = true
            try {
                val (v, k) = withContext(Dispatchers.Default) { store.openWithRecovery(recovery) }
                enterUnlocked(v, k)
                disableBiometric()
                rekeyNow(newPw)
                showToast("New master password set")
            } catch (e: WrongPasswordException) {
                showToast("Incorrect recovery key")
            } catch (e: Exception) {
                showToast(e.message ?: "Could not recover the vault")
            } finally {
                newPw.fill('\u0000')
                busy = false
            }
        }
    }

    fun resetVault() {
        ticker?.cancel()
        key?.fill(0)
        key = null
        store.delete()
        DriveBackup.disable(getApplication<Application>())
        BiometricHelper.deleteKey()
        settingsStore.clearAll()
        settings = settingsStore.load()
        vault = Vault()
        AutofillSessionCache.clear()
        stack.clear()
        unlockError = null
        failures = 0
        lockedUntil = 0
        Clip.clearNow(getApplication<Application>())
        phase = Phase.Onboarding
    }

    // ---------------- biometrics ----------------
    fun biometricAvailable(): Boolean = BiometricHelper.isAvailable(getApplication<Application>())

    /** Cipher for unlocking; null if not set up or invalidated. */
    fun biometricUnlockCipher(): Cipher? {
        val (iv, _) = settingsStore.loadBio() ?: return null
        return try {
            BiometricHelper.decryptCipher(iv)
        } catch (e: android.security.keystore.KeyPermanentlyInvalidatedException) {
            // Fingerprints/face were added or removed in system settings: the key can never work again.
            disableBiometric()
            showToast("Biometrics changed on this phone. Turn biometric unlock on again in Settings.")
            null
        } catch (e: Exception) {
            unlockError = "Biometric unlock is not available right now. Use your master password."
            null
        }
    }

    fun finishBiometricUnlock(cipher: Cipher) {
        val (_, ct) = settingsStore.loadBio() ?: return
        viewModelScope.launch {
            busy = true
            try {
                val raw = cipher.doFinal(ct)
                val v = withContext(Dispatchers.Default) { store.openWithKey(raw) }
                opening = true
                delay(950)
                enterUnlocked(v, raw)
            } catch (e: Exception) {
                unlockError = "Biometric unlock failed. Use your master password."
            } finally {
                opening = false
                busy = false
            }
        }
    }

    /** True while biometric unlock is allowed; the password is required again every 14 days. */
    fun biometricAllowed(): Boolean = settings.biometric && settingsStore.daysSincePassword() < 14

    /** Fresh biometric check while unlocked; allows one password change without the old password. */
    fun finishBiometricReauth(cipher: Cipher): Boolean {
        val (_, ct) = settingsStore.loadBio() ?: return false
        val raw = try { cipher.doFinal(ct) } catch (e: Exception) { return false }
        val ok = key?.let { java.security.MessageDigest.isEqual(it, raw) } == true
        raw.fill(0)
        if (ok) reauthAt = SystemClock.elapsedRealtime()
        return ok
    }

    fun biometricEnableCipher(): Cipher? = try {
        BiometricHelper.encryptCipher()
    } catch (e: Exception) {
        showToast("Biometric setup is not possible on this device")
        null
    }

    fun finishBiometricEnable(cipher: Cipher) {
        val k = key ?: return
        try {
            val ct = cipher.doFinal(k)
            settingsStore.saveBio(cipher.iv, ct)
            settingsStore.setPasswordUsedNow()
            updateSettings(settings.copy(biometric = true))
            showToast("Biometric unlock enabled")
        } catch (e: Exception) {
            showToast("Could not enable biometric unlock")
        }
    }

    fun disableBiometric() {
        settingsStore.clearBio()
        BiometricHelper.deleteKey()
        if (settings.biometric) updateSettings(settings.copy(biometric = false))
    }

    // ---------------- backup / import / export ----------------
    private val resolver get() = getApplication<Application>().contentResolver

    fun exportBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                saveMutex.withLock {
                    resolver.openOutputStream(uri)?.use { it.write(store.exportBytes()) }
                }
                showToast("Encrypted backup saved")
            } catch (e: Exception) {
                showToast("Backup failed: ${e.message}")
            }
        }
    }

    class DriveFile(val name: String, val bytes: ByteArray)

    /** Latest backup downloaded from Google Drive, waiting for the password. */
    var driveBackup by mutableStateOf<DriveFile?>(null)
        private set

    fun clearDriveBackup() {
        driveBackup = null
    }

    fun fetchDriveBackup(token: String) {
        viewModelScope.launch {
            busy = true
            try {
                val r = withContext(Dispatchers.IO) { DriveBackup.latest(token) }
                if (r == null) showToast("No Neolock backup found in your Google Drive") else driveBackup = DriveFile(r.first, r.second)
            } catch (e: Exception) {
                showToast("Could not read Google Drive: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    fun restoreBackup(uri: Uri, secret: CharArray, recovery: Boolean = false, newPw: CharArray? = null) {
        viewModelScope.launch {
            val bytes = try {
                withContext(Dispatchers.IO) { resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0) }
            } catch (e: Exception) {
                showToast("Could not read that file"); secret.fill('\u0000'); return@launch
            }
            doRestore(bytes, secret, recovery, newPw)
        }
    }

    fun restoreBytes(bytes: ByteArray, secret: CharArray, recovery: Boolean = false, newPw: CharArray? = null) {
        viewModelScope.launch { doRestore(bytes, secret, recovery, newPw) }
    }

    /** [secret] is the backup's master password, or its recovery key when [recovery] (then [newPw] is required). */
    private suspend fun doRestore(bytes: ByteArray, secret: CharArray, recovery: Boolean, newPw: CharArray?) {
        busy = true
        try {
            val (v, k, meta) = withContext(Dispatchers.Default) { store.openBytes(bytes, secret, recovery) }
            saveMutex.withLock { store.install(bytes, meta) }
            DriveBackup.onVaultChanged(getApplication<Application>())
            if (phase == Phase.Unlocked) disableBiometric()
            key?.fill(0)
            enterUnlocked(v, k, byPassword = !recovery)
            driveBackup = null
            if (recovery && newPw != null) {
                rekeyNow(newPw)
            } else if (!store.hasRecovery) showToast("Backup restored. Set up a recovery key in Settings")
            showToast("Backup restored (${v.entries.size} items)")
        } catch (e: WrongPasswordException) {
            showToast(if (recovery) "Wrong recovery key for that backup" else "Wrong password for that backup")
        } catch (e: Exception) {
            showToast(e.message ?: "Could not restore backup")
        } finally {
            secret.fill('\u0000'); newPw?.fill('\u0000')
            busy = false
        }
    }

    fun exportXml(uri: Uri) {
        val text = WalletXml.export(vault)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                resolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                showToast("XML exported (unencrypted!)")
            } catch (e: Exception) {
                showToast("Export failed: ${e.message}")
            }
        }
    }

    fun importXml(uri: Uri) {
        viewModelScope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.use { String(it.readBytes(), Charsets.UTF_8) } ?: ""
                }
                val r = withContext(Dispatchers.Default) { WalletXml.import(text, vault) }
                if (r.groupsAdded == 0 && r.entriesAdded == 0) showToast("Nothing new to import") else {
                    commit(r.vault)
                    showToast("Imported ${r.groupsAdded} groups, ${r.entriesAdded} items")
                }
            } catch (e: Exception) {
                showToast("Not a valid Wallet XML file")
            }
        }
    }
}
