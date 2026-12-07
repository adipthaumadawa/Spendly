package com.spendly.app.ui.screens.entry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.data.preferences.allowanceAmount
import com.spendly.app.domain.ledger.*
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.ledger.*
import com.spendly.app.ui.screens.onboarding.ChoiceChip
import com.spendly.app.ui.screens.onboarding.PreferenceSwitch
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TransactionForm(
    draft: EntryDraft,
    content: LedgerContent,
    operation: LedgerOperation,
    review: Boolean,
    onChange: ((EntryDraft) -> EntryDraft) -> Unit,
    onBack: () -> Unit,
    onEditAmount: () -> Unit,
    onDiscard: () -> Unit,
    learned: Map<String, String>,
    learningEnabled: Boolean,
    rememberCategory: Boolean,
    onRememberCategory: (Boolean) -> Unit,
    receiptText: String? = null,
    onContinue: () -> Unit
) {
    val income = draft.kind == TransactionKind.Income
    val editing = draft.originalUpdatedAt != null
    val receipt = draft.source == EntrySource.Receipt
    val inferred = draft.source in setOf(EntrySource.Text, EntrySource.Voice, EntrySource.Receipt)
    val keypad = !review && (income || !inferred)
    val enabled = !operation.busy && operation.result == null
    val choices = content.choices + content.categories.filter { it.id == draft.categoryId && it !in content.choices }
    val suggested = remember(draft.note, choices, learned, income, receiptText) {
        val available = choices.mapTo(mutableSetOf()) { it.id }
        if (income) null else suggestCategory(draft.note, available, learned)
            ?: receiptText?.let { suggestCategory(it, available) }
    }

    SpendlyScreen {
        EntryHeading(stringResource(when {
            review && editing -> R.string.review_changes
            review -> R.string.review_expense
            editing -> R.string.edit_transaction
            income -> R.string.record_income
            else -> R.string.new_expense
        }), { if (enabled) onBack() })

        if (keypad || review) {
            SpendlyCard(Modifier.heightIn(min = 122.dp)) {
                Text(stringResource(R.string.entry_amount), style = MaterialTheme.typography.labelMedium)
                val parsed = allowanceAmount(draft.amount)
                Text(
                    if (parsed != null && !draft.amount.endsWith('.')) money(parsed)
                    else if (draft.amount.isNotEmpty()) stringResource(R.string.allowance_value, draft.amount)
                    else stringResource(R.string.entry_amount_empty),
                    style = MaterialTheme.typography.headlineLarge
                )
                if (review) TextButton(onClick = onEditAmount, enabled = enabled) {
                    Text(stringResource(R.string.edit_amount), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        } else {
            OutlinedTextField(
                draft.amount, { value -> onChange { it.copy(amount = value.take(22)) } },
                Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                label = { Text(stringResource(R.string.entry_amount)) },
                isError = operation.error == EntryError.Amount,
                shape = RoundedCornerShape(20.dp),
                colors = ledgerFieldColors()
            )
        }
        if (operation.error != null) {
            Text(stringResource(operation.error.label), color = MaterialTheme.colorScheme.error)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (review || income) Text(
                stringResource(if (income) R.string.income_source else R.string.transaction_category),
                style = MaterialTheme.typography.labelMedium
            )
            FlowRow(
                Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (income) IncomeSource.entries.forEach { source ->
                    ChoiceChip(stringResource(source.label), draft.incomeSource == source,
                        { onChange { it.copy(incomeSource = source) } }, enabled = enabled)
                } else choices.forEach { category ->
                    ChoiceChip(categoryLabel(category.id, choices), draft.categoryId == category.id,
                        { onChange { it.copy(categoryId = category.id) } }, enabled = enabled)
                }
            }
        }

        TransactionDate(draft.date, content.day, enabled) { day -> onChange { it.copy(date = day) } }
        OutlinedTextField(
            draft.note, { note -> if (note.length <= 500) onChange { it.copy(note = note) } },
            Modifier.fillMaxWidth().heightIn(min = 76.dp),
            enabled = enabled, minLines = 1, maxLines = 4,
            label = { Text(stringResource(if (receipt) R.string.receipt_merchant_note else R.string.note_optional)) },
            shape = RoundedCornerShape(20.dp),
            colors = ledgerFieldColors()
        )
        if (review && inferred && suggested == null && draft.categoryId == null) {
            Text(stringResource(R.string.expense_text_choose_category), style = MaterialTheme.typography.bodyMedium)
        }
        if (suggested != null && suggested != draft.categoryId) {
            Surface(
                { onChange { it.copy(categoryId = suggested) } },
                Modifier.fillMaxWidth(), enabled = enabled,
                shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                val label = if (learned[categoryDescriptionKey(draft.note)] == suggested)
                    R.string.expense_use_remembered else R.string.use_suggested_category
                Text(stringResource(label, categoryLabel(suggested, choices)),
                    Modifier.padding(14.dp))
            }
        }
        if (review || income) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.payment_optional), style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentMethod.entries.forEach { payment ->
                        ChoiceChip(stringResource(payment.label), draft.payment == payment, {
                            onChange { it.copy(payment = payment.takeUnless { it == draft.payment }) }
                        }, multiple = true, enabled = enabled)
                    }
                }
            }
        }
        if (income && !editing) Text(stringResource(R.string.income_explanation), style = MaterialTheme.typography.bodySmall)
        if (keypad) TransactionKeypad(
            enabled,
            { key -> onChange { it.copy(amount = appendAmountKey(it.amount, key)) } }
        ) { onChange { it.copy(amount = it.amount.dropLast(1)) } }
        if (review) SpendlyCard {
            LedgerValueRow(stringResource(R.string.input_source), stringResource(draft.source.label))
            LedgerValueRow(stringResource(R.string.storage_label), stringResource(R.string.stored_on_device))
            if (learningEnabled && !income && enabled && draft.categoryId != null && draft.note.isNotBlank()) {
                PreferenceSwitch(stringResource(R.string.expense_remember_this), rememberCategory, onRememberCategory)
            }
        }
        SpendlyPrimaryButton(
            stringResource(when {
                operation.busy -> R.string.saving_transaction
                editing && (review || income) -> R.string.save_transaction_changes
                review -> R.string.save_expense
                income -> R.string.save_income
                else -> R.string.continue_entry
            }),
            onContinue, Modifier.fillMaxWidth(), enabled = enabled, minHeight = 52.dp
        )
        if (review && enabled) TextButton(onClick = onDiscard, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.cancel_discard), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
internal fun ledgerFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant, focusedBorderColor = MaterialTheme.colorScheme.onSurface
)

