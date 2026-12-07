package com.spendly.app.ui.screens.profile

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.spendly.app.ui.screens.security.LocalAppSecurity
import com.spendly.app.ui.screens.security.SecurityAction
import com.spendly.app.ui.screens.security.SecurityPreferences
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.spendly.app.R
import com.spendly.app.data.preferences.*
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.entry.EntryHeading
import com.spendly.app.domain.ledger.LedgerCategory
import com.spendly.app.ui.screens.ledger.categoryLabel
import com.spendly.app.ui.screens.ledger.dateLabel
import com.spendly.app.ui.screens.onboarding.PreferenceSwitch
import java.time.LocalDate

internal fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= 26) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package", context.packageName, null))
    }
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@Composable
internal fun NotificationInbox(
    state: PreferencesState, today: LocalDate, back: () -> Unit,
    onSettings: () -> Unit, onReadAll: () -> Unit, onExpense: () -> Unit, onBudget: () -> Unit
) {
    SpendlyScreen(horizontalPadding = 20.dp) {
        EntryHeading(stringResource(R.string.notifications), back, serif = true)
        SpendlyCard {
            ProfileAction(stringResource(R.string.notice_settings), onSettings)
            if (state.notices.any { !it.read }) ProfileAction(stringResource(R.string.notice_mark_read), onReadAll)
        }
        if (state.notices.isEmpty()) EmptyState(stringResource(R.string.notifications_empty))
        state.notices.groupBy { it.timestamp to it.kind }.values.forEach { group ->
            val notice = group.first()
            SpendlyCard {
                SectionHeading(stringResource(notice.kind.title))
                Text(stringResource(notice.kind.message))
                Text(dateLabel(notice.day, today), style = MaterialTheme.typography.bodySmall)
                if (group.any { !it.read }) Text(stringResource(R.string.notice_unread), style = MaterialTheme.typography.labelMedium)
                ProfileAction(
                    stringResource(if (notice.kind == NoticeKind.Daily) R.string.add_expense else R.string.report_budget),
                    if (notice.kind == NoticeKind.Daily) onExpense else onBudget
                )
            }
        }
    }
}

