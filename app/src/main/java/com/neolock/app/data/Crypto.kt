package com.neolock.app.data

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class WrongPasswordException : Exception("Incorrect master password")
class CorruptVaultException(msg: String) : Exception(msg)

/**
 * Key derivation: PBKDF2-HMAC-SHA256 (600k iterations, 256-bit output).
 * Encryption: AES-256-GCM with a fresh random 96-bit IV for every save (authenticated).
 */
object Crypto {
    const val ITERATIONS = 600_000
    const val SALT_BYTES = 16
    const val IV_BYTES = 12
    private val random = SecureRandom()

    fun randomBytes(n: Int): ByteArray = ByteArray(n).also { random.nextBytes(it) }

    fun randomInt(bound: Int): Int = random.nextInt(bound)

    fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, 256)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    /** Returns (iv, ciphertext+tag). */
    fun encrypt(key: ByteArray, plain: ByteArray, aad: ByteArray): Pair<ByteArray, ByteArray> {
        val iv = randomBytes(IV_BYTES)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        cipher.updateAAD(aad)
        return iv to cipher.doFinal(plain)
    }

    fun decrypt(key: ByteArray, iv: ByteArray, data: ByteArray, aad: ByteArray): ByteArray {
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
            cipher.updateAAD(aad)
            return cipher.doFinal(data)
        } catch (e: GeneralSecurityException) {
            // GCM tag mismatch == wrong key (wrong password) or tampered file.
            throw WrongPasswordException()
        }
    }
}
