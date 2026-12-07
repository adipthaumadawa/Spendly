package com.spendly.app.domain.penny

import com.spendly.app.domain.ledger.*
import java.math.BigInteger
import java.time.LocalDate

internal data class PennyGoal(val name: String, val percent: BigInteger, val complete: Boolean)

internal sealed interface PennyAnswer {
    data object Clarify : PennyAnswer
    data object Unavailable : PennyAnswer
    data class NoRecords(val period: PennyPeriod) : PennyAnswer
    data class Spending(val period: PennyPeriod, val categoryId: String?, val total: BigInteger) : PennyAnswer
    data class Breakdown(val period: PennyPeriod, val rows: List<ReportCategory>) : PennyAnswer
    data class MonthComparison(val current: BigInteger?, val prior: BigInteger?, val throughDay: Int, val priorThroughDay: Int) : PennyAnswer
    data class Budgets(val rows: List<BudgetProgress>) : PennyAnswer
    data class Savings(val total: BigInteger, val goals: List<PennyGoal>) : PennyAnswer
    data class ExpenseDraft(val text: String) : PennyAnswer
}

internal class PennyEngine(private val interpreter: PennyIntentProvider = LocalPennyInterpreter) {
    fun answer(
        question: String, today: LocalDate, records: List<LedgerRecord>,
        plans: PlanningContent, ledgerReady: Boolean
    ): PennyAnswer = when (val intent = interpreter.interpret(question)) {
        PennyIntent.Clarify -> PennyAnswer.Clarify
        is PennyIntent.ExpenseDraft -> PennyAnswer.ExpenseDraft(intent.text)
        is PennyIntent.Budgets -> if (!ledgerReady || !plans.loaded || plans.readError) PennyAnswer.Unavailable else {
            val rows = plans.budgets.asSequence().map { it.budget }.filter {
                (intent.period == null || it.period == intent.period) &&
                    (intent.category == null || it.categoryId == intent.category.ledgerId())
            }.map { budgetProgress(it, records, today) }
                .sortedWith(compareByDescending<BudgetProgress> { it.status }.thenBy { it.budget.categoryId != null })
                .toList()
            PennyAnswer.Budgets(rows)
        }
        PennyIntent.Savings -> if (!plans.loaded || plans.readError) PennyAnswer.Unavailable
            else PennyAnswer.Savings(plans.allocated, plans.goals.map { PennyGoal(it.goal.name, it.percent, it.complete) })
        is PennyIntent.Spending -> if (!ledgerReady) PennyAnswer.Unavailable else {
            val report = pennyReport(records, intent.period, today)
            val category = intent.category?.ledgerId()
            if (report.transactions.isEmpty()) PennyAnswer.NoRecords(intent.period)
            else PennyAnswer.Spending(intent.period, category,
                if (category == null) report.expenses
                else report.categories.firstOrNull { it.id == category }?.minor ?: BigInteger.ZERO)
        }
        is PennyIntent.Breakdown -> if (!ledgerReady) PennyAnswer.Unavailable else {
            val report = pennyReport(records, intent.period, today)
            if (report.transactions.isEmpty()) PennyAnswer.NoRecords(intent.period)
            else PennyAnswer.Breakdown(intent.period, if (intent.categories.isEmpty()) report.categories else {
                intent.categories.map { category ->
                    val id = category.ledgerId()
                    report.categories.firstOrNull { it.id == id } ?: ReportCategory(id, BigInteger.ZERO, 0)
                }.sortedByDescending { it.minor }
            })
        }
        PennyIntent.MonthComparison -> if (!ledgerReady) PennyAnswer.Unavailable else {
            val report = pennyReport(records, PennyPeriod.Month, today)
            val start = report.previousWindow.start
            val equivalentEnd = minOf(report.window.start, start.plusDays(today.dayOfMonth.toLong()))
            val prior = records.filter { it.date in ReportWindow(start, equivalentEnd) }
            PennyAnswer.MonthComparison(report.expenses.takeIf { report.transactions.isNotEmpty() },
                prior.takeIf { it.isNotEmpty() }?.filter { it.kind == TransactionKind.Expense }
                    ?.fold(BigInteger.ZERO) { total, row -> total + row.amountMinor.minor }, today.dayOfMonth, equivalentEnd.minusDays(1).dayOfMonth)
        }
    }

    private fun pennyReport(records: List<LedgerRecord>, period: PennyPeriod, today: LocalDate): FinancialReport {
        val anchor = if (period == PennyPeriod.LastMonth) today.minusMonths(1) else today
        return financialReport(records, ReportSelection(period.report, anchor.toEpochDay()), today)
    }
}
