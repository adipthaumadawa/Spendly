package com.spendly.app.ui.screens.reports

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.domain.ledger.*
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.entry.EntryHeading
import com.spendly.app.ui.screens.ledger.*
import java.time.LocalDate

internal enum class ReportFolder(
    @param:StringRes val label: Int, val period: ReportPeriod?, val front: Long, val back: Long
) {
    Daily(R.string.report_daily, ReportPeriod.Daily, 0xFFC6EAF8, 0xFF9FCDDF),
    Weekly(R.string.report_weekly, ReportPeriod.Weekly, 0xFF75E1E7, 0xFF37C4CE),
    Monthly(R.string.report_monthly, ReportPeriod.Monthly, 0xFFFFD52F, 0xFFE9B500),
    Yearly(R.string.report_yearly, ReportPeriod.Yearly, 0xFFFFBA36, 0xFFE79B16),
    Category(R.string.transaction_category, null, 0xFFC6EAF8, 0xFF9FCDDF),
    Budget(R.string.report_budget, null, 0xFF75E1E7, 0xFF37C4CE),
    Savings(R.string.report_savings, null, 0xFFFFD52F, 0xFFE9B500)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReportFoldersScreen(
    content: LedgerContent,
    plans: PlanningContent,
    list: Boolean,
    onListChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onPeriod: (ReportPeriod, LocalDate) -> Unit,
    onFolder: (ReportFolder) -> Unit
) {
    var open by rememberSaveable { mutableStateOf<ReportPeriod?>(null) }
    val history = remember(content.records, content.day) {
        val dated = content.records.filter { it.date <= content.day.toEpochDay() }
        ReportPeriod.entries.associateWith { period ->
            dated.map { period.start(LocalDate.ofEpochDay(it.date)) }.distinct().sortedDescending()
        }
    }
    val categoryCount = remember(content.records) {
        content.records.asSequence().filter { it.kind == TransactionKind.Expense }.map(::reportCategoryId).distinct().count()
    }
    SpendlyScreen(horizontalPadding = 20.dp) {
        EntryHeading(stringResource(R.string.report_folders), onBack, serif = true)
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Row(Modifier.heightIn(min = 52.dp).padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.report_list_view), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                Switch(list, onListChange, colors = SwitchDefaults.colors(
                    checkedTrackColor = Color(0xFF5DE0E6),
                    checkedThumbColor = MaterialTheme.colorScheme.surface,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedThumbColor = MaterialTheme.colorScheme.surface,
                    uncheckedBorderColor = Color.Transparent
                ))
            }
        }
        Text(stringResource(R.string.report_folder_help), style = MaterialTheme.typography.bodyMedium)
        if (content.readError) EmptyState(stringResource(R.string.ledger_read_error))
        else if (!content.loaded) SpendlyLoading()
        val enlarged = LocalDensity.current.fontScale > 1.4f
        BoxWithConstraints {
            val showList = list || maxWidth < 280.dp || enlarged
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReportFolder.entries.chunked(if (showList) 1 else 2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        row.forEach { folder ->
                            val count = folder.period?.let { history[it]?.size }
                                ?: when (folder) {
                                    ReportFolder.Category -> categoryCount
                                    ReportFolder.Budget -> plans.budgets.size
                                    ReportFolder.Savings -> plans.goals.size
                                    else -> null
                                }
                            val subtitle = when {
                                count == null -> stringResource(R.string.report_not_available)
                                !content.loaded || ((folder == ReportFolder.Budget || folder == ReportFolder.Savings) && !plans.loaded) ->
                                    stringResource(R.string.report_loading)
                                count == 0 -> stringResource(R.string.report_no_data)
                                else -> stringResource(R.string.report_count, count)
                            }
                            val action = { if (folder.period == null) onFolder(folder) else open = folder.period }
                            if (showList) ReportFolderRow(folder, subtitle, action)
                            else ReportFolderTile(folder, subtitle, count != null && count > 0, action, Modifier.weight(1f))
                        }
                        if (!showList && row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
    open?.let { period ->
        val current = period.start(content.day)
        val choices = (listOf(current) + history[period].orEmpty()).distinct()
        ModalBottomSheet(onDismissRequest = { open = null }, containerColor = MaterialTheme.colorScheme.surface) {
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 460.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { SectionHeading(stringResource(period.title)) }
                items(choices, key = { it.toEpochDay() }) { date ->
                    val text = periodLabel(period, ReportWindow(date, period.shifted(date, 1)))
                    ReportLink(text, { open = null; onPeriod(period, date) },
                        if (date == current) stringResource(R.string.current_period) else null)
                }
            }
        }
    }
}

@Composable
private fun ReportFolderTile(
    folder: ReportFolder, subtitle: String, hasData: Boolean, onClick: () -> Unit, modifier: Modifier
) {
    Surface(onClick, modifier, color = Color.Transparent, shape = RoundedCornerShape(6.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_report_folder), null, Modifier.size(16.dp))
                Text(stringResource(folder.label), style = MaterialTheme.typography.labelLarge)
            }
            Box(Modifier.fillMaxWidth().aspectRatio(168f / 96f).shadow(3.dp, RoundedCornerShape(6.dp))) {
                Image(painterResource(R.drawable.report_folder_back), null, Modifier.fillMaxSize(),
                    colorFilter = ColorFilter.tint(Color(folder.back)), contentScale = ContentScale.FillBounds)
                if (hasData) Image(painterResource(R.drawable.report_folder_papers), null, Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds)
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(68f / 96f)
                    .background(Color(folder.front), RoundedCornerShape(7.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp), contentAlignment = Alignment.CenterStart) {
                    Text(subtitle, color = com.spendly.app.ui.theme.SpendlyColors.onSurface, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun ReportFolderRow(folder: ReportFolder, subtitle: String, onClick: () -> Unit) {
    ReportLink(stringResource(folder.label), onClick, subtitle, Color(folder.front))
}

@Composable
internal fun ReportLink(title: String, onClick: () -> Unit, subtitle: String? = null, swatch: Color? = null) {
    Surface(onClick, Modifier.fillMaxWidth().heightIn(min = 68.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (swatch != null) {
                Box(Modifier.size(44.dp).background(swatch, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_report_folder), null, Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.labelMedium)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun CategoryReportsScreen(content: LedgerContent, onBack: () -> Unit, onCategory: (String) -> Unit) {
    val known = (content.choices + content.categories.filter { category -> content.records.any { it.categoryId == category.id } })
        .distinctBy { it.id }
    SpendlyScreen(horizontalPadding = 20.dp) {
        EntryHeading(stringResource(R.string.category_reports), onBack, serif = true)
        if (content.readError) EmptyState(stringResource(R.string.ledger_read_error))
        else if (!content.loaded) SpendlyLoading()
        known.forEach { category ->
            ReportLink(categoryLabel(category.id, content.categories), { onCategory(category.id) })
        }
    }
}
