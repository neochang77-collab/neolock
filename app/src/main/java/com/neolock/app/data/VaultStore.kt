package com.neolock.app.data

import android.util.AtomicFile
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Encrypted single-file vault: filesDir/vault.nlk (also the backup format).
 *
 * v1 (old): the vault is encrypted directly with the key derived from the master password.
 * v2: the vault is encrypted with a random data key (DEK). The DEK is stored twice, wrapped:
 *     "wk" by a key from the master password, "rk" by a key from the recovery key.
 *     Either one can open the vault, so a forgotten password can be recovered with the recovery key.
 * Every password set/change creates a new DEK and a new recovery key.
 */
class VaultStore(dir: File) {
    private val file = File(dir, "vault.nlk")
    private val aad = "NEOLOCK1".toByteArray()
    private val wrapAad = "NEOLOCKW".toByteArray()

    private var meta = Parsed(Crypto.ITERATIONS, ByteArray(0), ByteArray(0), ByteArray(0))

    val hasRecovery: Boolean get() = meta.rk != null

    fun exists(): Boolean = file.exists() && file.length() > 0

    class Parsed(
        val iter: Int, val salt: ByteArray, val iv: ByteArray, val ct: ByteArray,
        val wiv: ByteArray? = null, val wk: ByteArray? = null,
        val rsalt: ByteArray? = null, val riv: ByteArray? = null, val rk: ByteArray? = null,
    )

