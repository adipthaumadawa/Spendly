package com.spendly.app.data.export

import android.content.Context
import com.spendly.app.R
import com.spendly.app.domain.export.*
import com.spendly.app.domain.ledger.*
import com.spendly.app.ui.screens.ledger.categoryLabelResource
import com.spendly.app.ui.screens.ledger.formatMinor
import com.spendly.app.ui.screens.ledger.label
import com.spendly.app.ui.screens.reports.title
import java.math.BigInteger
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal fun ExportKind.label(period: ReportPeriod): Int = when (this) {
    ExportKind.Calendar -> period.title
    ExportKind.Category -> R.string.export_category
    ExportKind.Budget -> R.string.report_budget
    ExportKind.Savings -> R.string.report_savings
    ExportKind.Custom -> R.string.export_custom
}

internal class ExportLabels(val context: Context, categories: List<LedgerCategory>) {
    val locale = context.resources.configuration.locales[0]
    private val names = categories.mapNotNull { it.customName?.let { name -> it.id to name } }.toMap()
    private val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    fun text(key: Int) = context.getString(key)
    fun date(day: LocalDate) = dateFormat.format(day)
    fun date(day: Long) = date(LocalDate.ofEpochDay(day))
    fun amount(value: BigInteger) = context.getString(R.string.allowance_value, formatMinor(value, locale))
    fun category(id: String?) = names[id] ?: text(categoryLabelResource(id))
    fun recordCategory(record: LedgerRecord) = if (record.kind == TransactionKind.Expense) category(record.categoryId)
        else text(record.incomeSource?.label ?: R.string.other)
    fun kind(record: LedgerRecord) = text(if (record.kind == TransactionKind.Expense) R.string.export_expense else R.string.export_income)
    fun payment(record: LedgerRecord) = record.payment?.let { text(it.label) }.orEmpty()
    fun reportTitle(report: ExportReport): String =
        if (report.query.kind == ExportKind.Category)
            context.getString(R.string.category_report_title, category(report.query.categoryId))
        else text(report.query.kind.label(report.query.period))
    fun range(report: ExportReport): String {
        val window = report.window ?: return context.getString(R.string.export_as_of, date(report.date))
        val from = date(window.start)
        val last = window.endExclusive.minusDays(1)
        return if (last == window.start) from else context.getString(R.string.report_date_range, from, date(last))
    }
    fun budgetName(row: BudgetProgress) = row.budget.categoryId?.let(::category) ?: text(R.string.plan_overall)
    fun transferType(value: Long) = text(if (value >= 0) R.string.export_contribution else R.string.export_withdrawal)
}

internal data class PdfTable(val title: String, val headings: List<String>, val rows: Sequence<List<String>>)

internal fun reportTables(report: ExportReport, l: ExportLabels, notes: Boolean): List<PdfTable> = buildList {
    val totals = report.totals
    if (totals != null) {
        add(PdfTable(l.text(R.string.export_summary), listOf(l.text(R.string.export_type), l.text(R.string.export_amount)),
            sequenceOf(listOf(l.text(R.string.total_income), l.amount(totals.income)),
                listOf(l.text(R.string.total_spent), l.amount(totals.expenses)),
                listOf(l.text(R.string.report_net), l.amount(totals.net)))))
        if (totals.categories.isNotEmpty()) add(PdfTable(l.text(R.string.export_breakdown),
            listOf(l.text(R.string.export_category_column), l.text(R.string.export_amount)),
            totals.categories.asSequence().map { listOf(l.category(it.id), l.amount(it.minor)) }))
        if (report.query.kind == ExportKind.Budget) add(PdfTable(l.text(R.string.report_budget),
            listOf(R.string.export_category_column, R.string.export_limit, R.string.total_spent, R.string.export_remaining).map(l::text),
            report.budgets.asSequence().map {
                listOf(l.budgetName(it), l.amount(it.budget.limitMinor.minor), l.amount(it.spent), l.amount(it.remaining))
            }))
        val columns = listOf(R.string.export_date, R.string.export_type, R.string.export_amount,
            R.string.export_category_column, R.string.export_payment) + if (notes) listOf(R.string.export_notes_column) else emptyList()
        add(PdfTable(l.text(R.string.export_transactions), columns.map(l::text),
            totals.transactions.asSequence().sortedBy { it.date }.map {
                listOf(l.date(it.date), l.kind(it), l.amount(it.amountMinor.minor),
                    l.recordCategory(it), l.payment(it)) + if (notes) listOf(it.note) else emptyList()
            }))
    } else {
        val saved = report.goals.fold(BigInteger.ZERO) { sum, row -> sum + row.saved }
        add(PdfTable(l.text(R.string.export_summary), listOf(l.text(R.string.export_type), l.text(R.string.export_amount)),
            sequenceOf(listOf(l.text(R.string.export_allocated), l.amount(saved)))))
        add(PdfTable(l.text(R.string.report_savings), listOf(R.string.export_goal, R.string.export_target,
            R.string.export_allocated, R.string.export_deadline).map(l::text), report.goals.asSequence().map {
            listOf(it.goal.name, l.amount(it.goal.targetMinor.minor), l.amount(it.saved),
                it.goal.deadline?.let(l::date).orEmpty())
        }))
        add(PdfTable(l.text(R.string.export_transfers), listOf(R.string.export_date, R.string.export_type,
            R.string.export_goal, R.string.export_amount).map(l::text), report.goals.asSequence().flatMap { goal ->
            goal.history.asSequence().map {
                listOf(l.date(it.date), l.transferType(it.amountMinor), goal.goal.name, l.amount(it.amountMinor.minor))
            }
        }))
    }
}

