package com.neolock.app.data

import android.content.Context
import android.util.Base64

data class Settings(
    val alphaGroups: Boolean = false,
    val alphaFields: Boolean = false,
    /** Items inside a group: A–Z (default, as before) or the order the person arranged. */
    val alphaEntries: Boolean = true,
    /** Seconds of inactivity/background before locking. 0 = lock as soon as the app is left. */
    val lockSec: Int = 60,
    /** Seconds until a copied secret is wiped from the clipboard. 0 = never. */
    val clipSec: Int = 30,
    val blockScreenshots: Boolean = true,
    val biometric: Boolean = false,
    /** Theme appearance: false = Obsidian Dark (default), true = Porcelain Light. */
    val lightMode: Boolean = false,
    /** Allow Neolock to suggest and fill logins in other apps and browsers. */
    val autofillEnabled: Boolean = false,
)

class SettingsStore(context: Context) {
    private val sp = context.getSharedPreferences("neolock_settings", Context.MODE_PRIVATE)

    fun load() = Settings(
        alphaGroups = sp.getBoolean("alphaGroups", false),
        alphaFields = sp.getBoolean("alphaFields", false),
        alphaEntries = sp.getBoolean("alphaEntries", true),
        lockSec = sp.getInt("lockSec", 60),
        clipSec = sp.getInt("clipSec", 30),
        blockScreenshots = sp.getBoolean("blockScreenshots", true),
        biometric = sp.getBoolean("biometric", false),
        lightMode = sp.getBoolean("lightMode", false),
        autofillEnabled = sp.getBoolean("autofillEnabled", false),
    )

    fun save(s: Settings) {
        sp.edit()
            .putBoolean("alphaGroups", s.alphaGroups)
            .putBoolean("alphaFields", s.alphaFields)
            .putBoolean("alphaEntries", s.alphaEntries)
            .putInt("lockSec", s.lockSec)
            .putInt("clipSec", s.clipSec)
            .putBoolean("blockScreenshots", s.blockScreenshots)
            .putBoolean("biometric", s.biometric)
            .putBoolean("lightMode", s.lightMode)
            .putBoolean("autofillEnabled", s.autofillEnabled)
            .apply()
    }

    // Biometric-wrapped vault key (ciphertext is useless without the Keystore key + a fingerprint/face scan).
    fun saveBio(iv: ByteArray, ct: ByteArray) {
        sp.edit()
            .putString("bio_iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            .putString("bio_ct", Base64.encodeToString(ct, Base64.NO_WRAP))
            .apply()
    }

    fun loadBio(): Pair<ByteArray, ByteArray>? {
        val iv = sp.getString("bio_iv", null) ?: return null
        val ct = sp.getString("bio_ct", null) ?: return null
        return Base64.decode(iv, Base64.NO_WRAP) to Base64.decode(ct, Base64.NO_WRAP)
    }

    fun clearBio() {
        sp.edit().remove("bio_iv").remove("bio_ct").apply()
    }

    /** Days since the master password was last typed (the first call after an update starts the clock). */
    fun daysSincePassword(): Long {
        val t = sp.getLong("pwAt", 0L)
        if (t == 0L) { setPasswordUsedNow(); return 0 }
        return (System.currentTimeMillis() - t) / 86_400_000L
    }

    fun setPasswordUsedNow() {
        sp.edit().putLong("pwAt", System.currentTimeMillis()).apply()
    }

    fun clearAll() {
        sp.edit().clear().apply()
    }
}
