package com.neolock.app.data

import android.util.AtomicFile
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Encrypted single-file vault: filesDir/vault.nlk
 *
 *   { "magic":"NEOLOCK", "v":1, "kdf":"PBKDF2-HMAC-SHA256", "iter":600000,
 *     "salt":"<b64>", "iv":"<b64>", "ct":"<b64>" }
 *
 * The whole vault (groups + entries) is one AES-GCM blob, so there is no plaintext metadata.
 * The same file is the backup format: copy it anywhere, restore it with its master password.
 */
class VaultStore(dir: File) {
    private val file = File(dir, "vault.nlk")
    private val aad = "NEOLOCK1".toByteArray()

    private var salt: ByteArray = ByteArray(0)
    private var iterations: Int = Crypto.ITERATIONS

    fun exists(): Boolean = file.exists() && file.length() > 0

    private class Parsed(val iter: Int, val salt: ByteArray, val iv: ByteArray, val ct: ByteArray)

    private fun parse(bytes: ByteArray): Parsed {
        try {
            val o = JSONObject(String(bytes, Charsets.UTF_8))
            if (o.optString("magic") != "NEOLOCK") throw CorruptVaultException("Not a Neolock vault file")
            return Parsed(
                o.getInt("iter"),
                Base64.decode(o.getString("salt"), Base64.NO_WRAP),
                Base64.decode(o.getString("iv"), Base64.NO_WRAP),
                Base64.decode(o.getString("ct"), Base64.NO_WRAP),
            )
        } catch (e: CorruptVaultException) {
            throw e
        } catch (e: Exception) {
            throw CorruptVaultException("Vault file is damaged or not a Neolock backup")
        }
    }

    private fun encode(vault: Vault, key: ByteArray, salt: ByteArray, iter: Int): ByteArray {
        val (iv, ct) = Crypto.encrypt(key, vault.toJson().toString().toByteArray(Charsets.UTF_8), aad)
        return JSONObject().apply {
            put("magic", "NEOLOCK")
            put("v", 1)
            put("kdf", "PBKDF2-HMAC-SHA256")
            put("iter", iter)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("ct", Base64.encodeToString(ct, Base64.NO_WRAP))
        }.toString().toByteArray(Charsets.UTF_8)
    }

    private fun writeBytes(bytes: ByteArray) {
        val af = AtomicFile(file)
        val out = af.startWrite()
        try {
            out.write(bytes)
            af.finishWrite(out)
        } catch (e: Exception) {
            af.failWrite(out)
            throw e
        }
    }

    private fun decode(p: Parsed, key: ByteArray): Vault {
        val plain = Crypto.decrypt(key, p.iv, p.ct, aad)
        return try {
            vaultFromJson(JSONObject(String(plain, Charsets.UTF_8)))
        } catch (e: Exception) {
            throw CorruptVaultException("Vault contents could not be read")
        }
    }

    /** Creates a brand-new vault protected by [password]. Returns the derived key. */
    fun create(password: CharArray, vault: Vault): ByteArray {
        salt = Crypto.randomBytes(Crypto.SALT_BYTES)
        iterations = Crypto.ITERATIONS
        val key = Crypto.deriveKey(password, salt, iterations)
        writeBytes(encode(vault, key, salt, iterations))
        return key
    }

    /** Opens the on-disk vault with the master password. */
    fun open(password: CharArray): Pair<Vault, ByteArray> {
        val p = parse(file.readBytes())
        salt = p.salt
        iterations = p.iter
        val key = Crypto.deriveKey(password, p.salt, p.iter)
        return decode(p, key) to key
    }

    /** Opens with an already-derived key (biometric unlock). */
    fun openWithKey(key: ByteArray): Vault {
        val p = parse(file.readBytes())
        salt = p.salt
        iterations = p.iter
        return decode(p, key)
    }

    fun save(vault: Vault, key: ByteArray) {
        writeBytes(encode(vault, key, salt, iterations))
    }

    fun verify(password: CharArray, currentKey: ByteArray): Boolean {
        val k = Crypto.deriveKey(password, salt, iterations)
        return MessageDigest.isEqual(k, currentKey)
    }

    /** Re-encrypts the vault under a new master password (new salt). Returns the new key. */
    fun changePassword(vault: Vault, newPassword: CharArray): ByteArray {
        salt = Crypto.randomBytes(Crypto.SALT_BYTES)
        iterations = Crypto.ITERATIONS
        val key = Crypto.deriveKey(newPassword, salt, iterations)
        writeBytes(encode(vault, key, salt, iterations))
        return key
    }

    fun exportBytes(): ByteArray = file.readBytes()

    /** Opens a backup file's bytes with its password, without installing it. */
    fun openBytes(bytes: ByteArray, password: CharArray): Triple<Vault, ByteArray, Parsed2> {
        val p = parse(bytes)
        val key = Crypto.deriveKey(password, p.salt, p.iter)
        return Triple(decode(p, key), key, Parsed2(p.salt, p.iter))
    }

    class Parsed2(val salt: ByteArray, val iter: Int)

    /** Replaces the current vault file by a verified backup. */
    fun install(bytes: ByteArray, meta: Parsed2) {
        salt = meta.salt
        iterations = meta.iter
        writeBytes(bytes)
    }

    fun delete() {
        file.delete()
        File(file.path + ".bak").delete()
        salt = ByteArray(0)
    }
}
