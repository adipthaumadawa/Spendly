package com.spendly.app.ui.screens.ledger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.domain.ledger.*
import com.spendly.app.ui.components.EmptyState
import com.spendly.app.ui.components.SectionHeading
import com.spendly.app.ui.components.SpendlyLoading
import com.spendly.app.ui.screens.onboarding.ChoiceChip
import com.spendly.app.ui.theme.ActivityHeading
import java.time.LocalDate

@Composable
internal fun ActivityScreen(
    content: LedgerContent,
    query: String,
    filters: ActivityFilters,
    onSearch: (String) -> Unit,
    onFilters: (ActivityFilters) -> Unit,
    onReports: () -> Unit,
    onDetail: (LedgerRecord) -> Unit
) {
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val names = content.categories.associate { it.id to categoryLabel(it.id, content.categories) }
    val incomeNames = IncomeSource.entries.associateWith { stringResource(it.label) }
    val kindNames = mapOf(TransactionKind.Income to stringResource(R.string.income_kind),
        TransactionKind.Expense to stringResource(R.string.expense_kind))
    val filtered = remember(content.records, content.day, query, filters, names, incomeNames, kindNames) {
        val term = query.trim()
        content.records.filter { record ->
            val category = if (record.kind == TransactionKind.Income) incomeNames[record.incomeSource]
            else names[reportCategoryId(record)]
            filters.matches(record, content.day) && (term.isEmpty() ||
                listOf(record.note, category.orEmpty(), kindNames.getValue(record.kind)).any {
                    it.contains(term, ignoreCase = true)
                })
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().imePadding().testTag("activity_history"),
        contentPadding = PaddingValues(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.activity), Modifier.weight(1f).semantics { heading() },
                        style = if (LocalConfiguration.current.locales[0].language == "en") ActivityHeading
                        else MaterialTheme.typography.headlineSmall)
                    Surface({ focus.clearFocus(); onReports() }, shape = RoundedCornerShape(100), color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(R.drawable.ic_report_folder), null, Modifier.size(20.dp))
                            Text(stringResource(R.string.reports), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                OutlinedTextField(
                    query, { onSearch(it.take(120)) }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.search_activity)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_activity_search), null, Modifier.size(20.dp)) },
                    trailingIcon = if (query.isNotEmpty()) ({
                        TextButton(onClick = { onSearch("") }) {
                            Text(stringResource(R.string.clear_amount), color = MaterialTheme.colorScheme.onSurface)
                        }
                    }) else null,
                    singleLine = true, shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.onSurface,
                        focusedLabelColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                LazyRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { ChoiceChip(stringResource(R.string.all_transactions), filters.category == null,
                        { onFilters(filters.copy(category = null)) }) }
                    val active = content.records.mapNotNull { it.categoryId }.toSet()
                    items((content.choices + content.categories.filter { it.id in active })
                        .distinctBy { it.id }, key = { it.id }) { category ->
                        ChoiceChip(categoryLabel(category.id, content.categories), filters.category == category.id,
                            { onFilters(filters.copy(category = category.id)) })
                    }
                }
                val limited = filters.kind != null || filters.dates != ActivityDates.All
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { focus.clearFocus(); showFilters = true }) {
                        Text(stringResource(if (limited) R.string.activity_filters_active else R.string.activity_filters),
                            color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (limited || filters.category != null || query.isNotBlank()) TextButton(onClick = {
                        onSearch("")
                        onFilters(ActivityFilters())
                    }) { Text(stringResource(R.string.clear_filters), color = MaterialTheme.colorScheme.onSurface) }
                }
            }
        }
        if (content.readError || !content.loaded || filtered.isEmpty()) item {
            Box(Modifier.padding(top = 16.dp)) {
                when {
                    content.readError -> EmptyState(stringResource(R.string.ledger_read_error))
                    !content.loaded -> SpendlyLoading()
                    else -> EmptyState(stringResource(if (content.records.isEmpty()) R.string.recent_empty else R.string.no_activity_matches))
                }
            }
        }
        groupedLedgerRows(filtered, content, onDetail)
    }
    if (showFilters) ActivityFilterSheet(filters, content.day, { showFilters = false }) {
        onFilters(it)
        showFilters = false
    }
}

