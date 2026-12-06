package com.spendly.app.ui.screens.onboarding

import android.Manifest
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spendly.app.data.preferences.androidNotificationsAllowed
import com.spendly.app.data.preferences.channelAllowed
import com.spendly.app.data.preferences.NoticeKind
import com.spendly.app.R
import com.spendly.app.data.preferences.PreferencesState
import com.spendly.app.ui.components.SpendlyCard
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ReminderScreen(
    initial: PreferencesState,
    setup: Boolean,
    onBack: () -> Unit,
    onSave: (Boolean, Int, Int) -> Unit
) {
    val context = LocalContext.current
    var enabled by rememberSaveable { mutableStateOf(initial.reminderEnabled) }
    var hour by rememberSaveable { mutableIntStateOf(initial.reminderHour) }
    var minute by rememberSaveable { mutableIntStateOf(initial.reminderMinute) }
    var chooseTime by rememberSaveable { mutableStateOf(false) }
    var permissionSheet by rememberSaveable { mutableStateOf(false) }
    var blocked by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onSave(true, hour, minute)
        else if (setup) onSave(false, hour, minute)
        else blocked = true
    }

    SetupScreen(gradient = Color(if (setup) 0xFFF5FDFB else 0xFFF7FFFF)) {
        SetupBack(onBack)
        if (setup) Text(stringResource(R.string.setup_step, 3), style = MaterialTheme.typography.bodySmall)
        SetupHeading(stringResource(if (setup) R.string.set_reminder else R.string.reminders))
        SetupDescription(stringResource(R.string.reminder_description))
        if (setup) Artwork(R.drawable.penny_reminder, Modifier.fillMaxWidth().height(152.dp))
        SpendlyCard {
            PreferenceSwitch(stringResource(R.string.enable_reminders), enabled) { enabled = it; blocked = false }
            if (!setup) Text(stringResource(R.string.daily_expense_reminder), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.reminder_time), style = MaterialTheme.typography.labelMedium)
            FlowRow(
                Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (19..21).forEach { candidate ->
                    val time = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, candidate)
                        set(Calendar.MINUTE, 0)
                    }.time
                    ChoiceChip(DateFormat.getTimeFormat(context).format(time), hour == candidate && minute == 0,
                        { hour = candidate; minute = 0 }, enabled = enabled)
                }
            }
            if (!setup) {
                val selected = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                }.time
                TextButton({ chooseTime = true }) {
                    Text(stringResource(R.string.notice_customize_time, DateFormat.getTimeFormat(context).format(selected)),
                        color = MaterialTheme.colorScheme.onSurface)
                }
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.notice_review_reminder), style = MaterialTheme.typography.labelMedium)
                        Text(stringResource(R.string.reminder_notification))
                    }
                }
            }
            Text(stringResource(R.string.every_day), style = MaterialTheme.typography.bodyMedium)
        }
        if (!setup) {
            Text(stringResource(R.string.notice_inexact), style = MaterialTheme.typography.bodySmall)
            if (enabled && (!initial.notificationsEnabled || !channelAllowed(context, NoticeKind.Daily))) {
                Text(stringResource(R.string.notice_settings_required))
            }
        }
        if (blocked) {
            Text(stringResource(R.string.reminder_blocked), color = MaterialTheme.colorScheme.error)
            if (!setup) TextButton({ com.spendly.app.ui.screens.profile.openNotificationSettings(context) }) {
                Text(stringResource(R.string.notice_android_settings), color = MaterialTheme.colorScheme.onSurface)
            }
        }
        SetupAction(stringResource(if (setup) R.string.continue_entry else R.string.save_preferences), {
            when {
                !enabled -> onSave(false, hour, minute)
                !initial.notificationsEnabled || androidNotificationsAllowed(context) -> onSave(true, hour, minute)
                else -> permissionSheet = true
            }
        })
        if (setup) SetupSkip(stringResource(R.string.skip_for_now)) { onSave(false, hour, minute) }
    }

    if (chooseTime) {
        val time = rememberTimePickerState(hour, minute, DateFormat.is24HourFormat(context))
        AlertDialog(onDismissRequest = { chooseTime = false },
            title = { Text(stringResource(R.string.reminder_time)) },
            text = { TimeInput(time) },
            confirmButton = {
                TextButton({
                    hour = time.hour
                    minute = time.minute
                    chooseTime = false
                }) { Text(stringResource(R.string.confirm_action), color = MaterialTheme.colorScheme.onSurface) }
            },
            dismissButton = {
                TextButton({ chooseTime = false }) {
                    Text(stringResource(R.string.cancel_setup), color = MaterialTheme.colorScheme.onSurface)
                }
            })
    }

    if (permissionSheet) {
        ModalBottomSheet(onDismissRequest = { permissionSheet = false }, containerColor = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(stringResource(R.string.allow_reminders_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.allow_reminders_detail))
                SetupAction(stringResource(R.string.allow_reminders), {
                    permissionSheet = false
                    if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else {
                        blocked = true
                    }
                })
                SetupSkip(stringResource(R.string.not_now)) {
                    permissionSheet = false
                    onSave(false, hour, minute)
                }
            }
        }
    }
}