    private fun b64(s: String) = Base64.decode(s, Base64.NO_WRAP)
    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)

    private fun parse(bytes: ByteArray): Parsed {
        try {
            val o = JSONObject(String(bytes, Charsets.UTF_8))
            if (o.optString("magic") != "NEOLOCK") throw CorruptVaultException("Not a Neolock vault file")
            fun opt(k: String) = if (o.has(k)) b64(o.getString(k)) else null
            return Parsed(
                o.getInt("iter"), b64(o.getString("salt")), b64(o.getString("iv")), b64(o.getString("ct")),
                opt("wiv"), opt("wk"), opt("rsalt"), opt("riv"), opt("rk"),
            )
        } catch (e: CorruptVaultException) {
            throw e
        } catch (e: Exception) {
            throw CorruptVaultException("Vault file is damaged or not a Neolock backup")
        }
    }

    private fun encode(vault: Vault, key: ByteArray, m: Parsed): ByteArray {
        val (iv, ct) = Crypto.encrypt(key, vault.toJson().toString().toByteArray(Charsets.UTF_8), aad)
        meta = Parsed(m.iter, m.salt, iv, ct, m.wiv, m.wk, m.rsalt, m.riv, m.rk)
        return JSONObject().apply {
            put("magic", "NEOLOCK")
            put("v", if (m.wk != null) 2 else 1)
            put("kdf", "PBKDF2-HMAC-SHA256")
            put("iter", m.iter)
            put("salt", b64(m.salt))
            put("iv", b64(iv))
            put("ct", b64(ct))
            if (m.wk != null) {
                put("wiv", b64(m.wiv!!)); put("wk", b64(m.wk))
                if (m.rk != null) { put("rsalt", b64(m.rsalt!!)); put("riv", b64(m.riv!!)); put("rk", b64(m.rk)) }
            }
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

    /** Data key from the master password (v2 unwraps it, v1 is the derived key itself). */
    private fun keyFromPassword(p: Parsed, password: CharArray): ByteArray {
        val k = Crypto.deriveKey(password, p.salt, p.iter)
        return if (p.wk == null) k else Crypto.decrypt(k, p.wiv!!, p.wk, wrapAad)
    }

    private fun keyFromRecovery(p: Parsed, recovery: String): ByteArray {
        if (p.rk == null) throw CorruptVaultException("This vault has no recovery key")
        val k = Crypto.deriveKey(RecoveryKey.normalize(recovery).toCharArray(), p.rsalt!!, p.iter)
        return Crypto.decrypt(k, p.riv!!, p.rk, wrapAad)
    }

    /** New random data key, wrapped by [password] and by a fresh recovery key. Returns (key, recovery key). */
    fun rekey(vault: Vault, password: CharArray): Pair<ByteArray, String> {
        val dek = Crypto.randomBytes(32)
        val recovery = RecoveryKey.generate()
        val salt = Crypto.randomBytes(Crypto.SALT_BYTES)
        val rsalt = Crypto.randomBytes(Crypto.SALT_BYTES)
        val (wiv, wk) = Crypto.encrypt(Crypto.deriveKey(password, salt, Crypto.ITERATIONS), dek, wrapAad)
        val (riv, rk) = Crypto.encrypt(
            Crypto.deriveKey(RecoveryKey.normalize(recovery).toCharArray(), rsalt, Crypto.ITERATIONS), dek, wrapAad,
        )
        writeBytes(encode(vault, dek, Parsed(Crypto.ITERATIONS, salt, ByteArray(0), ByteArray(0), wiv, wk, rsalt, riv, rk)))
        return dek to recovery
    }

    /**
     * Adds a recovery key to an old (v1) vault WITHOUT changing its data key, so biometric unlock
     * (which stores that key) keeps working. Returns the new recovery key.
     */
    fun addRecovery(vault: Vault, password: CharArray, key: ByteArray): String {
        val recovery = RecoveryKey.generate()
        val salt = Crypto.randomBytes(Crypto.SALT_BYTES)
        val rsalt = Crypto.randomBytes(Crypto.SALT_BYTES)
        val (wiv, wk) = Crypto.encrypt(Crypto.deriveKey(password, salt, Crypto.ITERATIONS), key, wrapAad)
        val (riv, rk) = Crypto.encrypt(
            Crypto.deriveKey(RecoveryKey.normalize(recovery).toCharArray(), rsalt, Crypto.ITERATIONS), key, wrapAad,
        )
        writeBytes(encode(vault, key, Parsed(Crypto.ITERATIONS, salt, ByteArray(0), ByteArray(0), wiv, wk, rsalt, riv, rk)))
        return recovery
    }

    fun create(password: CharArray, vault: Vault) = rekey(vault, password)

    fun changePassword(vault: Vault, newPassword: CharArray) = rekey(vault, newPassword)

    fun open(password: CharArray): Pair<Vault, ByteArray> {
        val p = parse(file.readBytes())
        meta = p
        val key = keyFromPassword(p, password)
        return decode(p, key) to key
    }

    /** Opens with the recovery key (forgotten password). Caller must then call [rekey]. */
    fun openWithRecovery(recovery: String): Pair<Vault, ByteArray> {
        val p = parse(file.readBytes())
        meta = p
        val key = keyFromRecovery(p, recovery)
        return decode(p, key) to key
    }

    /** Opens with an already-known data key (biometric unlock). */
    fun openWithKey(key: ByteArray): Vault {
        val p = parse(file.readBytes())
        meta = p
        return decode(p, key)
    }

    fun save(vault: Vault, key: ByteArray) {
        writeBytes(encode(vault, key, meta))
    }

    fun verify(password: CharArray, currentKey: ByteArray): Boolean = try {
        MessageDigest.isEqual(keyFromPassword(meta, password), currentKey)
    } catch (e: WrongPasswordException) {
        false
    }

    fun exportBytes(): ByteArray = file.readBytes()

    /** Opens a backup file's bytes with its password or recovery key, without installing it. */
    fun openBytes(bytes: ByteArray, secret: CharArray, isRecovery: Boolean): Triple<Vault, ByteArray, Parsed> {
        val p = parse(bytes)
        val key = if (isRecovery) keyFromRecovery(p, String(secret)) else keyFromPassword(p, secret)
        return Triple(decode(p, key), key, p)
    }

    /** Replaces the current vault file by a verified backup. */
    fun install(bytes: ByteArray, p: Parsed) {
        meta = p
        writeBytes(bytes)
    }

    fun delete() {
        file.delete()
        File(file.path + ".bak").delete()
        meta = Parsed(Crypto.ITERATIONS, ByteArray(0), ByteArray(0), ByteArray(0))
    }
}

object RecoveryKey {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    /** 24 symbols = 120 bits, shown as XXXX-XXXX-XXXX-XXXX-XXXX-XXXX. */
    fun generate(): String =
        (1..24).map { ALPHABET[Crypto.randomInt(ALPHABET.length)] }.chunked(4).joinToString("-") { it.joinToString("") }

    fun normalize(s: String): String = s.uppercase().filter { it in ALPHABET }
}
