package com.spendly.app.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.data.preferences.*

private val Period.label: Int
    get() = when (this) {
        Period.Monthly -> R.string.per_month
        Period.Weekly -> R.string.per_week
        Period.Custom -> R.string.custom_period
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AllowanceScreen(initial: Allowance?, setup: Boolean, onBack: () -> Unit, onSave: (Allowance?) -> Unit) {
    var period by rememberSaveable { mutableStateOf(initial?.period ?: Period.Monthly) }
    var amount by rememberSaveable { mutableStateOf(initial?.let { allowanceInput(it.minor) }.orEmpty()) }
    var days by rememberSaveable { mutableStateOf(initial?.days?.toString().orEmpty()) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    val back = {
        if (editing) {
            editing = false
            error = false
        } else onBack()
    }
    BackHandler(editing, onBack = back)

    SetupScreen {
        SetupBack(back)
        if (setup) Text(stringResource(R.string.setup_step, 1), style = MaterialTheme.typography.bodySmall)
        SetupHeading(stringResource(if (editing) R.string.allowance_amount else R.string.choose_allowance))
        if (!editing) SetupDescription(stringResource(R.string.allowance_description))

        if (editing) {
            OutlinedTextField(
                value = input,
                onValueChange = { if (it.length <= 21) { input = it; error = false } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.allowance_amount)) },
                prefix = { Text(stringResource(R.string.rupee_prefix)) },
                singleLine = true,
                isError = error,
                supportingText = if (error) ({ Text(stringResource(R.string.invalid_allowance)) }) else null,
                textStyle = MaterialTheme.typography.headlineLarge,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface)
            )
        } else {
            Surface(
                onClick = { input = amount; editing = true; error = false },
                modifier = Modifier.fillMaxWidth().heightIn(min = 130.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.allowance_amount), style = MaterialTheme.typography.labelMedium)
                    Text(
                        if (amount.isEmpty()) stringResource(R.string.entry_amount_empty)
                        else stringResource(R.string.allowance_value, amount),
                        style = MaterialTheme.typography.headlineLarge
                    )
                }
            }
        }

        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Period.entries.forEach { choice ->
                ChoiceChip(stringResource(choice.label), period == choice, { period = choice; error = false })
            }
        }
        if (period == Period.Custom) {
            OutlinedTextField(
                days, { value -> if (value.length <= 3 && value.all { it in '0'..'9' }) { days = value; error = false } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.custom_days)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        } else {
            Text(stringResource(if (period == Period.Monthly) R.string.monthly_help else R.string.weekly_help),
                style = MaterialTheme.typography.bodySmall)
        }

        if (editing) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..9).chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { digit ->
                            Key(digit.toString(), Modifier.weight(1f)) {
                                if (input.length < 21) input += digit
                                error = false
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Key(stringResource(R.string.clear_amount), Modifier.weight(1f)) { input = ""; error = false }
                    Key("0", Modifier.weight(1f)) { if (input.length < 21) input += "0"; error = false }
                    Key(stringResource(R.string.delete_amount), Modifier.weight(1f)) {
                        input = input.dropLast(1)
                        error = false
                    }
                }
            }
            SetupAction(stringResource(R.string.save_allowance), {
                if (allowanceAmount(input) == null) error = true
                else {
                    amount = input.trim()
                    editing = false
                    error = false
                }
            })
        } else {
            val minor = allowanceAmount(amount)
            val duration = days.toIntOrNull()?.takeIf { it in 1..365 }
            if (error) {
                Text(
                    stringResource(if (minor == null) R.string.invalid_allowance else R.string.invalid_days),
                    color = MaterialTheme.colorScheme.error
                )
            }
            SetupAction(stringResource(if (setup) R.string.continue_entry else R.string.save_allowance), {
                if (minor == null || (period == Period.Custom && duration == null)) error = true
                else onSave(Allowance(minor, period, duration.takeIf { period == Period.Custom }))
            })
            if (setup || initial != null) {
                SetupSkip(stringResource(if (setup) R.string.skip_for_now else R.string.remove_allowance)) { onSave(null) }
            }
        }
    }
}

@Composable
private fun Key(value: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick, modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
        Box(Modifier.heightIn(min = 52.dp).padding(4.dp), contentAlignment = Alignment.Center) {
            Text(
                value,
                style = if (value.length == 1) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.labelMedium
            )
        }
    }
}
