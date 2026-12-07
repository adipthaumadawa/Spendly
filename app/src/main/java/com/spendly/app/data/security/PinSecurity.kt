package com.spendly.app.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal const val PIN_LENGTH = 4

internal enum class LockTimeout(val milliseconds: Long) {
    Immediate(0), ThirtySeconds(30_000), OneMinute(60_000), FiveMinutes(300_000);

    fun expired(lastInteraction: Long, backgroundAt: Long?, now: Long): Boolean {
        if (this == Immediate) return backgroundAt != null
        return now - lastInteraction >= milliseconds
    }
}

internal data class PinVerifier(val salt: ByteArray, val hash: ByteArray, val sha256: Boolean) {
    fun matches(pin: CharArray): Boolean {
        val candidate = derivePin(pin, salt, sha256)
        return try { MessageDigest.isEqual(hash, candidate) } finally { candidate.fill(0) }
    }

    companion object {
        fun create(pin: CharArray, sha256: Boolean): PinVerifier {
            val salt = ByteArray(16).also(SecureRandom()::nextBytes)
            return PinVerifier(salt, derivePin(pin, salt, sha256), sha256)
        }
    }
}

internal fun validPin(pin: CharArray): Boolean = pin.size == PIN_LENGTH && pin.all { it in '0'..'9' }

private fun derivePin(pin: CharArray, salt: ByteArray, sha256: Boolean): ByteArray {
    require(validPin(pin))
    val algorithm = if (sha256) "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
    val spec = PBEKeySpec(pin, salt, if (sha256) 600_000 else 1_300_000, 256)
    return try { SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded }
    finally { spec.clearPassword() }
}

internal data class PinAttempts(
    val failures: Int = 0,
    val recordedAt: Long = 0,
    val boot: Int = -1
) {
    val delay: Long get() = if (failures < 3) 0 else minOf(300_000L, 5_000L shl (failures - 3).coerceIn(0, 6))
    fun failed(now: Long, boot: Int) = PinAttempts((failures + 1).coerceAtMost(12), now, boot)
    fun remaining(now: Long): Long = (delay - (now - recordedAt).coerceAtLeast(0)).coerceAtLeast(0)

    // A reboot or an unknown boot counter reapplies the bounded delay once on load.
    fun restore(now: Long, currentBoot: Int): PinAttempts =
        if (delay > 0 && (boot < 0 || boot != currentBoot || now < recordedAt)) copy(recordedAt = now, boot = currentBoot)
        else this
}

internal data class SecurityConfig(
    val verifier: PinVerifier,
    val timeout: LockTimeout = LockTimeout.OneMinute,
    val biometrics: Boolean = false,
    val attempts: PinAttempts = PinAttempts()
)
