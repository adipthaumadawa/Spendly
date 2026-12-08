package com.spendly.app.ui.screens.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.domain.ledger.*
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.entry.EntryHeading
import com.spendly.app.ui.screens.ledger.*
import com.spendly.app.ui.screens.onboarding.ChoiceChip
import java.math.BigInteger
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal val ReportPeriod.title: Int
    get() = when (this) {
        ReportPeriod.Daily -> R.string.daily_report
        ReportPeriod.Weekly -> R.string.weekly_report
        ReportPeriod.Monthly -> R.string.monthly_report
        ReportPeriod.Yearly -> R.string.yearly_report
    }

private val ReportPeriod.shortTitle: Int
    get() = when (this) {
        ReportPeriod.Daily -> R.string.report_daily
        ReportPeriod.Weekly -> R.string.report_weekly
        ReportPeriod.Monthly -> R.string.report_monthly
        ReportPeriod.Yearly -> R.string.report_yearly
    }

private val ReportMetric.title: Int
    get() = when (this) {
        ReportMetric.Expenses -> R.string.total_spent
        ReportMetric.Income -> R.string.total_income
        ReportMetric.Net -> R.string.report_net
    }

private val reportColors = listOf(
    Color(0xFF18353D), Color(0xFFFFC700), Color(0xFF5DE0E6), Color(0xFF2A91A3),
    Color(0xFFBFE7F6), Color(0xFF80959B), Color(0xFFB6C7CD)
)
private val basisScale = BigInteger.valueOf(10_000)

@Composable
internal fun periodLabel(period: ReportPeriod, window: ReportWindow): String {
    val locale = LocalConfiguration.current.locales[0]
    return when (period) {
        ReportPeriod.Daily -> window.start.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
        ReportPeriod.Weekly -> dateRangeLabel(window)
        ReportPeriod.Monthly -> window.start.format(DateTimeFormatter.ofPattern("LLLL uuuu", locale))
        ReportPeriod.Yearly -> window.start.format(DateTimeFormatter.ofPattern("uuuu", locale))
    }
}

@Composable
private fun dateRangeLabel(window: ReportWindow): String {
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(LocalConfiguration.current.locales[0])
    val last = window.endExclusive.minusDays(1)
    return if (last == window.start) window.start.format(formatter)
    else stringResource(R.string.report_date_range, window.start.format(formatter), last.format(formatter))
}

@Composable
private fun shareText(basis: BigInteger): String =
    stringResource(R.string.report_percent, formatMinor(basis, LocalConfiguration.current.locales[0]))

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FinancialReportScreen(
    content: LedgerContent,
    report: FinancialReport?,
    table: Boolean,
    onTable: (Boolean) -> Unit,
    onBack: () -> Unit,
    onShift: (Long) -> Unit,
    onChooseDay: (LocalDate) -> Unit,
    onCadence: (ReportPeriod) -> Unit,
    onCategory: (String) -> Unit,
    onTransactions: (ReportMetric) -> Unit,
    onExport: () -> Unit
) {
    var chooseDate by rememberSaveable { mutableStateOf(false) }
    SpendlyScreen(horizontalPadding = 20.dp) {
        val title = if (report == null) stringResource(R.string.reports)
        else if (report.selection.categoryId != null) stringResource(R.string.category_report_title,
            categoryLabel(report.selection.categoryId, content.categories))
        else stringResource(report.selection.period.title)
        EntryHeading(title, onBack, serif = true)
        if (content.readError) {
            EmptyState(stringResource(R.string.ledger_read_error))
            return@SpendlyScreen
        }
        if (report == null) {
            SpendlyLoading()
            return@SpendlyScreen
        }
        val period = report.selection.period
        if (report.selection.categoryId != null) {
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReportPeriod.entries.forEach {
                    ChoiceChip(stringResource(it.shortTitle), it == period, { onCadence(it) })
                }
            }
        }
        val canGoBack = period.shifted(report.window.start, -1) >= period.start(LocalDate.of(1900, 1, 1))
        val canGoForward = period.shifted(report.window.start, 1) <= content.day
        ReportPeriodControls(
            periodLabel(period, report.window), canGoBack, canGoForward,
            { onShift(-1) }, { chooseDate = true }, { onShift(1) }, onExport
        )

        ReportSummary(report, onTransactions)
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Row(Modifier.selectableGroup().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ChoiceChip(stringResource(R.string.report_chart), !table, { onTable(false) }, Modifier.weight(1f))
                ChoiceChip(stringResource(R.string.report_table), table, { onTable(true) }, Modifier.weight(1f))
            }
        }
        if (report.categories.isEmpty()) EmptyState(stringResource(R.string.no_report_spending))
        else BreakdownCard(report, content.categories, table, onCategory, onTransactions)

        SpendingTrend(report, table)
    }
    if (chooseDate && report != null) LedgerDatePicker(
        report.selection.day, content.day, { chooseDate = false }, { onChooseDay(LocalDate.ofEpochDay(it)) }
    )
}

