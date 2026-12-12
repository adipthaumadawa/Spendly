package com.spendly.app.data.preferences

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.io.IOException
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal const val OPEN_ADD = "com.spendly.app.OPEN_ADD"
internal const val DAILY_REMINDER = "com.spendly.app.DAILY_REMINDER"

internal fun scheduleReminder(context: Context, preferences: PreferencesState) {
    val alarms = context.getSystemService(AlarmManager::class.java)
    val intent = Intent(context, ReminderReceiver::class.java).setAction(DAILY_REMINDER)
    val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT
    val existing = PendingIntent.getBroadcast(context, 0, intent,
        flags or PendingIntent.FLAG_NO_CREATE)
    val legacy = PendingIntent.getBroadcast(context, 0, intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)
    if (!preferences.reminderEnabled || !notificationAvailable(context, preferences, NoticeKind.Daily)) {
        listOfNotNull(existing, legacy).distinct().forEach { alarms.cancel(it); it.cancel() }
        context.getSystemService(android.app.NotificationManager::class.java).cancel(1)
        return
    }
    // Reconcile on every preference collection/foreground refresh. A PendingIntent can
    // outlive a cancelled alarm, so always call set even when the token already exists.
    if (legacy != null && legacy != existing) {
        alarms.cancel(legacy)
        legacy.cancel()
    }
    val pending = existing ?: PendingIntent.getBroadcast(context, 0, intent, flags)
    val next = nextReminder(ZonedDateTime.now(), LocalTime.of(preferences.reminderHour, preferences.reminderMinute))
    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pending)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = SpendlyPreferences(context)
                val preferences = repository.state.first()
                if (intent.action == DAILY_REMINDER) {
                    val now = ZonedDateTime.now()
                    val day = now.toLocalDate().toEpochDay()
                    if (preferences.reminderEnabled &&
                        reminderDue(now, LocalTime.of(preferences.reminderHour, preferences.reminderMinute)) &&
                        notificationAvailable(context, preferences, NoticeKind.Daily)
                    ) {
                        val notice = SpendlyNotice("daily:$day", NoticeKind.Daily, day, now.toInstant().toEpochMilli())
                        if (repository.recordNotice(notice)) postNotice(context, preferences.language, notice.kind)
                    }
                }
            } catch (_: IOException) {
                // A failed preference read or write should not crash a broadcast receiver.
            } finally {
                try {
                    scheduleReminder(context, SpendlyPreferences(context).state.first())
                } catch (_: IOException) {
                    // The next foreground resume can reconcile scheduling.
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
