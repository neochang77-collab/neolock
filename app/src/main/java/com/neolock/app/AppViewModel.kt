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
    var toast by mutableStateOf<Toast?>(null)
        private set
    var unlockError by mutableStateOf<String?>(null)
        private set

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

    private fun enterUnlocked(v: Vault, k: ByteArray) {
        key = k
        vault = v
        stack.clear()
        unlockError = null
        failures = 0
        phase = Phase.Unlocked
        touch()
        startTicker()
    }

    fun lock() {
        ticker?.cancel()
        key?.fill(0)
        key = null
        vault = Vault()
        stack.clear()
        Clip.clearNow(getApplication<Application>())
        if (phase == Phase.Unlocked) phase = Phase.Locked
    }

    // ---------------- vault creation / unlock ----------------
    fun createVault(pw: CharArray, withDefaults: Boolean) {
        viewModelScope.launch {
            busy = true
            try {
                val v = if (withDefaults) Vault(groups = DefaultGroups.create()) else Vault()
                val k = withContext(Dispatchers.Default) { store.create(pw, v) }
                enterUnlocked(v, k)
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
                enterUnlocked(v, k)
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
    }

    fun changeMasterPassword(old: CharArray, new: CharArray) {
        val current = key ?: return
        viewModelScope.launch {
            busy = true
            try {
                val ok = withContext(Dispatchers.Default) { store.verify(old, current) }
                if (!ok) {
                    showToast("Current master password is incorrect")
                    return@launch
                }
                val v = vault
                val newKey = saveMutex.withLock {
                    withContext(Dispatchers.Default) { store.changePassword(v, new) }
                }
                key?.fill(0)
                key = newKey
                disableBiometric()
                showToast("Master password changed")
                back()
            } catch (e: Exception) {
                showToast("Could not change password: ${e.message}")
            } finally {
                old.fill('\u0000'); new.fill('\u0000')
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
        } catch (e: Exception) {
            disableBiometric()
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
                enterUnlocked(v, raw)
            } catch (e: Exception) {
                unlockError = "Biometric unlock failed. Use your master password."
            } finally {
                busy = false
            }
        }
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

    fun restoreBackup(uri: Uri, pw: CharArray) {
        viewModelScope.launch {
            busy = true
            try {
                val bytes = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                }
                val (v, k, meta) = withContext(Dispatchers.Default) { store.openBytes(bytes, pw) }
                saveMutex.withLock { store.install(bytes, meta) }
                if (phase == Phase.Unlocked) disableBiometric()
                key?.fill(0)
                enterUnlocked(v, k)
                showToast("Backup restored (${v.entries.size} items)")
            } catch (e: WrongPasswordException) {
                showToast("Wrong password for that backup")
            } catch (e: Exception) {
                showToast(e.message ?: "Could not restore backup")
            } finally {
                pw.fill('\u0000')
                busy = false
            }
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
