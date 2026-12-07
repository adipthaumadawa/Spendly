package com.spendly.app.data.preferences

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.spendly.app.MainActivity
import com.spendly.app.R
import com.spendly.app.domain.ledger.BudgetPeriod
import com.spendly.app.domain.ledger.BudgetProgress
import com.spendly.app.domain.ledger.BudgetStatus
import com.spendly.app.domain.ledger.ReportPeriod
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.flow.first

private const val DAILY_CHANNEL = "daily_expenses"
private const val BUDGET_CHANNEL = "budget_alerts"
private const val BUDGET_NOTIFICATION_ID = 2

private fun NoticeKind.channel() = if (this == NoticeKind.Daily) DAILY_CHANNEL else BUDGET_CHANNEL

internal fun androidNotificationsAllowed(context: Context): Boolean =
    (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
        context, Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED) && NotificationManagerCompat.from(context).areNotificationsEnabled()

internal fun channelAllowed(context: Context, kind: NoticeKind): Boolean =
    Build.VERSION.SDK_INT < 26 ||
        context.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(kind.channel())?.importance != NotificationManager.IMPORTANCE_NONE

internal fun notificationAvailable(context: Context, state: PreferencesState, kind: NoticeKind): Boolean =
    canDeliverNotifications(state.notificationsEnabled, androidNotificationsAllowed(context), channelAllowed(context, kind))

internal fun ensureNotificationChannels(context: Context, language: Language) {
    if (Build.VERSION.SDK_INT < 26) return
    val localized = context.localized(language)
    context.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(
        NotificationChannel(DAILY_CHANNEL, localized.getString(R.string.daily_expense_reminder),
            NotificationManager.IMPORTANCE_DEFAULT),
        NotificationChannel(BUDGET_CHANNEL, localized.getString(R.string.notice_budget_alerts),
            NotificationManager.IMPORTANCE_DEFAULT)
    ))
}

internal val NoticeKind.title: Int
    get() = when (this) {
        NoticeKind.Daily -> R.string.notice_daily_title
        NoticeKind.NearLimit -> R.string.notice_near_title
        NoticeKind.OverLimit -> R.string.notice_over_title
    }

internal val NoticeKind.message: Int
    get() = when (this) {
        NoticeKind.Daily -> R.string.reminder_notification
        NoticeKind.NearLimit, NoticeKind.OverLimit -> R.string.notice_budget_detail
    }

private fun reminderEntryComponent(context: Context) = ComponentName(context.packageName, "${context.packageName}.ReminderEntry")

internal fun reminderEntryIntent(context: Context): Intent =
    Intent(OPEN_ADD).setComponent(reminderEntryComponent(context))

internal fun isTrustedReminderEntry(context: Context, intent: Intent): Boolean =
    intent.action == OPEN_ADD && intent.component == reminderEntryComponent(context)

internal fun postNotice(context: Context, language: Language, kind: NoticeKind) {
    if (!androidNotificationsAllowed(context)) return
    ensureNotificationChannels(context, language)
    if (!channelAllowed(context, kind)) return
    val localized = context.localized(language)
    val daily = kind == NoticeKind.Daily
    val intent = (if (daily) reminderEntryIntent(context) else Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_MAIN))
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    val id = if (daily) 1 else BUDGET_NOTIFICATION_ID
    val open = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE)
    val notification = NotificationCompat.Builder(context, kind.channel())
        .setSmallIcon(R.drawable.ic_bell)
        .setContentTitle(localized.getString(kind.title))
        .setContentText(localized.getString(kind.message))
        .setStyle(NotificationCompat.BigTextStyle().bigText(localized.getString(kind.message)))
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    try {
        context.getSystemService(NotificationManager::class.java).notify(id, notification)
    } catch (_: SecurityException) {
        // The user may revoke permission between checking and posting.
    }
}

internal fun clearBudgetNotice(context: Context) =
    context.getSystemService(NotificationManager::class.java).cancel(BUDGET_NOTIFICATION_ID)

internal suspend fun notifyBudgetWarnings(context: Context, warnings: List<BudgetProgress>, today: LocalDate) {
    if (warnings.isEmpty()) return
    val repository = SpendlyPreferences(context)
    val state = repository.state.first()
    if (!state.budgetAlerts || !notificationAvailable(context, state, NoticeKind.OverLimit)) return
    val now = System.currentTimeMillis()
    val newNotices = warnings.mapNotNull { progress ->
        val budget = progress.budget
        val period = if (budget.period == BudgetPeriod.Weekly) ReportPeriod.Weekly else ReportPeriod.Monthly
        val kind = when (progress.status) {
            BudgetStatus.OnTrack -> return@mapNotNull null
            BudgetStatus.NearLimit -> NoticeKind.NearLimit
            BudgetStatus.OverLimit -> NoticeKind.OverLimit
        }
        SpendlyNotice("budget:${budget.id}:${budget.period}:${period.start(today).toEpochDay()}",
            kind, today.toEpochDay(), now)
    }.filter { repository.recordNotice(it) }
    newNotices.maxByOrNull { it.kind.priority }?.let { postNotice(context, state.language, it.kind) }
}

private fun Context.localized(language: Language): Context =
    createConfigurationContext(Configuration(resources.configuration).apply {
        setLocale(Locale.forLanguageTag(language.tag))
    })
