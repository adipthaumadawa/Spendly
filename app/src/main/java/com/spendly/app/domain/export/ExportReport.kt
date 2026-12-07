package com.spendly.app.domain.export

import com.spendly.app.domain.ledger.*
import java.time.LocalDate

internal enum class ExportKind { Calendar, Category, Budget, Savings, Custom }
internal enum class ExportFormat(val mime: String, val extension: String) {
    Pdf("application/pdf", "pdf"), Csv("text/csv", "csv")
}

internal data class ExportQuery(
    val kind: ExportKind,
    val period: ReportPeriod,
    val anchor: LocalDate,
    val end: LocalDate = anchor,
    val categoryId: String? = null
)

internal data class ExportReport(
    val query: ExportQuery,
    val date: LocalDate,
    val window: ReportWindow?,
    val totals: ReportTotals?,
    val budgets: List<BudgetProgress>,
    val goals: List<GoalProgress>
) {
    val ledgerRows get() = totals?.transactions.orEmpty()
    val savingsRows get() = goals.sumOf { it.history.size }
}

internal fun prepareExport(
    query: ExportQuery, today: LocalDate, records: List<LedgerRecord>, plans: PlanningContent
): ExportReport? {
    if (query.kind == ExportKind.Category && query.categoryId == null) return null
    if (query.kind == ExportKind.Savings) {
        if (!plans.loaded || plans.readError) return null
        return ExportReport(query, today, null, null, emptyList(), plans.goals.map {
            GoalProgress(it.goal, it.history.filter { row -> row.date <= today.toEpochDay() })
        })
    }
    val window = when (query.kind) {
        ExportKind.Custom -> {
            if (query.end < query.anchor || query.end > today) return null
            ReportWindow(query.anchor, query.end.plusDays(1))
        }
        else -> {
            if (query.kind == ExportKind.Budget &&
                (!plans.loaded || plans.readError || query.period !in listOf(ReportPeriod.Weekly, ReportPeriod.Monthly))) return null
            val anchor = if (query.kind == ExportKind.Budget) today else minOf(query.anchor, today)
            val start = query.period.start(anchor)
            ReportWindow(start, minOf(query.period.shifted(start, 1), today.plusDays(1)))
        }
    }
    val budgets = if (query.kind == ExportKind.Budget) {
        val period = if (query.period == ReportPeriod.Weekly) BudgetPeriod.Weekly else BudgetPeriod.Monthly
        plans.budgets.filter { it.budget.period == period }.map { budgetProgress(it.budget, records, today) }
    } else emptyList()
    val totals = reportTotals(records, window, query.categoryId.takeIf { query.kind == ExportKind.Category })
    return ExportReport(query, today, window, totals, budgets, emptyList())
}
