package com.spendly.app

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import java.util.Locale
import com.spendly.app.data.preferences.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class NotificationPreferencesTest {
    private fun activeReminderCount(): Int {
        val descriptor = InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("dumpsys alarm")
        val dump = ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
        // Exclude removal history: PendingIntent tokens can remain there after an alarm is canceled.
        val active = dump.substringAfter("pending alarms:", "").substringBefore("Removal history:")
        return active.windowed(DAILY_REMINDER.length).count { it == DAILY_REMINDER }
    }

    @Test
    fun androidAlarmIdentityIsReusedAndNotificationUsesTheSelectedLanguage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = context.getSystemService(NotificationManager::class.java)
        val enabled = PreferencesState(reminderEnabled = true, reminderHour = 6, reminderMinute = 45)
        val intent = Intent(context, ReminderReceiver::class.java).setAction(DAILY_REMINDER)
        fun alarm() = PendingIntent.getBroadcast(context, 0, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT)
        scheduleReminder(context, enabled.copy(reminderEnabled = false))
        assertNull(alarm())
        if (Build.VERSION.SDK_INT >= 33 && !androidNotificationsAllowed(context)) {
            scheduleReminder(context, enabled)
            assertNull(alarm())
            postNotice(context, Language.Tamil, NoticeKind.Daily)
            assertTrue(manager.activeNotifications.none { it.id == 1 })
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        try {
            assertTrue(androidNotificationsAllowed(context))
            ensureNotificationChannels(context, Language.Tamil)
            if (Build.VERSION.SDK_INT >= 26) {
                assertNotNull(manager.getNotificationChannel("daily_expenses"))
                assertNotNull(manager.getNotificationChannel("budget_alerts"))
            }
            scheduleReminder(context, enabled)
            val first = checkNotNull(alarm())
            assertEquals(1, activeReminderCount())
            scheduleReminder(context, enabled.copy(reminderMinute = 35))
            assertEquals(first, alarm())
            assertEquals(1, activeReminderCount())
            // Cancel only the alarm, leaving the PendingIntent token behind as can happen
            // after external cancellation. Startup reconciliation must schedule it again.
            context.getSystemService(android.app.AlarmManager::class.java).cancel(first)
            assertNotNull(alarm())
            assertEquals(0, activeReminderCount())
            scheduleReminder(context, enabled)
            assertEquals(first, alarm())
            assertEquals(1, activeReminderCount())
            postNotice(context, Language.Tamil, NoticeKind.Daily)
            val deadline = android.os.SystemClock.elapsedRealtime() + 4_000
            while (manager.activeNotifications.none { it.id == 1 } &&
                android.os.SystemClock.elapsedRealtime() < deadline
            ) Thread.sleep(50)
            val notice = manager.activeNotifications.single { it.id == 1 }.notification
            val tamil = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
                setLocale(Locale.forLanguageTag("ta"))
            })
            assertEquals(tamil.getString(R.string.notice_daily_title), notice.extras.getCharSequence(Notification.EXTRA_TITLE))
            assertNotNull(notice.contentIntent)
        } finally {
            scheduleReminder(context, enabled.copy(reminderEnabled = false))
        }
        assertNull(alarm())
    }

    @Test
    fun preservesLegacyDefaultsAndPersistsAppearanceTimeAndAlerts() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = context.cacheDir.resolve("notification-test-${System.nanoTime()}.preferences_pb")
        var scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        fun open() = SpendlyPreferences(PreferenceDataStoreFactory.create(scope = scope) { file })
        try {
            val original = open()
            original.saveReminder(true, 21, false)
            assertEquals(0, original.state.first().reminderMinute)
            assertTrue(original.state.first().notificationsEnabled)
            assertFalse(original.state.first().budgetAlerts)
            original.saveReminder(true, 6, false, 45)
            original.setTextSize(TextSize.Large)
            Appearance.entries.forEach { original.setAppearance(it, true) }
            original.setBudgetAlerts(true)
            val daily = SpendlyNotice("daily:100", NoticeKind.Daily, 100, 1L)
            val near = SpendlyNotice("budget:id:Weekly:98", NoticeKind.NearLimit, 100, 2L)
            assertTrue(original.recordNotice(daily))
            assertFalse(original.recordNotice(daily.copy(timestamp = 2L)))
            assertTrue(original.recordNotice(near))
            assertFalse(original.recordNotice(near.copy(timestamp = 3L)))
            assertTrue(original.recordNotice(near.copy(kind = NoticeKind.OverLimit, timestamp = 4L)))
            assertFalse(original.recordNotice(near.copy(timestamp = 5L)))
            assertTrue(original.recordNotice(near.copy(key = "budget:id:Weekly:105", day = 106)))
            original.markNoticesRead()
            original.setNotifications(false)
            assertFalse(original.recordNotice(daily.copy(key = "daily:107", day = 107)))
            scope.coroutineContext[Job]?.cancelAndJoin()
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val restored = open()
            val state = restored.state.first()
            assertEquals(6, state.reminderHour)
            assertEquals(45, state.reminderMinute)
            assertEquals(TextSize.Large, state.textSize)
            assertEquals(Appearance.entries.toSet(), state.appearance)
            assertFalse(state.notificationsEnabled)
            assertTrue(state.budgetAlerts)
            assertTrue(state.reminderEnabled)
            assertEquals(4, state.notices.size)
            assertTrue(state.notices.all { it.read })
        } finally {
            scope.coroutineContext[Job]?.cancelAndJoin()
            file.delete()
        }
        Unit
    }
}
