package com.spendly.app.ui.screens.ledger

import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.spendly.app.R
import com.spendly.app.data.preferences.Category
import com.spendly.app.domain.ledger.*
import com.spendly.app.ui.components.*
import com.spendly.app.ui.theme.LocalReduceMotion
import com.spendly.app.ui.screens.entry.EntryHeading
import kotlinx.coroutines.delay

@Composable
internal fun QuickAddCards(
    records: List<LedgerRecord>,
    categories: List<LedgerCategory>,
    onSelect: (LedgerRecord) -> Unit,
    pill: Boolean = true
) {
    if (records.isEmpty()) {
        EmptyState(stringResource(R.string.quick_add_empty))
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            records.forEach { record ->
                Surface(
                    { onSelect(record) }, Modifier.fillMaxWidth().heightIn(min = if (pill) 50.dp else 52.dp),
                    shape = RoundedCornerShape(if (pill) 30.dp else 16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.quick_add_item, record.note.ifBlank { recordCategory(record, categories) },
                            money(record.amountMinor)), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
internal fun TransactionRow(
    record: LedgerRecord,
    categories: List<LedgerCategory>,
    onDetail: () -> Unit,
    date: String? = null,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    showKind: Boolean = false
) {
    val category = recordCategory(record, categories)
    Surface(onDetail, Modifier.fillMaxWidth().heightIn(min = 68.dp),
        shape = shape, color = MaterialTheme.colorScheme.surface) {
        val amount = signedAmount(record)
        val amountStyle = MaterialTheme.typography.labelMedium
        BoxWithConstraints(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            val inline = textFitsWidth(amount, amountStyle, (maxWidth - 44.dp) * (0.65f / 1.65f))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(transactionIcon(record)), null, Modifier.size(24.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(record.note.ifBlank { category }, style = MaterialTheme.typography.labelMedium)
                        Text(if (date == null) category else stringResource(R.string.transaction_subtitle, date, category),
                            style = MaterialTheme.typography.bodySmall)
                        if (showKind) Text(
                            stringResource(if (record.kind == TransactionKind.Income) R.string.income_kind else R.string.expense_kind),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (inline) Text(amount, Modifier.weight(0.65f, fill = false), style = amountStyle)
                }
                if (!inline) GroupedAmountText(amount, amountStyle, Modifier.fillMaxWidth(), TextAlign.End)
            }
        }
    }
}

private fun transactionIcon(record: LedgerRecord): Int = when {
    record.kind == TransactionKind.Income -> R.drawable.ic_ledger_coin
    record.categoryId == Category.Food.ledgerId() -> R.drawable.ic_ledger_food
    record.categoryId == Category.Transport.ledgerId() -> R.drawable.ic_ledger_transport
    else -> R.drawable.ic_activity
}

@Composable
internal fun DetailScreen(
    record: LedgerRecord?,
    content: LedgerContent,
    operation: LedgerOperation,
    onBack: () -> Unit,
    onEdit: (LedgerRecord) -> Unit,
    onDelete: (LedgerRecord) -> Unit
) {
    var confirmDelete by rememberSaveable(record?.id) { mutableStateOf(false) }
    val enabled = !operation.busy && operation.result == null
    val income = record?.kind == TransactionKind.Income
    SpendlyScreen(horizontalPadding = 20.dp) {
        EntryHeading(
            stringResource(if (income) R.string.income_details else R.string.expense_details),
            { if (enabled) onBack() }, serif = true
        )
        if (record == null) {
            if (!content.loaded && !content.readError) SpendlyLoading()
            else EmptyState(stringResource(if (content.readError) R.string.ledger_read_error else R.string.transaction_missing))
        } else {
            SpendlyCard {
                Icon(painterResource(transactionIcon(record)), null, Modifier.size(32.dp))
                Text(signedAmount(record), style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp))
                Text(stringResource(if (income) R.string.income_kind else R.string.expense_kind),
                    style = MaterialTheme.typography.bodySmall)
            }
            SpendlyCard {
                LedgerValueRow(stringResource(R.string.transaction_date), dateLabel(record.date, content.day))
                LedgerValueRow(stringResource(if (income) R.string.income_source else R.string.transaction_category),
                    recordCategory(record, content.categories))
                LedgerValueRow(stringResource(R.string.transaction_note), record.note.ifBlank { stringResource(R.string.entry_amount_empty) })
                LedgerValueRow(stringResource(R.string.payment_method),
                    record.payment?.let { stringResource(it.label) } ?: stringResource(R.string.entry_amount_empty))
                LedgerValueRow(stringResource(R.string.input_source), stringResource(record.source.label))
                LedgerValueRow(stringResource(R.string.storage_label), stringResource(R.string.stored_on_device))
            }
            if (operation.error != null) Text(stringResource(operation.error.label), color = MaterialTheme.colorScheme.error)
            SpendlyPrimaryButton(stringResource(R.string.edit_transaction), { onEdit(record) },
                Modifier.fillMaxWidth(), enabled = enabled, minHeight = 52.dp)
            Surface({ confirmDelete = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp),
                enabled = enabled, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(20.dp))
                    Text(stringResource(R.string.delete_amount), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }

    if (confirmDelete && record != null) Dialog(onDismissRequest = { confirmDelete = false }) {
        val title = stringResource(R.string.delete_transaction)
        SpendlyCard(Modifier.semantics { paneTitle = title }.verticalScroll(rememberScrollState())) {
            SectionHeading(title)
            Text(stringResource(R.string.delete_transaction_hint))
            Surface({ confirmDelete = false }, Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Box(contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.cancel_setup), style = MaterialTheme.typography.labelMedium)
                }
            }
            SpendlyPrimaryButton(stringResource(R.string.delete_amount), {
                confirmDelete = false
                onDelete(record)
            }, Modifier.fillMaxWidth(), minHeight = 52.dp)
        }
    }
}

@Composable
internal fun LedgerValueRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
        Text(value, Modifier.weight(1.1f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun LedgerConfirmation(result: LedgerResult, onDone: () -> Unit) {
    val message = stringResource(when (result) {
        LedgerResult.ExpenseSaved -> R.string.expense_saved
        LedgerResult.IncomeSaved -> R.string.income_saved
        LedgerResult.Updated -> R.string.transaction_updated
        LedgerResult.Deleted -> R.string.transaction_deleted
    })
    if (LocalReduceMotion.current) {
        AlertDialog(onDismissRequest = onDone, title = { Text(message) },
            confirmButton = {
                TextButton(onDone) { Text(stringResource(R.string.confirm_action), color = MaterialTheme.colorScheme.onSurface) }
            })
        return
    }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(result) {
        delay(1600)
        done()
    }
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(onClick = onDone, modifier = Modifier.fillMaxSize(), color = Color(0xFF18353D).copy(alpha = 0.88f)) {
            Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Image(painterResource(R.drawable.ic_ledger_success), null, Modifier.size(104.dp))
                    Text(
                        message,
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = Color.White, style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