@Composable
internal fun NotificationSettings(
    state: PreferencesState, back: () -> Unit, master: (Boolean) -> Unit,
    budget: (Boolean) -> Unit, reminder: (Boolean) -> Unit, daily: () -> Unit,
    onPermissionChanged: () -> Unit
) {
    val context = LocalContext.current
    var androidAllowed by remember { mutableStateOf(androidNotificationsAllowed(context)) }
    var dailyAllowed by remember { mutableStateOf(channelAllowed(context, NoticeKind.Daily)) }
    var budgetAllowed by remember { mutableStateOf(channelAllowed(context, NoticeKind.NearLimit)) }
    var requested by rememberSaveable { mutableStateOf(false) }
    val refresh = {
        androidAllowed = androidNotificationsAllowed(context)
        dailyAllowed = channelAllowed(context, NoticeKind.Daily)
        budgetAllowed = channelAllowed(context, NoticeKind.NearLimit)
        onPermissionChanged()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh() }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh() }
    val request = {
        if (Build.VERSION.SDK_INT >= 33 && !requested &&
            androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requested = true
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else openNotificationSettings(context)
    }
    SpendlyScreen(horizontalPadding = 20.dp) {
        EntryHeading(stringResource(R.string.notice_settings), back, serif = true)
        SpendlyCard {
            PreferenceSwitch(stringResource(R.string.notice_master), state.notificationsEnabled) {
                master(it)
                if (it && !androidAllowed && (state.reminderEnabled || state.budgetAlerts)) request()
            }
            Text(stringResource(R.string.notice_master_detail), style = MaterialTheme.typography.bodySmall)
            PreferenceSwitch(stringResource(R.string.notice_budget_alerts), state.budgetAlerts) {
                budget(it)
                if (it && state.notificationsEnabled && !androidAllowed) request()
            }
            PreferenceSwitch(stringResource(R.string.reminders), state.reminderEnabled) {
                reminder(it)
                if (it && state.notificationsEnabled && !androidAllowed) request()
            }
            ProfileAction(stringResource(R.string.daily_expense_reminder), daily)
        }
        if (!androidAllowed || !dailyAllowed || !budgetAllowed) {
            val message = when {
                !androidAllowed -> R.string.notice_android_blocked
                !dailyAllowed && !budgetAllowed -> R.string.notice_channels_blocked
                !dailyAllowed -> R.string.notice_daily_blocked
                else -> R.string.notice_budget_blocked
            }
            SpendlyCard {
                Text(stringResource(message))
                TextButton(request) {
                    Text(stringResource(if (!androidAllowed && !requested && Build.VERSION.SDK_INT >= 33)
                        R.string.allow_reminders else R.string.notice_android_settings),
                        color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
internal fun PrivacyScreen(
    state: PreferencesState, categories: List<LedgerCategory>, back: () -> Unit,
    hideAmounts: (Boolean) -> Unit, learning: (Boolean) -> Unit,
    forget: (String) -> Unit, forgetAll: () -> Unit,
    pennyEnabled: (Boolean) -> Unit, clearPenny: () -> Unit
) {
    var chatCleared by remember { mutableStateOf(false) }
    var confirmingClear by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val security = LocalAppSecurity.current
    var microphone by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED) }
    var allowed by remember { mutableStateOf(androidNotificationsAllowed(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        allowed = androidNotificationsAllowed(context)
        microphone = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp)) {
            EntryHeading(stringResource(R.string.notice_privacy), back, serif = true)
        }
        SpendlyScreen(horizontalPadding = 20.dp) {
            SpendlyCard {
                if (security != null) SecurityPreferences(security)
                PreferenceSwitch(stringResource(R.string.notice_hide_home), Appearance.HideAmounts in state.appearance, hideAmounts)
                Text(stringResource(R.string.penny_hide_help), style = MaterialTheme.typography.bodySmall)
            }
            SectionHeading(stringResource(R.string.notice_permissions))
            SpendlyCard {
                Text(stringResource(if (allowed) R.string.notice_android_allowed else R.string.notice_android_blocked))
                Text(stringResource(if (microphone) R.string.sec_mic_allowed else R.string.sec_mic_denied))
                Text(stringResource(R.string.sec_camera_delegated))
                ProfileAction(stringResource(R.string.sec_permission_settings)) {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
                ProfileAction(stringResource(R.string.notice_android_settings)) { openNotificationSettings(context) }
            }
            Text(stringResource(R.string.sec_processing_privacy))
            SpendlyCard {
                SectionHeading(stringResource(R.string.penny_assistant))
                PreferenceSwitch(stringResource(R.string.penny_enabled), state.pennyAssistantEnabled, pennyEnabled)
                ProfileAction(stringResource(R.string.penny_clear)) { clearPenny(); chatCleared = true }
                if (chatCleared) Text(stringResource(R.string.sec_chat_cleared))
            }
            if (security != null) SpendlyCard {
                SectionHeading(stringResource(R.string.sec_delete_title))
                Text(stringResource(R.string.sec_data_help))
                ProfileAction(stringResource(R.string.sec_delete_action)) { security.verifyFor(SecurityAction.Delete) }
            }
            Text(stringResource(R.string.notice_local_privacy), Modifier.padding(horizontal = 4.dp))
            SectionHeading(stringResource(R.string.expense_memory_heading))
            SpendlyCard {
                PreferenceSwitch(stringResource(R.string.expense_learning_opt_in), state.categoryLearning, learning)
                Text(stringResource(R.string.expense_learning_help), style = MaterialTheme.typography.bodySmall)
            }
            if (state.learnedCategories.isEmpty()) EmptyState(stringResource(R.string.expense_memory_empty))
            else {
                state.learnedCategories.toSortedMap().forEach { (description, category) ->
                    SpendlyCard {
                        SectionHeading(description)
                        Text(if (categories.any { it.id == category }) categoryLabel(category, categories)
                            else stringResource(R.string.expense_memory_category_missing))
                        TextButton({ forget(description) }) {
                            Text(stringResource(R.string.expense_forget_rule, description),
                                color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                TextButton({ confirmingClear = true }) {
                    Text(stringResource(R.string.expense_forget_all), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
    if (confirmingClear) AlertDialog(
        onDismissRequest = { confirmingClear = false },
        title = { Text(stringResource(R.string.expense_forget_all)) },
        text = { Text(stringResource(R.string.expense_forget_detail)) },
        confirmButton = {
            TextButton({ confirmingClear = false; forgetAll() }) {
                Text(stringResource(R.string.confirm_action), color = MaterialTheme.colorScheme.onSurface)
            }
        },
        dismissButton = {
            TextButton({ confirmingClear = false }) {
                Text(stringResource(R.string.cancel_setup), color = MaterialTheme.colorScheme.onSurface)
            }
        }
    )
}