@Composable
private fun ReportPeriodControls(
    date: String, canGoBack: Boolean, canGoForward: Boolean,
    previous: () -> Unit, chooseDate: () -> Unit, next: () -> Unit, export: () -> Unit
) {
    val exportLabel = stringResource(R.string.export_action)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = LocalDensity.current.fontScale >= 1.25f ||
            measuredTextWidth(date, MaterialTheme.typography.labelMedium) +
            measuredTextWidth(exportLabel, MaterialTheme.typography.labelLarge) + 184.dp > maxWidth
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReportPeriodPicker(date, canGoBack, canGoForward, previous, chooseDate, next,
                    Modifier.fillMaxWidth())
                OutlinedButton(export, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(exportLabel, color = MaterialTheme.colorScheme.onSurface) }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                ReportPeriodPicker(date, canGoBack, canGoForward, previous, chooseDate, next, Modifier.weight(1f))
                OutlinedButton(export, Modifier.heightIn(min = 48.dp)) { Text(exportLabel, color = MaterialTheme.colorScheme.onSurface) }
            }
        }
    }
}

@Composable
private fun ReportPeriodPicker(
    date: String, canGoBack: Boolean, canGoForward: Boolean,
    previous: () -> Unit, chooseDate: () -> Unit, next: () -> Unit, modifier: Modifier
) {
    val chooseDateLabel = stringResource(R.string.plan_choose_date)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        PeriodArrow(false, canGoBack, previous)
        Surface(chooseDate, Modifier.weight(1f).testTag("report_period_date").semantics {
            role = Role.Button
            onClick(label = chooseDateLabel, action = null)
        }, shape = RoundedCornerShape(100), color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center) {
                Text(date, Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium)
            }
        }
        PeriodArrow(true, canGoForward, next)
    }
}

@Composable
private fun PeriodArrow(forward: Boolean, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick, enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Icon(painterResource(R.drawable.ic_back),
            stringResource(if (forward) R.string.next_report_period else R.string.previous_report_period),
            Modifier.graphicsLayer { if (forward) scaleX = -1f })
    }
}

@Composable
private fun ReportSummary(report: FinancialReport, onTransactions: (ReportMetric) -> Unit) {
    SpendlyCard {
        Surface({ onTransactions(ReportMetric.Expenses) }, Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(8.dp)) {
            Column {
                Text(stringResource(R.string.total_spent), style = MaterialTheme.typography.labelMedium)
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val amount = money(report.expenses)
                    val typography = MaterialTheme.typography
                    GroupedAmountText(amount, if (textFitsWidth(amount, typography.headlineMedium, maxWidth))
                        typography.headlineMedium else typography.titleMedium, Modifier.fillMaxWidth())
                }
            }
        }
        if (report.transactions.isEmpty()) Text(stringResource(R.string.no_report_transactions), style = MaterialTheme.typography.bodySmall)
        val difference = report.spendingChange
        if (difference == null) {
            Text(stringResource(R.string.no_previous_report), style = MaterialTheme.typography.bodySmall)
        } else {
            val headline = when {
                difference.signum() == 0 -> stringResource(R.string.report_spending_unchanged)
                difference.signum() > 0 -> stringResource(R.string.report_spending_more, money(difference))
                else -> stringResource(R.string.report_spending_less, money(difference.abs()))
            }
            val percentage = report.changeBasisPoints?.let { shareText(it) }
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                Text(
                    if (percentage == null || difference.signum() == 0) headline
                    else stringResource(R.string.report_change_with_percent, headline, percentage),
                    Modifier.fillMaxWidth().padding(10.dp), style = MaterialTheme.typography.bodySmall
                )
            }
            Text(stringResource(R.string.report_previous_summary,
                money(checkNotNull(report.previousSpending)), dateRangeLabel(report.previousWindow)),
                style = MaterialTheme.typography.bodySmall)
        }
        if (report.selection.categoryId == null) {
            SummaryLink(stringResource(R.string.total_income), money(report.income)) { onTransactions(ReportMetric.Income) }
            SummaryLink(stringResource(R.string.report_net), money(report.net)) { onTransactions(ReportMetric.Net) }
        }
        AverageSpendingRow(stringResource(R.string.average_daily_spending), money(report.averageDailySpending))
    }
}

@Composable
private fun AverageSpendingRow(label: String, amount: String) {
    val typography = MaterialTheme.typography
    val gap = 12.dp
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("report_average_spending")) {
        val inline = measuredTextWidth(label, typography.labelMedium) +
            measuredTextWidth(amount, typography.bodyMedium) + gap <= maxWidth
        if (inline) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = typography.labelMedium)
                Text(amount, style = typography.bodyMedium, textAlign = TextAlign.End)
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, style = typography.labelMedium)
                GroupedAmountText(amount, typography.bodyMedium, Modifier.fillMaxWidth(), TextAlign.End)
            }
        }
    }
}

