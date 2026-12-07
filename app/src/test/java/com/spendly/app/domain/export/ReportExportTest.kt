package com.spendly.app.domain.export

import com.spendly.app.domain.ledger.*
import java.io.StringWriter
import java.math.BigInteger
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ReportExportTest {
    private val today = LocalDate.of(2026, 4, 5)
    private val records = listOf(
        record(today, "a", TransactionKind.Expense, 12525),
        record(today.minusDays(1), "b", TransactionKind.Income, 30000),
        record(today.minusMonths(1), "c", TransactionKind.Expense, 6000),
        record(today.plusDays(1), "d", TransactionKind.Expense, 9999)
    )
    private val plans = PlanningContent(loaded = true)

    @Test
    fun calendarAndCategoryExportsMatchReports() {
        for (period in ReportPeriod.entries) {
            for (category in listOf(null, "preset:food")) {
                val kind = if (category == null) ExportKind.Calendar else ExportKind.Category
                val ex = prepareExport(ExportQuery(kind, period, today, categoryId = category), today, records, plans)!!
                val expected = financialReport(records, ReportSelection(period, today.toEpochDay(), category), today)
                assertEquals(expected.window, ex.window)
                assertEquals(expected.income, ex.totals!!.income)
                assertEquals(expected.expenses, ex.totals.expenses)
                assertEquals(expected.categories, ex.totals.categories)
                assertEquals(expected.transactions, ex.ledgerRows)
            }
        }
    }

    @Test
    fun customRangeIncludesBothEndpointsAndDoesNotInventRows() {
        val query = ExportQuery(ExportKind.Custom, ReportPeriod.Daily, today.minusDays(1), today)
        val report = prepareExport(query, today, records, plans)!!
        assertEquals(listOf("a", "b"), report.ledgerRows.map { it.id })
        assertEquals(BigInteger("17475"), report.totals!!.net)
        assertNull(prepareExport(query.copy(end = today.minusDays(2)), today, records, plans))
        assertNull(prepareExport(query.copy(end = today.plusDays(1)), today, records, plans))
        val empty = prepareExport(query, today, emptyList(), plans)!!
        assertTrue(empty.ledgerRows.isEmpty())
        assertEquals(BigInteger.ZERO, empty.totals!!.expenses)
    }

    @Test
    fun budgetAndSavingsSummariesDoNotDoubleCountTransfers() {
        val budget = Budget("test", BudgetPeriod.Monthly, null, 15000, 80)
        val goal = GoalProgress(SavingsGoal("test", "Travel", 100000, null), listOf(
            SavingsTransfer("x", "test", 6000, today.minusDays(1).toEpochDay()),
            SavingsTransfer("y", "test", -1200, today.toEpochDay())
        ))
        val savedPlans = plans.copy(budgets = listOf(BudgetProgress(budget, BigInteger.ZERO)), goals = listOf(goal))
        val budgetReport = prepareExport(ExportQuery(ExportKind.Budget, ReportPeriod.Monthly, today), today, records, savedPlans)!!
        assertEquals(BigInteger("12525"), budgetReport.totals!!.expenses)
        assertEquals(BigInteger("2475"), budgetReport.budgets.single().remaining)
        val saved = prepareExport(ExportQuery(ExportKind.Savings, ReportPeriod.Monthly, today), today, records, savedPlans)!!
        assertTrue(saved.ledgerRows.isEmpty())
        assertEquals(BigInteger("4800"), saved.goals.single().saved)
        assertEquals(2, saved.savingsRows)
        assertNull(prepareExport(saved.query, today, records, savedPlans.copy(readError = true)))
    }

    @Test
    fun csvUsesBomEscapingExactDecimalAmountsAndNeutralizesFormulas() {
        val output = StringWriter()
        val values = listOf("=2+2", " +cmd", "\t\r\n@x", "\u200b－5", "කෑම, \"உணவு\"\nnote", "normal")
        writeCsv(output, listOf("Description", "Amount"), values.asSequence().map {
            listOf(CsvCell.Text(it), CsvCell.Money(BigInteger("-12345")))
        })
        val data = output.toString()
        assertTrue(data.startsWith("\uFEFF\"Description\",\"Amount\"\r\n"))
        assertTrue(data.contains("\"'=2+2\",-123.45\r\n"))
        assertTrue(data.contains("\"' +cmd\",-123.45\r\n"))
        assertTrue(data.contains("\"'\t\r\n@x\",-123.45\r\n"))
        assertTrue(data.contains("\"'\u200b－5\",-123.45\r\n"))
        assertTrue(data.contains("\"කෑම, \"\"உணவு\"\"\nnote\",-123.45\r\n"))
        assertTrue(data.endsWith("\"normal\",-123.45\r\n"))
        val empty = StringWriter()
        writeCsv(empty, listOf("Date"), emptySequence())
        assertEquals("\uFEFF\"Date\"\r\n", empty.toString())
    }

    private fun record(day: LocalDate, id: String, kind: TransactionKind, minor: Long) =
        LedgerRecord(id, kind, minor, day.toEpochDay(), "preset:food", null, "", null, EntrySource.Keypad, 0, 0)
}
