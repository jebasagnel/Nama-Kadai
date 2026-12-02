package com.example.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic helper for Settings passcode hashing and constant-time verification.
 *
 * Uses salted PBKDF2-HMAC-SHA256 (`v2:<iterations>:<saltHex>:<hashHex>`) for all new passcodes
 * and supports transparent verification + upgrade of legacy unsalted SHA-256 hashes.
 */
object PinSecurity {

    private const val PREFIX_V2 = "v2"
    private const val ITERATIONS = 100_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"

    private val secureRandom = SecureRandom()

    fun isValidPinFormat(pin: String): Boolean {
        val trimmed = pin.trim()
        return pin == trimmed && trimmed.length in 4..20
    }

    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val derived = derivePbkdf2(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return "$PREFIX_V2:$ITERATIONS:${toHex(salt)}:${toHex(derived)}"
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (pin.isEmpty() || storedHash.isBlank()) return false
        return if (storedHash.startsWith("$PREFIX_V2:")) {
            verifyV2(pin, storedHash)
        } else {
            verifyLegacySha256(pin, storedHash)
        }
    }

    fun needsUpgrade(storedHash: String): Boolean {
        return storedHash.isNotBlank() && !storedHash.startsWith("$PREFIX_V2:")
    }

    private fun verifyV2(pin: String, storedHash: String): Boolean {
        val parts = storedHash.split(":")
        if (parts.size != 4 || parts[0] != PREFIX_V2) return false
        val iterations = parts[1].toIntOrNull() ?: return false
        if (iterations < 10_000 || iterations > 1_000_000) return false
        val salt = fromHex(parts[2]) ?: return false
        val expectedHash = fromHex(parts[3]) ?: return false
        if (salt.isEmpty() || expectedHash.isEmpty()) return false

        val actualHash = derivePbkdf2(pin.toCharArray(), salt, iterations, expectedHash.size * 8)
        return MessageDigest.isEqual(actualHash, expectedHash)
    }

    private fun verifyLegacySha256(pin: String, storedHash: String): Boolean {
        val expectedBytes = fromHex(storedHash.trim()) ?: return false
        val actualBytes = MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray(Charsets.UTF_8))
        return MessageDigest.isEqual(actualBytes, expectedBytes)
    }

    internal fun legacySha256Hex(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray(Charsets.UTF_8))
        return toHex(digest)
    }

    private fun derivePbkdf2(
        password: CharArray,
        salt: ByteArray,
        iterations: Int,
        keyBits: Int
    ): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, keyBits)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun toHex(bytes: ByteArray): String {
        val hexChars = CharArray(bytes.size * 2)
        val digits = "0123456789abcdef"
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            hexChars[i * 2] = digits[v ushr 4]
            hexChars[i * 2 + 1] = digits[v and 0x0F]
        }
        return String(hexChars)
    }

    private fun fromHex(hex: String): ByteArray? {
        if (hex.isEmpty() || hex.length % 2 != 0) return null
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val hi = Character.digit(hex[i * 2], 16)
            val lo = Character.digit(hex[i * 2 + 1], 16)
            if (hi == -1 || lo == -1) return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }
}
