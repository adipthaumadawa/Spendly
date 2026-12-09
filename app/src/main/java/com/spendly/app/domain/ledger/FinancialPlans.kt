package com.spendly.app.domain.ledger

import java.math.BigInteger
import java.time.LocalDate

internal enum class BudgetPeriod { Weekly, Monthly }
internal enum class BudgetStatus { OnTrack, NearLimit, OverLimit }

internal data class Budget(
    val id: String,
    val period: BudgetPeriod,
    val categoryId: String?,
    val limitMinor: Long,
    val warningPercent: Int
)

internal data class BudgetProgress(val budget: Budget, val spent: BigInteger) {
    val remaining: BigInteger get() = budget.limitMinor.minor - spent
    val percent: BigInteger get() = progressPercent(spent, budget.limitMinor.minor)
    val status: BudgetStatus get() = when {
        remaining.signum() < 0 -> BudgetStatus.OverLimit
        spent * 100L.minor >= budget.limitMinor.minor * budget.warningPercent.toLong().minor -> BudgetStatus.NearLimit
        else -> BudgetStatus.OnTrack
    }
}

internal fun BudgetPeriod.startDay(today: LocalDate): Long = when (this) {
    BudgetPeriod.Weekly -> ReportPeriod.Weekly
    BudgetPeriod.Monthly -> ReportPeriod.Monthly
}.start(today).toEpochDay()

internal fun budgetProgress(
    budget: Budget,
    records: List<LedgerRecord>,
    today: LocalDate
): BudgetProgress {
    val range = budget.period.startDay(today)..today.toEpochDay()
    val spent = records.asSequence().filter {
        it.kind == TransactionKind.Expense && it.date in range &&
            (budget.categoryId == null || it.categoryId == budget.categoryId)
    }.fold(BigInteger.ZERO) { total, record -> total + record.amountMinor.minor }
    return BudgetProgress(budget, spent)
}

internal data class SavingsGoal(val id: String, val name: String, val targetMinor: Long, val deadline: Long?)
internal data class SavingsTransfer(val id: String, val goalId: String, val amountMinor: Long, val date: Long)

internal data class GoalProgress(val goal: SavingsGoal, val history: List<SavingsTransfer>) {
    val saved: BigInteger = allocatedSavings(history)
    val percent: BigInteger get() = progressPercent(saved, goal.targetMinor.minor)
    val complete: Boolean get() = saved >= goal.targetMinor.minor
}

internal fun allocatedSavings(history: List<SavingsTransfer>): BigInteger =
    history.fold(BigInteger.ZERO) { total, entry -> total + entry.amountMinor.minor }

internal fun unallocatedFunds(recordedBalance: BigInteger, history: List<SavingsTransfer>): BigInteger =
    recordedBalance - allocatedSavings(history)

internal fun progressPercent(amount: BigInteger, target: BigInteger): BigInteger =
    if (target.signum() > 0) amount * 100L.minor / target else BigInteger.ZERO

internal val Long.minor: BigInteger get() = BigInteger.valueOf(this)

internal enum class PlanError {
    Amount, Threshold, DuplicateBudget, Name, Date, InsufficientFunds, InsufficientSavings, Conflict, Storage
}

internal data class GardenBudgetDay(val day: Long, val weeklyMinor: Long?, val monthlyMinor: Long?)

internal data class PlanningContent(
    val budgets: List<BudgetProgress> = emptyList(),
    val goals: List<GoalProgress> = emptyList(),
    val loaded: Boolean = false,
    val readError: Boolean = false,
    val gardenBudgetDays: List<GardenBudgetDay> = emptyList()
) {
    val allocated: BigInteger get() = goals.fold(BigInteger.ZERO) { total, goal -> total + goal.saved }
}
