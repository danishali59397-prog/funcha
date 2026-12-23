package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Native AES-256-GCM encryption for Live Rooms.
 * Key is derived from the shared Room Secret Passphrase using PBKDF2WithHmacSHA256
 * with a deterministic per-room salt so both phones derive the same key without sending the salt.
 */
object RoomCrypto {
    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val KEY_LENGTH_BITS = 256
    private const val IV_LENGTH_BYTES = 12
    private const val TAG_LENGTH_BITS = 128
    private const val PBKDF2_ITERATIONS = 100_000
    private val secureRandom = SecureRandom()

    private const val PUSH_CHARS = "-0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ_abcdefghijklmnopqrstuvwxyz"
    private var lastPushTime = 0L
    private val lastRandChars = IntArray(12)
    private val pushLock = Any()

    /**
     * Generates a 20-character lexicographically sortable Firebase Push ID
     * equivalent to FirebaseDatabase push().key, strictly monotonic per device.
     */
    fun generateFirebasePushKey(nowMs: Long = System.currentTimeMillis()): String = synchronized(pushLock) {
        var now = nowMs
        val duplicateTime = (now == lastPushTime)
        lastPushTime = now

        val timeStampChars = CharArray(8)
        for (i in 7 downTo 0) {
            timeStampChars[i] = PUSH_CHARS[(now % 64L).toInt()]
            now /= 64L
        }

        if (!duplicateTime) {
            for (i in 0 until 12) {
                lastRandChars[i] = secureRandom.nextInt(64)
            }
        } else {
            var i = 11
            while (i >= 0 && lastRandChars[i] == 63) {
                lastRandChars[i] = 0
                i--
            }
            if (i >= 0) {
                lastRandChars[i]++
            }
        }

        buildString(20) {
            append(timeStampChars)
            for (i in 0 until 12) {
                append(PUSH_CHARS[lastRandChars[i]])
            }
        }
    }

