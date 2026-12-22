package com.zirakusa.stone.core

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * The private folder's PIN is never stored: only a random salt and a slow salted hash (PBKDF2-HMAC-SHA256).
 * Stored form: `pbkdf2-sha256$<iterations>$<salt base64>$<hash base64>`.
 */
object PinHash {
    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 8
    private const val ITERATIONS = 120_000
    private const val PREFIX = "pbkdf2-sha256"

    fun isValidPin(pin: String): Boolean = pin.length in MIN_LENGTH..MAX_LENGTH && pin.all { it in '0'..'9' }

    fun create(pin: String, random: SecureRandom = SecureRandom(), iterations: Int = ITERATIONS): String {
        require(isValidPin(pin)) { "PIN must be $MIN_LENGTH-$MAX_LENGTH digits" }
        val salt = ByteArray(16).also(random::nextBytes)
        val hash = derive(pin, salt, iterations)
        val encoder = Base64.getEncoder()
        return "$PREFIX$$iterations$${encoder.encodeToString(salt)}$${encoder.encodeToString(hash)}"
    }

    fun verify(pin: String, stored: String): Boolean {
        val parts = stored.split('$')
        if (parts.size != 4 || parts[0] != PREFIX) return false
        val iterations = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return false
        val decoder = Base64.getDecoder()
        val salt = runCatching { decoder.decode(parts[2]) }.getOrNull() ?: return false
        val expected = runCatching { decoder.decode(parts[3]) }.getOrNull() ?: return false
        if (!isValidPin(pin)) return false
        return MessageDigest.isEqual(derive(pin, salt, iterations), expected)
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }
}

/** Wrong-PIN pauses: after 5 misses, each further miss waits longer (30 s, 60 s, … up to 10 min). */
object PinAttempts {
    const val FREE_TRIES = 5

    fun lockMs(failures: Int): Long = if (failures < FREE_TRIES) 0L
        else (30_000L shl (failures - FREE_TRIES).coerceAtMost(5)).coerceAtMost(600_000L)
}
