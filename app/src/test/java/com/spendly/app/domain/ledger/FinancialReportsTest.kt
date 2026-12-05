package com.spendly.app.domain.ledger

import java.math.BigInteger
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class FinancialReportsTest {
    private val today = LocalDate.of(2024, 3, 3)
    private val food = "preset:food"
    private val transport = "preset:transport"

    @Test
    fun partialMonthUsesElapsedDaysAndStopsAtTheLocalDate() {
        val records = listOf(
            row("prior-day-one", "2024-02-01", 100, food),
            row("prior-day-three", "2024-02-03", 200, food),
            row("outside-prior", "2024-02-04", 50, food),
            row("march-food", "2024-03-01", 400, food),
            row("march-bus", "2024-03-03", 200, transport),
            row("march-income", "2024-03-03", 1200, null, TransactionKind.Income),
            row("later", "2024-03-04", 500, food)
        )
        val report = report(records, ReportPeriod.Monthly, today)
        assertEquals(window("2024-03-01", "2024-03-04"), report.window)
        assertEquals(window("2024-02-01", "2024-02-04"), report.previousWindow)
        assertEquals(BigInteger("600"), report.expenses)
        assertEquals(BigInteger("1200"), report.income)
        assertEquals(BigInteger("600"), report.net)
        assertEquals(BigInteger("200"), report.averageDailySpending)
        assertEquals(BigInteger("300"), report.previousSpending)
        assertEquals(BigInteger("10000"), report.changeBasisPoints)
        assertEquals(listOf(food, transport), report.categories.map { it.id })
        assertEquals(listOf(6667, 3333), report.categories.map { it.shareBasisPoints })
        assertEquals(listOf("march-income"), report.contributing(ReportMetric.Income).map { it.id })
        assertEquals(3, report.contributing(ReportMetric.Net).size)
        assertEquals(report.expenses, report.trend.single().minor)
    }

    @Test
    fun completeFebruaryIncludesLeapDayAndComparesFullCalendarMonth() {
        val records = listOf(
            row("jan", "2024-01-31", 100, transport),
            row("leap", "2024-02-29", 145, transport),
            row("next", "2024-03-01", 700, transport)
        )
        val report = report(records, ReportPeriod.Monthly, LocalDate.of(2024, 2, 29))
        assertEquals(window("2024-02-01", "2024-03-01"), report.window)
        assertEquals(window("2024-01-01", "2024-02-01"), report.previousWindow)
        assertEquals(BigInteger("145"), report.expenses)
        assertEquals(BigInteger("5"), report.averageDailySpending)
        assertEquals(5, report.trend.size)
        assertEquals(window("2024-02-29", "2024-03-01"), report.trend.last().window)
    }

    @Test
    fun mondayWeeksAndYearTransitionsUseLocalCalendarBoundaries() {
        val monday = LocalDate.of(2024, 1, 1)
        val weekly = financialReport(
            listOf(row("last", "2023-12-25", 300, food), row("now", "2024-01-01", 100, food)),
            ReportSelection(ReportPeriod.Weekly, monday.toEpochDay()), monday
        )
        assertEquals(window("2024-01-01", "2024-01-02"), weekly.window)
        assertEquals(window("2023-12-25", "2023-12-26"), weekly.previousWindow)
        assertEquals(BigInteger("300"), weekly.previousSpending)

        val yearly = report(
            listOf(row("first", "2023-01-01", 100, food), row("last", "2023-12-31", 200, food),
                row("outside", "2024-01-01", 900, food)),
            ReportPeriod.Yearly, LocalDate.of(2023, 12, 31)
        )
        assertEquals(window("2023-01-01", "2024-01-01"), yearly.window)
        assertEquals(12, yearly.trend.size)
        assertEquals(BigInteger("300"), yearly.expenses)
    }

    @Test
    fun categoryReportsAndDailyTrendUseOnlyTheirContributingExpenses() {
        val records = listOf(
            row("one-week", "2024-02-26", 150, food),
            row("outside-week", "2024-02-25", 10, food),
            row("yesterday", "2024-03-02", 50, food),
            row("today-food", "2024-03-03", 200, food),
            row("today-bus", "2024-03-03", 200, transport)
        )
        val result = financialReport(records, ReportSelection(ReportPeriod.Daily, today.toEpochDay(), food), today)
        assertEquals(listOf("today-food"), result.contributing(ReportMetric.Expenses).map { it.id })
        assertEquals(BigInteger("50"), result.previousSpending)
        assertEquals(10_000, result.categories.single().shareBasisPoints)
        assertEquals(7, result.trend.size)
        assertEquals(BigInteger("150"), result.trend.first().minor)
        assertEquals(BigInteger.ZERO, result.income)
    }

    @Test
    fun emptyAndZeroPreviousDataHaveDistinctSafeResults() {
        val empty = report(emptyList(), ReportPeriod.Daily, today)
        assertEquals(BigInteger.ZERO, empty.net)
        assertEquals(BigInteger.ZERO, empty.averageDailySpending)
        assertTrue(empty.categories.isEmpty())
        assertNull(empty.previousSpending)
        assertNull(empty.changeBasisPoints)
        assertTrue(empty.trend.all { it.minor.signum() == 0 })

        val priorIncomeOnly = report(listOf(
            row("prior", "2024-03-02", 200, null, TransactionKind.Income),
            row("current", "2024-03-03", 100, food)
        ), ReportPeriod.Daily, today)
        assertEquals(BigInteger.ZERO, priorIncomeOnly.previousSpending)
        assertEquals(BigInteger("100"), priorIncomeOnly.spendingChange)
        assertNull(priorIncomeOnly.changeBasisPoints)
    }

    @Test
    fun keepsExactAmountsBeyondLongAndRoundsTheAverageInMinorUnits() {
        val large = report(listOf(
            row("one", "2024-03-01", Long.MAX_VALUE, food),
            row("two", "2024-03-03", Long.MAX_VALUE, food)
        ), ReportPeriod.Monthly, today)
        assertEquals(BigInteger("18446744073709551614"), large.expenses)
        assertEquals(BigInteger("6148914691236517205"), large.averageDailySpending)
    }

    @Test
    fun activityFiltersCombineCategoryTypeAndInclusiveDateRange() {
        val record = row("entry", "2024-03-03", 100, food)
        val range = ActivityFilters(food, TransactionKind.Expense, ActivityDates.Range,
            LocalDate.parse("2024-03-01").toEpochDay(), today.toEpochDay())
        assertTrue(range.matches(record, today))
        assertFalse(range.copy(category = transport).matches(record, today))
        assertFalse(range.copy(kind = TransactionKind.Income).matches(record, today))
        assertFalse(range.matches(record.copy(date = today.plusDays(1).toEpochDay()), today))
        assertFalse(ActivityFilters(dates = ActivityDates.ThisWeek).matches(
            record.copy(date = today.minusDays(7).toEpochDay()), today))
    }

    private fun window(start: String, end: String) = ReportWindow(LocalDate.parse(start), LocalDate.parse(end))

    private fun report(records: List<LedgerRecord>, period: ReportPeriod, anchor: LocalDate) =
        financialReport(records, ReportSelection(period, anchor.toEpochDay()), today)

    private fun row(
        id: String, day: String, minor: Long, category: String?,
        kind: TransactionKind = TransactionKind.Expense
    ) = LedgerRecord(id, kind, minor, LocalDate.parse(day).toEpochDay(), category,
        IncomeSource.Salary.takeIf { kind == TransactionKind.Income }, "", null, EntrySource.Keypad, 1, 1)
}