@Composable
private fun SummaryLink(label: String, value: String, onClick: () -> Unit) {
    Surface(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp),
        color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(8.dp)) {
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium)
                GroupedAmountText(value, MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth())
            }
            Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(20.dp))
        }
    }
}

@Composable
private fun BreakdownCard(
    report: FinancialReport, categories: List<LedgerCategory>, table: Boolean,
    onCategory: (String) -> Unit, onTransactions: (ReportMetric) -> Unit
) {
    SpendlyCard {
        if (table) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.transaction_category), Modifier.weight(1.25f), style = MaterialTheme.typography.labelMedium)
                Text(stringResource(R.string.report_amount), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End)
                Text(stringResource(R.string.report_share), Modifier.weight(0.7f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End)
            }
            HorizontalDivider()
        } else Donut(report)
        report.categories.forEachIndexed { i, category ->
            Surface(
                { if (report.selection.categoryId == null) onCategory(category.id) else onTransactions(ReportMetric.Expenses) },
                Modifier.fillMaxWidth().heightIn(min = 48.dp), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(6.dp)
            ) {
                Row(Modifier.padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1.25f), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        if (!table) Box(Modifier.size(14.dp)
                            .background(reportColors[i % reportColors.size], RoundedCornerShape(4.dp)))
                        Text(categoryLabel(category.id, categories), Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(money(category.minor), Modifier.weight(1f), textAlign = TextAlign.End,
                        style = MaterialTheme.typography.labelMedium)
                    Text(shareText(BigInteger.valueOf(category.shareBasisPoints.toLong())),
                        Modifier.weight(0.7f), textAlign = TextAlign.End, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun Donut(report: FinancialReport) {
    val description = stringResource(R.string.notice_chart_summary, money(report.expenses))
    Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(180.dp).semantics { contentDescription = description }) {
            val stroke = size.minDimension * 0.23f
            val inset = stroke / 2f
            val extent = size.minDimension - stroke
            var total = BigInteger.ZERO
            var start = 0f
            report.categories.forEachIndexed { index, category ->
                total += category.minor
                val end = if (index == report.categories.lastIndex) 360f
                else visualRatio(total, report.expenses) * 360f
                drawArc(
                    color = reportColors[index % reportColors.size],
                    startAngle = start, sweepAngle = end - start, useCenter = false,
                    topLeft = Offset(inset, inset), size = Size(extent, extent), style = Stroke(stroke)
                )
                start = end
            }
        }
    }
}

@Composable
private fun SpendingTrend(report: FinancialReport, table: Boolean) {
    val peak = report.trend.maxOfOrNull { it.minor } ?: BigInteger.ZERO
    SpendlyCard {
        SectionHeading(stringResource(R.string.spending_trend))
        Text(stringResource(when (report.selection.period) {
            ReportPeriod.Daily -> R.string.trend_seven_days
            ReportPeriod.Weekly -> R.string.trend_by_day
            ReportPeriod.Monthly -> R.string.trend_seven_day_groups
            ReportPeriod.Yearly -> R.string.trend_by_month
        }), style = MaterialTheme.typography.bodySmall)
        if (peak.signum() == 0) Text(stringResource(R.string.no_report_spending), style = MaterialTheme.typography.bodyMedium)
        else report.trend.forEach { point ->
            val label = if (report.selection.period == ReportPeriod.Yearly) periodLabel(ReportPeriod.Monthly, point.window)
            else dateRangeLabel(point.window)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                LedgerValueRow(label, money(point.minor))
                if (!table) {
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(visualRatio(point.minor, peak)).background(Color(0xFF2A91A3)))
                    }
                }
            }
        }
    }
}

// Floating point is used only for pixel geometry after integer normalization.
private fun visualRatio(value: BigInteger, total: BigInteger): Float =
    if (total.signum() <= 0) 0f else (value * basisScale / total).toInt() / 10_000f

@Composable
internal fun ReportTransactionsScreen(
    content: LedgerContent,
    report: FinancialReport?,
    metric: ReportMetric,
    onBack: () -> Unit,
    onDetail: (LedgerRecord) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        item {
            EntryHeading(stringResource(metric.title), onBack, serif = true)
        }
        if (content.readError) item { EmptyState(stringResource(R.string.ledger_read_error)) }
        else if (report == null) item { SpendlyLoading() }
        else {
            item {
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(periodLabel(report.selection.period, report.window))
                    report.selection.categoryId?.let { Text(categoryLabel(it, content.categories)) }
                    val total = when (metric) {
                        ReportMetric.Expenses -> report.expenses
                        ReportMetric.Income -> report.income
                        ReportMetric.Net -> report.net
                    }
                    Text(money(total), style = MaterialTheme.typography.headlineMedium)
                }
            }
            val transactions = report.contributing(metric)
            if (transactions.isEmpty()) item {
                Box(Modifier.padding(top = 16.dp)) { EmptyState(stringResource(R.string.no_report_transactions)) }
            }
            groupedLedgerRows(transactions, content, onDetail)
        }
    }
}
