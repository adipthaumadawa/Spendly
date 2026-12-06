package com.spendly.app.domain.ledger

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class FinancialPlansTest {
    private val today = LocalDate.of(2026, 12, 9)
    private val budget = Budget("overall", BudgetPeriod.Weekly, null, 10000L, 80)

    @Test
    fun periodAndScopeUseElapsedCalendarDatesAndOnlyExpenses() {
        val records = listOf(
            record(100, today.minusDays(2)),
            record(800, today.minusDays(3)),
            record(400, today, "transport"),
            record(500, today.plusDays(1)),
            record(700, today, kind = TransactionKind.Income),
            record(200, today.minusMonths(1))
        )
        assertEquals(500L.minor, budgetProgress(budget, records, today).spent)
        val monthly = budget.copy(period = BudgetPeriod.Monthly)
        assertEquals(1300L.minor, budgetProgress(monthly, records, today).spent)
        assertEquals(900L.minor, budgetProgress(monthly.copy(categoryId = "food"), records, today).spent)
        assertEquals(0L.minor, budgetProgress(monthly.copy(categoryId = "other"), records, today).spent)
    }

    @Test
    fun thresholdsUseExactMinorUnitsAndAllowConfigurablePercent() {
        fun at(amount: Long, threshold: Int = 80) =
            budgetProgress(budget.copy(warningPercent = threshold), listOf(record(amount)), today)
        assertEquals(BudgetStatus.OnTrack, at(7999).status)
        assertEquals(BudgetStatus.NearLimit, at(8000).status)
        assertEquals(2000L.minor, at(8000).remaining)
        assertEquals(BudgetStatus.OnTrack, at(8000, 90).status)
        assertEquals(BudgetStatus.NearLimit, at(10000, 100).status)
        assertEquals(BudgetStatus.OverLimit, at(10001).status)
        assertEquals((-1L).minor, at(10001).remaining)
    }

    @Test
    fun savingsHaveIndependentProgressAndCanReturnToActive() {
        val goal = SavingsGoal("g", "Goal", 200L, null)
        val deposit = SavingsTransfer("a", goal.id, 200L, today.toEpochDay())
        val withdrawal = SavingsTransfer("b", goal.id, -75L, today.toEpochDay())
        assertTrue(GoalProgress(goal, listOf(deposit)).complete)
        val active = GoalProgress(goal, listOf(deposit, withdrawal))
        assertFalse(active.complete)
        assertEquals(62L.minor, active.percent)
        assertEquals(125L.minor, active.saved)
        val ledger = listOf(record(550, kind = TransactionKind.Income), record(300))
        val balance = checkNotNull(ledgerSummary(ledger, null, today).balance)
        assertEquals(250L.minor, balance)
        assertEquals(125L.minor, unallocatedFunds(balance, active.history))
        assertEquals(300L.minor, budgetProgress(budget, ledger, today).spent)
        assertEquals((-125L).minor, unallocatedFunds(0L.minor, active.history))
    }

    @Test
    fun aggregationCanExceedALongWithoutOverflow() {
        val doubled = Long.MAX_VALUE.minor * 2L.minor
        val progress = budgetProgress(budget.copy(limitMinor = Long.MAX_VALUE),
            listOf(record(Long.MAX_VALUE), record(Long.MAX_VALUE)), today)
        assertEquals(doubled, progress.spent)
        assertEquals(200L.minor, progress.percent)
        assertEquals(-Long.MAX_VALUE.minor, progress.remaining)
    }

    private fun record(
        amount: Long, date: LocalDate = today, category: String = "food",
        kind: TransactionKind = TransactionKind.Expense
    ) = LedgerRecord("id", kind, amount, date.toEpochDay(), category, null, "", null, EntrySource.Keypad, 0L, 0L)
}
