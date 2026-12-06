package com.spendly.app.domain.ledger

import java.math.BigInteger
import java.time.LocalDate
import java.time.YearMonth

internal data class ExpenseStreak(val current: Int, val longest: Int)

internal fun expenseStreak(days: Set<Long>, today: Long): ExpenseStreak {
    var previous: Long? = null
    var run = 0
    var longest = 0
    days.filter { it <= today }.sorted().forEach { day ->
        run = if (previous == day - 1) run + 1 else 1
        longest = maxOf(longest, run)
        previous = day
    }
    return ExpenseStreak(if (previous == today || previous == today - 1) run else 0, longest)
}

internal enum class GardenStage { Starting, Resting, HalfGrown, FullyGrown, Blooming }

internal data class GardenMonth(val month: YearMonth, val onPlan: Int, val tracked: Int, val hasPlan: Boolean = false) {
    val stage: GardenStage get() = when {
        onPlan >= 14 -> GardenStage.Blooming
        onPlan >= 7 -> GardenStage.FullyGrown
        onPlan > 0 -> GardenStage.HalfGrown
        tracked > 0 && hasPlan -> GardenStage.Resting
        else -> GardenStage.Starting
    }
}

internal enum class Achievement { FirstExpense, ThreeDays, SevenDays, ThirtyDays, BudgetSet, SavingsHalf, SavingsComplete }

internal data class TrackingProgress(
    val expenseDays: Set<Long>,
    val noSpendDays: Set<Long>,
    val streak: ExpenseStreak,
    val hasOverallBudget: Boolean,
    val months: Map<YearMonth, GardenMonth>,
    val achievements: Set<Achievement>
) {
    fun month(month: YearMonth): GardenMonth = months[month] ?: GardenMonth(month, 0, 0)
}

internal fun trackingProgress(
    records: List<LedgerRecord>,
    plans: PlanningContent,
    checkIns: Set<Long>,
    today: LocalDate
): TrackingProgress {
    val lastDay = today.toEpochDay()
    val expenses = records.asSequence().filter { it.kind == TransactionKind.Expense && it.date <= lastDay }
        .groupingBy { it.date }.fold(BigInteger.ZERO) { total, record -> total + record.amountMinor.minor }
    val expenseDays = expenses.keys
    val noSpendDays = checkIns.filter { it <= lastDay && it !in expenseDays }.toSet()
    val streak = expenseStreak(expenseDays, lastDay)
    val overall = plans.budgets.map { it.budget }.filter { it.categoryId == null }
    val months = mutableMapOf<YearMonth, GardenMonth>()
    val spending = mutableMapOf<Pair<BudgetPeriod, LocalDate>, BigInteger>()
    (expenseDays + noSpendDays).sorted().forEach { day ->
        val date = LocalDate.ofEpochDay(day)
        val month = YearMonth.from(date)
        val onPlan = overall.map { budget ->
            val period = if (budget.period == BudgetPeriod.Weekly) ReportPeriod.Weekly else ReportPeriod.Monthly
            val key = budget.period to period.start(date)
            val total = (spending[key] ?: BigInteger.ZERO) + (expenses[day] ?: BigInteger.ZERO)
            spending[key] = total
            total <= budget.limitMinor.minor
        }.let { checks -> checks.isNotEmpty() && checks.all { it } }
        val old = months[month] ?: GardenMonth(month, 0, 0, overall.isNotEmpty())
        months[month] = old.copy(onPlan = old.onPlan + if (onPlan) 1 else 0, tracked = old.tracked + 1)
    }
    val achievements = buildSet {
        if (streak.longest >= 1) add(Achievement.FirstExpense)
        if (streak.longest >= 3) add(Achievement.ThreeDays)
        if (streak.longest >= 7) add(Achievement.SevenDays)
        if (streak.longest >= 30) add(Achievement.ThirtyDays)
        if (plans.budgets.isNotEmpty()) add(Achievement.BudgetSet)
        if (plans.goals.any { it.saved * 2L.minor >= it.goal.targetMinor.minor }) add(Achievement.SavingsHalf)
        if (plans.goals.any { it.complete }) add(Achievement.SavingsComplete)
    }
    return TrackingProgress(expenseDays, noSpendDays, streak, overall.isNotEmpty(), months, achievements)
}