    fun generateRoomId(length: Int = 12): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789abcdefghjkmnpqrstuvwxyz"
        return buildString(length) {
            repeat(length) {
                append(alphabet[secureRandom.nextInt(alphabet.length)])
            }
        }
    }

    /** Generates a short unambiguous user code like FC-7K2M-9P4Q. */
    fun generateFunChatId(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        fun block(len: Int) = buildString(len) {
            repeat(len) { append(alphabet[secureRandom.nextInt(alphabet.length)]) }
        }
        return "FC-${block(4)}-${block(4)}"
    }

    /** Normalizes flexible user input (e.g. "fc7k2m9p4q" or "FC-7K2M-9P4Q") into "FC-XXXX-XXXX", or null if invalid. */
    fun normalizeFunChatId(raw: String): String? {
        val compact = raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        val core = if (compact.length == 10 && compact.startsWith("FC")) {
            compact.substring(2)
        } else if (compact.length == 8) {
            compact
        } else {
            return null
        }
        return "FC-${core.substring(0, 4)}-${core.substring(4, 8)}"
    }

    /**
     * Derives a deterministic 16-hex-char shared roomId by sorting both FunChat IDs
     * alphabetically and hashing them with SHA-256 so both phones join the exact same room.
     */
    fun derivePairRoomId(idA: String, idB: String): String {
        val a = normalizeFunChatId(idA) ?: idA.trim().uppercase()
        val b = normalizeFunChatId(idB) ?: idB.trim().uppercase()
        val minId = minOf(a, b)
        val maxId = maxOf(a, b)
        val hash = MessageDigest.getInstance("SHA-256")
            .digest("$minId:$maxId".toByteArray(Charsets.UTF_8))
        return hash.take(8).joinToString("") { "%02x".format(it) }
    }

    /**
     * Canonical deterministic secret string for two paired FunChat IDs:
     * "funchat-e2e:<minId>:<maxId>".
     */
    fun derivePairCanonicalSecret(idA: String, idB: String): String {
        val a = normalizeFunChatId(idA) ?: idA.trim().uppercase()
        val b = normalizeFunChatId(idB) ?: idB.trim().uppercase()
        val minId = minOf(a, b)
        val maxId = maxOf(a, b)
        return "funchat-e2e:$minId:$maxId"
    }

    /**
     * Derives the exact 256-bit AES key from SHA-256("funchat-e2e:" + minId + ":" + maxId)
     * so both phones automatically share the same AES-256-GCM key with zero passphrase sharing.
     */
    fun derivePairKey(idA: String, idB: String): SecretKeySpec {
        return derivePairKeyFromCanonical(derivePairCanonicalSecret(idA, idB))
    }

    fun derivePairKeyFromCanonical(canonicalSecret: String): SecretKeySpec {
        val keyBytes = MessageDigest.getInstance("SHA-256")
            .digest(canonicalSecret.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    /**
     * Derives a lightweight, alphanumeric-only inbox node ID inside rooms/{roomId}
     * (e.g. "inboxFC7K2M9P4Q") so it matches /^[A-Za-z0-9]{8,24}$/ with zero RTDB rule changes.
     */
    fun deriveInboxRoomId(funChatId: String): String {
        val normalized = normalizeFunChatId(funChatId) ?: funChatId.trim().uppercase()
        val compact = normalized.replace(Regex("[^A-Z0-9]"), "")
        return "inbox$compact"
    }

    /**
     * Deterministic AES-256 key used to encrypt/decrypt lightweight inbox pings for a FunChat ID.
     */
    fun deriveInboxKey(targetFunChatId: String): SecretKeySpec {
        val normalized = normalizeFunChatId(targetFunChatId) ?: targetFunChatId.trim().uppercase()
        val keyBytes = MessageDigest.getInstance("SHA-256")
            .digest("funchat-inbox:$normalized".toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    /**
     * Legacy helper retained for backward compatibility with older saved rooms.
     */
    fun derivePairPassphrase(idA: String, idB: String): String = derivePairCanonicalSecret(idA, idB)

    private fun deriveSalt(roomId: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest("FunChat-RoomSalt-v1:${roomId.trim()}".toByteArray(Charsets.UTF_8))
    }

    fun deriveKey(passphrase: String, roomId: String): SecretKeySpec {
        val salt = deriveSalt(roomId)
        val spec = PBEKeySpec(
            passphrase.toCharArray(),
            salt,
            PBKDF2_ITERATIONS,
            KEY_LENGTH_BITS
        )
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }

    data class EncryptedPayload(val ivB64: String, val ctB64: String)

    fun encrypt(plaintext: String, key: SecretKeySpec): EncryptedPayload {
        val iv = ByteArray(IV_LENGTH_BYTES)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance(ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return EncryptedPayload(
            ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            ctB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        )
    }

    fun decrypt(ivB64: String, ctB64: String, key: SecretKeySpec): Result<String> = runCatching {
        val iv = Base64.decode(ivB64, Base64.NO_WRAP)
        val ct = Base64.decode(ctB64, Base64.NO_WRAP)
        require(iv.size == IV_LENGTH_BYTES) { "Invalid IV length" }
        val cipher = Cipher.getInstance(ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val plainBytes = cipher.doFinal(ct)
        String(plainBytes, Charsets.UTF_8)
    }

    private const val BACKUP_FORMAT = "funchat_encrypted_backup"
    private const val BACKUP_SALT_BYTES = 16

    fun encryptBackup(plaintext: String, password: String): Result<String> = runCatching {
        require(password.length >= 4) { "Backup password must be at least 4 characters." }
        val salt = ByteArray(BACKUP_SALT_BYTES).also { secureRandom.nextBytes(it) }
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        val key = SecretKeySpec(keyBytes, "AES")
        val payload = encrypt(plaintext, key)
        org.json.JSONObject().apply {
            put("v", 1)
            put("format", BACKUP_FORMAT)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", payload.ivB64)
            put("ct", payload.ctB64)
        }.toString()
    }

    fun decryptBackup(envelopeText: String, password: String): Result<String> = runCatching {
        require(password.isNotBlank()) { "Enter your backup password." }
        val obj = org.json.JSONObject(envelopeText)
        require(obj.optString("format") == BACKUP_FORMAT) { "Not a valid encrypted .funchat backup file." }
        val saltB64 = obj.optString("salt", "")
        val ivB64 = obj.optString("iv", "")
        val ctB64 = obj.optString("ct", "")
        require(saltB64.isNotBlank() && ivB64.isNotBlank() && ctB64.isNotBlank()) { "Backup file is incomplete." }
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        require(salt.size == BACKUP_SALT_BYTES) { "Invalid backup salt." }
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        val key = SecretKeySpec(keyBytes, "AES")
        decrypt(ivB64, ctB64, key).getOrElse {
            error("Wrong password or corrupted backup file.")
        }
    }
}
