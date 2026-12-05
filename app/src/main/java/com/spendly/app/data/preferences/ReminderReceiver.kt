package com.spendly.app.data.preferences

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.spendly.app.MainActivity
import com.spendly.app.R
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal const val OPEN_ADD = "com.spendly.app.OPEN_ADD"
private const val DAILY_REMINDER = "com.spendly.app.DAILY_REMINDER"
private const val CHANNEL = "daily_expenses"

internal fun scheduleReminder(context: Context, preferences: PreferencesState) {
    val alarms = context.getSystemService(AlarmManager::class.java)
    val pending = PendingIntent.getBroadcast(
        context, 0, Intent(context, ReminderReceiver::class.java).setAction(DAILY_REMINDER),
        PendingIntent.FLAG_IMMUTABLE
    )
    if (!preferences.reminderEnabled || !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
        alarms.cancel(pending)
        return
    }
    val next = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, preferences.reminderHour)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
    }
    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val preferences = SpendlyPreferences(context).state.first()
                if (intent.action == DAILY_REMINDER && preferences.reminderEnabled &&
                    NotificationManagerCompat.from(context).areNotificationsEnabled()
                ) {
                    showReminder(context, preferences.language)
                }
                scheduleReminder(context, preferences)
            } finally {
                pending.finish()
            }
        }
    }

    private fun showReminder(context: Context, language: Language) {
        val localized = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language.tag))
        })
        val notifications = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannel(
                NotificationChannel(CHANNEL, localized.getString(R.string.daily_expense_reminder),
                    NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java).setAction(OPEN_ADD)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(localized.getString(R.string.app_name))
            .setContentText(localized.getString(R.string.reminder_notification))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            notifications.notify(1, notification)
        } catch (_: SecurityException) {
            // Android can revoke notification permission while the alarm is being handled.
        }
    }
}
