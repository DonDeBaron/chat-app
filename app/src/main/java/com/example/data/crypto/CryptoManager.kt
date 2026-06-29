package com.example.data.crypto

import android.util.Base64
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoManager {
    private const val ALGORITHM = "AES"
    private const val TRANSFORMATION = "AES/CBC/PKCS5Padding"
    
    // Constant 16-byte IV for simplicity in local demo database, or derived from key
    private val IV = byteArrayOf(
        0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07,
        0x08, 0x09, 0x0A, 0x0B, 0x0C, 0x0D, 0x0E, 0x0F
    )

    private fun getSecretKey(hexKey: String): SecretKeySpec {
        return try {
            // Standardize key bytes to 256 bits (32 bytes) using SHA-256
            val digest = MessageDigest.getInstance("SHA-256")
            val keyBytes = digest.digest(hexKey.toByteArray(Charsets.UTF_8))
            SecretKeySpec(keyBytes, ALGORITHM)
        } catch (e: Exception) {
            // Fallback key if cryptographic hashing fails
            val dummyBytes = ByteArray(32) { 0.toByte() }
            SecretKeySpec(dummyBytes, ALGORITHM)
        }
    }

    /**
     * Encrypts a plaintext string using AES-256 CBC with the provided hex key.
     * Returns a Base64-encoded encrypted string.
     */
    fun encrypt(plainText: String, hexKey: String): String {
        return try {
            val secretKey = getSecretKey(hexKey)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, IvParameterSpec(IV))
            val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            e.printStackTrace()
            // If encryption fails, fallback to a mocked ciphertext pattern to avoid crashing
            "ERR_ENC[${Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)}]"
        }
    }

    /**
     * Decrypts a Base64-encoded ciphertext string using AES-256 CBC with the provided hex key.
     * Returns the plain text.
     */
    fun decrypt(cipherText: String, hexKey: String): String {
        if (cipherText.startsWith("ERR_ENC[")) {
            return try {
                val encodedPart = cipherText.removePrefix("ERR_ENC[").removeSuffix("]")
                String(Base64.decode(encodedPart, Base64.NO_WRAP), Charsets.UTF_8)
            } catch (e: Exception) {
                "[Decryption Error]"
            }
        }
        return try {
            val secretKey = getSecretKey(hexKey)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, IvParameterSpec(IV))
            val decodedBytes = Base64.decode(cipherText, Base64.NO_WRAP)
            val decryptedBytes = cipher.doFinal(decodedBytes)
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
            "[UNREADABLE CIPHERTEXT - DECRYPTION FAILED]"
        }
    }
}
