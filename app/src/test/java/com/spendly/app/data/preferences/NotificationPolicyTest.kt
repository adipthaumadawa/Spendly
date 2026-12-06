package com.spendly.app.data.preferences

import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class NotificationPolicyTest {
    @Test
    fun remindersUseWallClockTimeAndAdvanceAfterTheSelectedMinute() {
        val now = ZonedDateTime.of(2026, 12, 6, 19, 0, 0, 0, ZoneId.of("Asia/Colombo"))
        val time = LocalTime.of(19, 35)
        val arrival = nextReminder(now, time)
        assertEquals(now.withMinute(35), arrival)
        assertFalse(reminderDue(now, time))
        assertTrue(reminderDue(arrival.plusMinutes(12), time))
        assertEquals(arrival.plusDays(1), nextReminder(arrival, time))
        val moved = now.withZoneSameInstant(ZoneId.of("Asia/Tokyo"))
        assertEquals(LocalTime.of(19, 35), nextReminder(moved, time).toLocalTime())
        assertEquals(7, nextReminder(moved, time).dayOfMonth)
    }

    @Test
    fun daylightSavingGapAndOverlapKeepOneOccurrencePerLocalDate() {
        val zone = ZoneId.of("Europe/Paris")
        val gap = ZonedDateTime.of(2026, 3, 29, 1, 0, 0, 0, zone)
        val time = LocalTime.of(2, 30)
        assertEquals(LocalTime.of(3, 30), nextReminder(gap, time).toLocalTime())
        val overlap = ZonedDateTime.of(2026, 10, 25, 1, 0, 0, 0, zone)
        val first = nextReminder(overlap, time)
        assertEquals(26, nextReminder(first.withLaterOffsetAtOverlap(), time).dayOfMonth)
    }

    @Test
    fun denialAtAnyLevelSuppressesNotificationDelivery() {
        assertTrue(canDeliverNotifications(true, true, true))
        assertFalse(canDeliverNotifications(false, true, true))
        assertFalse(canDeliverNotifications(true, false, true))
        assertFalse(canDeliverNotifications(true, true, false))
    }
}