internal fun appendAmountKey(current: String, key: String): String = when {
    key == "." && '.' in current -> current
    key == "." && current.isEmpty() -> "0."
    current.length >= 21 -> current
    '.' in current && current.substringAfter('.').length >= 2 -> current
    current == "0" && key != "." -> key
    else -> current + key
}

@Composable
internal fun TransactionKeypad(
    enabled: Boolean,
    onKey: (String) -> Unit,
    keyHeight: Dp = 62.dp,
    onDelete: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..9).chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { number ->
                    KeySurface({ onKey(number.toString()) }, enabled, Modifier.weight(1f), keyHeight) {
                        Text(number.toString(), style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val decimal = stringResource(R.string.decimal_point)
            KeySurface({ onKey(".") }, enabled, Modifier.weight(1f).semantics { contentDescription = decimal }, keyHeight) {
                Text(".", style = MaterialTheme.typography.headlineSmall)
            }
            KeySurface({ onKey("0") }, enabled, Modifier.weight(1f), keyHeight) {
                Text("0", style = MaterialTheme.typography.headlineSmall)
            }
            KeySurface(onDelete, enabled, Modifier.weight(1f), keyHeight) {
                Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete_digit))
            }
        }
    }
}

@Composable
private fun KeySurface(onClick: () -> Unit, enabled: Boolean, modifier: Modifier, height: Dp, content: @Composable () -> Unit) {
    Surface(onClick, modifier.heightIn(min = height), enabled = enabled,
        shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun TransactionDate(value: Long, today: LocalDate, enabled: Boolean, onDate: (Long) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Surface({ open = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled,
        shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
        Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
            Text(if (value == UNKNOWN_RECEIPT_DATE) stringResource(R.string.receipt_choose_date) else dateLabel(value, today),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
        }
    }
    if (open) LedgerDatePicker(if (value == UNKNOWN_RECEIPT_DATE) today.toEpochDay() else value, today, { open = false }, onDate)
}
