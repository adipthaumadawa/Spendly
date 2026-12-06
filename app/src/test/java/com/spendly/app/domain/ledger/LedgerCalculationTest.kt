package com.spendly.app.domain.ledger

import com.spendly.app.data.preferences.Allowance
import com.spendly.app.data.preferences.Category
import com.spendly.app.data.preferences.Period
import com.spendly.app.ui.screens.ledger.formatMinor
import java.math.BigInteger
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class LedgerCalculationTest {
    private val today = LocalDate.of(2026, 12, 7)
    private val food = Category.Food.ledgerId()
    private val transport = Category.Transport.ledgerId()

    @Test
    fun realBalanceAndMonthlyAllowanceAreIndependent() {
        val records = listOf(
            transaction("new", TransactionKind.Expense, 15050, today),
            transaction("old", TransactionKind.Expense, 20000, today.minusMonths(1)),
            transaction("income", TransactionKind.Income, 100000, today.minusMonths(1))
        )
        val result = ledgerSummary(records, Allowance(10000, Period.Monthly), today)
        assertEquals(BigInteger("64950"), result.balance)
        assertEquals(BigInteger("15050"), result.allowance?.spentMinor)
        assertEquals(BigInteger("-5050"), result.allowance?.remainingMinor)
        assertEquals(BigInteger("150"), result.allowance?.usedPercent)
        assertNull(ledgerSummary(emptyList(), Allowance(10000, Period.Monthly), today).balance)
    }

    @Test
    fun weeklyAndRollingPeriodsHaveInclusiveBoundaries() {
        val records = listOf(
            transaction("mon", TransactionKind.Expense, 100, today),
            transaction("sun", TransactionKind.Expense, 200, today.minusDays(1)),
            transaction("sat", TransactionKind.Expense, 400, today.minusDays(2)),
            transaction("fri", TransactionKind.Expense, 800, today.minusDays(3)),
            transaction("future", TransactionKind.Expense, 1000, today.plusDays(1))
        )
        assertEquals(BigInteger("100"), ledgerSummary(records, Allowance(2000, Period.Weekly), today).allowance?.spentMinor)
        assertEquals(BigInteger("700"), ledgerSummary(records, Allowance(2000, Period.Custom, 3), today).allowance?.spentMinor)
    }

    @Test
    fun aggregateAndFormattingStayExactBeyondLong() {
        val records = List(2) { transaction(it.toString(), TransactionKind.Income, Long.MAX_VALUE, today) }
        val balance = checkNotNull(ledgerSummary(records, null, today).balance)
        assertEquals(BigInteger("18446744073709551614"), balance)
        assertEquals("184,467,440,737,095,516.14", formatMinor(balance, Locale.US))
    }

    @Test
    fun validatesBothTypesAndNeverMutatesSuggestedCategory() {
        val draft = EntryDraft(kind = TransactionKind.Expense, source = EntrySource.Text, date = today.toEpochDay(),
            amount = "25.15", note = "bus fare")
        listOf("0", "-1", "12.001", "92233720368547758.08").forEach {
            assertEquals(EntryError.Amount, draft.copy(amount = it).validate(today.toEpochDay(), setOf(food)))
        }
        assertEquals(EntryError.Category, draft.validate(today.toEpochDay(), setOf(food, transport)))
        assertEquals(transport, suggestCategory(draft.note, setOf(food, transport)))
        assertNull(draft.categoryId)
        assertNull(draft.copy(categoryId = food).validate(today.toEpochDay(), setOf(food)))
        val income = draft.copy(kind = TransactionKind.Income)
        assertEquals(EntryError.IncomeSource, income.validate(today.toEpochDay(), emptySet()))
        assertEquals(EntryError.Date, income.copy(date = today.plusDays(1).toEpochDay()).validate(today.toEpochDay(), emptySet()))
        assertNull(income.copy(incomeSource = IncomeSource.Salary).validate(today.toEpochDay(), emptySet()))
    }

    @Test
    fun quickAddUsesDistinctRealExpensesAndApprovedPreferencesCanSuggestCustomCategories() {
        val custom = customLedgerCategory("Campus")
        val record = transaction("old", TransactionKind.Expense, 1200, today, custom.id, "Tea")
        assertEquals(custom.id, customLedgerCategory(" campus ").id)
        assertEquals(food, suggestCategory(" tea ", setOf(custom.id, food)))
        assertEquals(custom.id, suggestCategory(" tea ", setOf(custom.id, food), mapOf("tea" to custom.id)))
        val entries = listOf(record.copy(id = "new"), record, transaction("income", TransactionKind.Income, 3000, today))
        assertEquals(listOf("new"), ledgerSummary(entries, null, today).quickAdds.map { it.id })
    }

    private fun transaction(
        id: String, kind: TransactionKind, amount: Long, date: LocalDate,
        category: String = food, note: String = ""
    ) = LedgerRecord(id, kind, amount, date.toEpochDay(), category.takeIf { kind == TransactionKind.Expense },
        IncomeSource.Salary.takeIf { kind == TransactionKind.Income }, note, null, EntrySource.Keypad, 1, 1)
}