internal fun exportCsv(report: ExportReport, l: ExportLabels, notes: Boolean, output: java.io.OutputStream, active: () -> Unit) {
    val planning = report.query.kind in setOf(ExportKind.Budget, ExportKind.Savings)
    val summaryAmount = if (report.query.kind == ExportKind.Budget) R.string.total_spent else R.string.export_allocated
    val fields = listOf(R.string.export_date, R.string.export_type, R.string.export_amount, R.string.export_category_column,
        R.string.export_payment) + (if (notes) listOf(R.string.export_notes_column) else emptyList()) +
        (if (planning) listOf(summaryAmount, R.string.export_limit, R.string.export_remaining, R.string.export_deadline) else emptyList())
    fun numeric(value: BigInteger?) = value?.let { CsvCell.Money(it) } ?: CsvCell.Text("")
    fun row(date: String, type: String, minor: BigInteger?, category: String, payment: String = "", note: String = "",
        summary: BigInteger? = null, limit: BigInteger? = null, remaining: BigInteger? = null,
        deadline: String = ""): List<CsvCell> =
        listOf(CsvCell.Text(date), CsvCell.Text(type), numeric(minor), CsvCell.Text(category), CsvCell.Text(payment)) +
            (if (notes) listOf(CsvCell.Text(note)) else emptyList()) +
            (if (planning) listOf(numeric(summary), numeric(limit), numeric(remaining), CsvCell.Text(deadline)) else emptyList())
    val rows = sequence {
        for (entry in report.ledgerRows.sortedBy { it.date }) {
            yield(row(LocalDate.ofEpochDay(entry.date).toString(), l.kind(entry), entry.amountMinor.minor,
                l.recordCategory(entry), l.payment(entry), entry.note))
        }
        for (budget in report.budgets) {
            yield(row(report.window!!.endExclusive.minusDays(1).toString(), l.text(R.string.export_budget_row),
                null, l.budgetName(budget), summary = budget.spent, limit = budget.budget.limitMinor.minor, remaining = budget.remaining))
        }
        for (goal in report.goals) {
            yield(row(report.date.toString(), l.text(R.string.export_goal_row), null, goal.goal.name,
                summary = goal.saved, limit = goal.goal.targetMinor.minor, deadline = goal.goal.deadline?.let { LocalDate.ofEpochDay(it).toString() }.orEmpty()))
            for (transfer in goal.history) {
                yield(row(LocalDate.ofEpochDay(transfer.date).toString(), l.transferType(transfer.amountMinor),
                    transfer.amountMinor.minor, goal.goal.name))
            }
        }
    }
    val writer = output.bufferedWriter(Charsets.UTF_8)
    writeCsv(writer, fields.map(l::text), rows, active)
    writer.flush()
}
