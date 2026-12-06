package com.spendly.app.data.preferences

import java.time.LocalTime
import java.time.ZonedDateTime

internal enum class NoticeKind(val priority: Int) { Daily(0), NearLimit(1), OverLimit(2) }

internal data class SpendlyNotice(
    val key: String,
    val kind: NoticeKind,
    val day: Long,
    val timestamp: Long,
    val read: Boolean = false
) {
    fun encode() = "$key|${kind.name}|$day|$timestamp|$read"
}

internal fun decodeNotice(value: String): SpendlyNotice? {
    val parts = value.split('|')
    if (parts.size != 5) return null
    val kind = NoticeKind.entries.firstOrNull { it.name == parts[1] } ?: return null
    val day = parts[2].toLongOrNull() ?: return null
    val timestamp = parts[3].toLongOrNull() ?: return null
    return SpendlyNotice(parts[0], kind, day, timestamp, parts[4] == "true")
}

internal fun nextReminder(now: ZonedDateTime, time: LocalTime): ZonedDateTime {
    val date = now.toLocalDate()
    val today = date.atTime(time).atZone(now.zone)
    return if (today.isAfter(now)) today else date.plusDays(1).atTime(time).atZone(now.zone)
}

internal fun reminderDue(now: ZonedDateTime, time: LocalTime): Boolean =
    !now.isBefore(now.toLocalDate().atTime(time).atZone(now.zone))

internal fun canDeliverNotifications(masterEnabled: Boolean, androidAllowed: Boolean, channelAllowed: Boolean): Boolean =
    masterEnabled && androidAllowed && channelAllowed
