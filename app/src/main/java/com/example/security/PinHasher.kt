package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Local 4-digit PIN hashing using per-device random salt + SHA-256
 * with constant-time comparison. Plain PIN is never persisted.
 */
object PinHasher {
    private val random = SecureRandom()

    data class HashedPin(val hashHex: String, val saltB64: String)

    fun createHash(pin: String): HashedPin {
        val salt = ByteArray(16)
        random.nextBytes(salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        return HashedPin(hashHex = hash(pin, saltB64), saltB64 = saltB64)
    }

    fun verify(pin: String, storedHashHex: String, saltB64: String): Boolean {
        if (storedHashHex.isBlank() || saltB64.isBlank()) return false
        val computed = hash(pin, saltB64).toByteArray(Charsets.UTF_8)
        val expected = storedHashHex.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(computed, expected)
    }

    private fun hash(pin: String, saltB64: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("FunChatPin:$saltB64:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
