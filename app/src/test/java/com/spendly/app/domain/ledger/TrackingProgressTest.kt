package com.spendly.app.domain.ledger

import java.math.BigInteger
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class TrackingProgressTest {
    private val day = LocalDate.of(2028, 3, 1)
    private val monthly = Budget("m", BudgetPeriod.Monthly, null, 100L, 80)
    private val weekly = Budget("w", BudgetPeriod.Weekly, null, 120L, 80)

    @Test
    fun expenseDatesDeduplicateAndBridgeLeapDayWithoutCountingIncomeOrFutureRecords() {
        val entries = listOf(expense("a", day.minusDays(2)), expense("b", day.minusDays(1)),
            expense("c", day.minusDays(1)), expense("d", day), expense("future", day.plusDays(1)),
            expense("income", day.minusDays(3)).copy(kind = TransactionKind.Income))
        val progress = trackingProgress(entries, PlanningContent(), setOf(day.minusDays(3).toEpochDay()), day)
        assertEquals(3, progress.expenseDays.size)
        assertEquals(ExpenseStreak(3, 3), progress.streak)
        assertEquals(setOf(Achievement.FirstExpense, Achievement.ThreeDays), progress.achievements)

        val moved = entries.map { if (it.id == "a") it.copy(date = day.minusDays(6).toEpochDay()) else it }
        assertEquals(ExpenseStreak(2, 2), trackingProgress(moved, PlanningContent(), emptySet(), day).streak)
        val deleted = moved.filter { it.id != "d" && it.id != "future" }
        assertEquals(ExpenseStreak(1, 1), trackingProgress(deleted, PlanningContent(), emptySet(), day).streak)
        assertEquals(ExpenseStreak(0, 1), trackingProgress(deleted, PlanningContent(), emptySet(), day.plusDays(1)).streak)
    }

    @Test
    fun currentStreakUsesCalendarDayInCurrentZoneAcrossMidnightAndYearBoundary() {
        val before = ZonedDateTime.of(LocalDate.of(2027, 12, 31), LocalTime.of(23, 30), ZoneId.of("Asia/Colombo"))
        val ahead = before.withZoneSameInstant(ZoneId.of("Asia/Tokyo"))
        val entries = listOf(expense("year-end", before.toLocalDate()), expense("new-year", ahead.toLocalDate()))
        assertEquals(ExpenseStreak(1, 1), trackingProgress(entries, PlanningContent(), emptySet(), before.toLocalDate()).streak)
        assertEquals(ExpenseStreak(2, 2), trackingProgress(entries, PlanningContent(), emptySet(), ahead.toLocalDate()).streak)
    }

    @Test
    fun gardenUsesUniqueActivityDaysAndBothCalendarLimits() {
        val monday = day.minusDays(2)
        val records = listOf(expense("feb", monday, 40), expense("mar", day, 80), expense("over", day.plusDays(1), 1))
        val checks = setOf(monday.toEpochDay(), day.minusDays(1).toEpochDay(), day.plusDays(2).toEpochDay())
        val progress = trackingProgress(records, plans(monthly, weekly), checks, day.plusDays(1))
        assertEquals(1, progress.noSpendDays.size)
        assertEquals(GardenMonth(YearMonth.from(monday), 2, 2, true), progress.month(YearMonth.from(monday)))
        assertEquals(GardenMonth(YearMonth.from(day), 1, 2, true), progress.month(YearMonth.from(day)))
        assertEquals(GardenStage.HalfGrown, progress.month(YearMonth.from(day)).stage)
        assertEquals(GardenStage.Resting,
            trackingProgress(listOf(expense("over", day, 101)), plans(monthly), emptySet(), day)
                .month(YearMonth.from(day)).stage)
        assertEquals(GardenStage.Starting, progress.month(YearMonth.from(day).plusMonths(1)).stage)
    }

    @Test
    fun gardenStagesGrowWithoutExpenseTransactionsWhenCheckInsMeetThePlan() {
        val end = day.withDayOfMonth(20)
        val checkIns = (1..14).map { day.withDayOfMonth(it).toEpochDay() }.toSet()
        fun at(count: Int) = trackingProgress(emptyList(), plans(monthly), checkIns.take(count).toSet(), end)
        assertEquals(GardenStage.HalfGrown, at(6).month(YearMonth.from(day)).stage)
        assertEquals(GardenStage.FullyGrown, at(7).month(YearMonth.from(day)).stage)
        assertEquals(GardenStage.FullyGrown, at(13).month(YearMonth.from(day)).stage)
        assertEquals(GardenStage.Blooming, at(14).month(YearMonth.from(day)).stage)
        assertEquals(ExpenseStreak(0, 0), at(14).streak)
        assertFalse(Achievement.FirstExpense in at(14).achievements)
    }

    @Test
    fun achievementIdsAreUniqueAndFollowRealSavingsBudgetAndTrackingEvidence() {
        val goal = SavingsGoal("goal", "Test target", 100L, null)
        val records = (0L..29L).map { expense("$it", day.minusDays(it)) }
        val first = plans(monthly).copy(goals = listOf(GoalProgress(goal,
            listOf(SavingsTransfer("a", goal.id, 50L, day.toEpochDay())))))
        val finished = first.copy(goals = listOf(GoalProgress(goal,
            listOf(SavingsTransfer("a", goal.id, 100L, day.toEpochDay())))))
        val awards = trackingProgress(records + records, finished, emptySet(), day.plusDays(5)).achievements
        assertEquals(Achievement.entries.toSet(), awards)
        assertEquals(awards, trackingProgress(records, finished, emptySet(), day.plusDays(5)).achievements)
        assertEquals(awards - Achievement.SavingsComplete, trackingProgress(records, first, emptySet(), day).achievements)
        assertEquals(emptySet<Achievement>(), trackingProgress(emptyList(), PlanningContent(), emptySet(), day).achievements)
    }

    @Test
    fun gardenUsesKnownDailyPolicyAfterEditsAndRemovalWithoutBackfillingUnknownDays() {
        val first = day.withDayOfMonth(5)
        val dates = (0L..4L).map(first::plusDays)
        val records = listOf(expense("legacy", first.minusDays(1), 20), expense("first", dates[0], 40),
            expense("edited", dates[1], 30), expense("removed", dates[2], 10), expense("later", dates[4], 25))
        val history = listOf(
            GardenBudgetDay(dates[0].toEpochDay(), null, 100),
            GardenBudgetDay(dates[1].toEpochDay(), null, 80),
            GardenBudgetDay(dates[2].toEpochDay(), null, null),
            GardenBudgetDay(dates[4].toEpochDay(), null, 125)
        )
        val progress = trackingProgress(records, PlanningContent(gardenBudgetDays = history),
            setOf(dates[3].toEpochDay()), dates.last())
        assertEquals(GardenMonth(YearMonth.from(first), 2, 3, true, unknown = 1),
            progress.month(YearMonth.from(first)))
        assertFalse(progress.hasOverallBudget)
    }

    private fun plans(vararg budgets: Budget): PlanningContent =
        PlanningContent(budgets = budgets.map { BudgetProgress(it, BigInteger.ZERO) }, loaded = true,
            gardenBudgetDays = listOf(GardenBudgetDay(day.minusMonths(2).toEpochDay(),
                budgets.firstOrNull { it.period == BudgetPeriod.Weekly }?.limitMinor,
                budgets.firstOrNull { it.period == BudgetPeriod.Monthly }?.limitMinor)))

    private fun expense(id: String, date: LocalDate, minor: Long = 1L) =
        LedgerRecord(id, TransactionKind.Expense, minor, date.toEpochDay(), "food", null, "", null,
            EntrySource.Keypad, 1L, 1L)

}
