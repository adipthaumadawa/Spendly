package com.spendly.app.ui.screens.ledger

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.spendly.app.R
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LedgerDatePicker(
    initial: Long,
    latest: LocalDate,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit,
    earliest: LocalDate = LocalDate.of(1900, 1, 1)
) {
    val millisPerDay = 86_400_000L
    val range = earliest.toEpochDay()..latest.toEpochDay()
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = initial.coerceIn(range) * millisPerDay,
        yearRange = earliest.year..latest.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = Math.floorDiv(utcTimeMillis, millisPerDay) in range
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton({
                picker.selectedDateMillis?.let { onSelect(Math.floorDiv(it, millisPerDay)) }
                onDismiss()
            }, enabled = picker.selectedDateMillis != null) {
                Text(stringResource(R.string.confirm_action), color = MaterialTheme.colorScheme.onSurface)
            }
        },
        dismissButton = {
            TextButton(onDismiss) { Text(stringResource(R.string.cancel_setup), color = MaterialTheme.colorScheme.onSurface) }
        }
    ) { DatePicker(picker) }
}
