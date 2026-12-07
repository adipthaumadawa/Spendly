package com.spendly.app.data.security

import org.junit.Assert.*
import org.junit.Test

class PinSecurityTest {
    @Test
    fun verifierUsesUniqueSaltAndRejectsWrongPinOnBothSupportedPlatforms() {
        for (modern in listOf(true, false)) {
            val first = PinVerifier.create("2851".toCharArray(), modern)
            assertTrue(first.matches("2851".toCharArray()))
            assertFalse(first.matches("2850".toCharArray()))
            val another = PinVerifier.create("2851".toCharArray(), modern)
            assertFalse(first.salt.contentEquals(another.salt))
            assertFalse(first.hash.contentEquals(another.hash))
        }
        assertFalse(validPin("285".toCharArray()))
        assertFalse(validPin("2a51".toCharArray()))
    }

    @Test
    fun progressiveDelayUsesElapsedTimeAndRestartsAfterReboot() {
        var attempts = PinAttempts()
        repeat(2) { attempts = attempts.failed(12_000, 4) }
        assertEquals(0L, attempts.delay)
        attempts = attempts.failed(12_000, 4)
        assertEquals(5000L, attempts.delay)
        assertEquals(2000L, attempts.restore(15_000, 4).remaining(15_000))
        assertEquals(5000L, attempts.restore(1000, 5).remaining(1000))
        assertEquals(0L, attempts.remaining(17_000))
        attempts = attempts.failed(18_000, 4)
        assertEquals(10_000L, attempts.delay)
        repeat(20) { attempts = attempts.failed(18_000, 4) }
        assertEquals(300_000L, attempts.delay)
    }

    @Test
    fun lockTimeoutAppliesInForegroundAndAfterBackground() {
        assertFalse(LockTimeout.ThirtySeconds.expired(1_000, 10_000, 30_999))
        assertTrue(LockTimeout.ThirtySeconds.expired(1_000, 10_000, 31_000))
        assertTrue(LockTimeout.OneMinute.expired(1_000, null, 61_000))
        assertFalse(LockTimeout.Immediate.expired(1_000, null, 90_000))
        assertTrue(LockTimeout.Immediate.expired(1_000, 2_000, 2_000))
    }
}