internal fun LazyListScope.groupedLedgerRows(
    records: List<LedgerRecord>,
    content: LedgerContent,
    onDetail: (LedgerRecord) -> Unit
) {
    records.groupBy { it.date }.forEach { (date, dayRecords) ->
        item(key = "date:$date") {
            Box(Modifier.padding(top = 16.dp, bottom = 12.dp)) { SectionHeading(dateLabel(date, content.day)) }
        }
        itemsIndexed(dayRecords, key = { _, record -> record.id }) { index, record ->
            val top = if (index == 0) 20.dp else 0.dp
            val bottom = if (index == dayRecords.lastIndex) 20.dp else 0.dp
            TransactionRow(record, content.categories, { onDetail(record) },
                shape = RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom),
                showKind = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ActivityFilterSheet(
    current: ActivityFilters,
    today: LocalDate,
    onDismiss: () -> Unit,
    onApply: (ActivityFilters) -> Unit
) {
    var pending by rememberSaveable { mutableStateOf(current) }
    var editingFrom by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val now = today.toEpochDay()
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeading(stringResource(R.string.activity_filters))
            Text(stringResource(R.string.transaction_type), style = MaterialTheme.typography.labelMedium)
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip(stringResource(R.string.all_types), pending.kind == null, { pending = pending.copy(kind = null) })
                ChoiceChip(stringResource(R.string.income_kind), pending.kind == TransactionKind.Income,
                    { pending = pending.copy(kind = TransactionKind.Income) })
                ChoiceChip(stringResource(R.string.expense_kind), pending.kind == TransactionKind.Expense,
                    { pending = pending.copy(kind = TransactionKind.Expense) })
            }
            Text(stringResource(R.string.transaction_date), style = MaterialTheme.typography.labelMedium)
            FlowRow(Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ActivityDates.entries.forEach { dates ->
                    ChoiceChip(stringResource(dates.label), dates == pending.dates, {
                        pending = pending.copy(dates = dates, from = pending.from ?: now, through = pending.through ?: now)
                    })
                }
            }
            if (pending.dates == ActivityDates.Range) {
                TextButton(onClick = { editingFrom = true }) {
                    Text(stringResource(R.string.filter_from, dateLabel(pending.from ?: now, today)),
                        color = MaterialTheme.colorScheme.onSurface)
                }
                TextButton(onClick = { editingFrom = false }) {
                    Text(stringResource(R.string.filter_through, dateLabel(pending.through ?: now, today)),
                        color = MaterialTheme.colorScheme.onSurface)
                }
            }
            com.spendly.app.ui.components.SpendlyPrimaryButton(stringResource(R.string.apply_filters),
                { onApply(pending) }, Modifier.fillMaxWidth(), minHeight = 52.dp)
        }
    }
    editingFrom?.let { isFrom ->
        LedgerDatePicker(
            initial = (if (isFrom) pending.from else pending.through) ?: now,
            latest = if (isFrom) LocalDate.ofEpochDay(pending.through ?: now) else today,
            onDismiss = { editingFrom = null },
            onSelect = { value -> pending = if (isFrom) pending.copy(from = value) else pending.copy(through = value) },
            earliest = if (isFrom) LocalDate.of(1900, 1, 1) else LocalDate.ofEpochDay(pending.from ?: now)
        )
    }
}

private val ActivityDates.label: Int
    get() = when (this) {
        ActivityDates.All -> R.string.all_dates
        ActivityDates.Today -> R.string.today
        ActivityDates.ThisWeek -> R.string.this_week
        ActivityDates.ThisMonth -> R.string.this_month
        ActivityDates.Range -> R.string.custom_date_range
    }
