package com.spendly.app.domain.penny

import com.spendly.app.data.preferences.Category
import com.spendly.app.domain.ledger.*
import java.math.BigInteger
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PennyEngineTest {
    private val today = LocalDate.of(2026, 2, 3)
    private val engine = PennyEngine()
    private val noPlans = PlanningContent(loaded = true)

    @Test
    fun recognizesSupportedQuestionsInThreeLanguagesAndMixedSpeech() {
        val cases = mapOf(
            "How much did I spend today?" to PennyIntent.Spending(PennyPeriod.Today),
            "How much did I spend this month?" to PennyIntent.Spending(PennyPeriod.Month),
            "What is my remaining budget?" to PennyIntent.Budgets(),
            "Am I exceeding my budget?" to PennyIntent.Budgets(),
            "Where did most of my money go?" to PennyIntent.Breakdown(PennyPeriod.Month),
            "How much did I spend on food?" to PennyIntent.Spending(PennyPeriod.Month, Category.Food),
            "How much have I saved?" to PennyIntent.Savings,
            "Compare this month with last month." to PennyIntent.MonthComparison,
            "අද මම කොපමණ වියදම් කළාද?" to PennyIntent.Spending(PennyPeriod.Today),
            "මේ සතියේ වියදම් සාරාංශය" to PennyIntent.Breakdown(PennyPeriod.Week),
            "මගේ අයවැය කොහොමද?" to PennyIntent.Budgets(),
            "இன்று நான் எவ்வளவு செலவு செய்தேன்?" to PennyIntent.Spending(PennyPeriod.Today),
            "இந்த வாரச் செலவுச் சுருக்கம்" to PennyIntent.Breakdown(PennyPeriod.Week),
            "என் வரவு செலவு எப்படி உள்ளது?" to PennyIntent.Budgets(),
            "எவ்வளவு சேமித்துள்ளேன்?" to PennyIntent.Savings,
            "අද food spending" to PennyIntent.Spending(PennyPeriod.Today, Category.Food),
            "இந்த மாதம் food செலவு" to PennyIntent.Spending(PennyPeriod.Month, Category.Food)
        )
        for ((question, intent) in cases) assertEquals(question, intent, LocalPennyInterpreter.interpret(question))
    }

    @Test
    fun refusesAmbiguousUnsupportedAndMutableRequests() {
        listOf("Should I invest?", "Can I afford headphones?", "Predict my food spending",
            "Spending today or this month", "How much did I spend on rent?", "How much did I spend on food and rent?", "Budget for June",
            "How much have I saved and spent?", "Delete lunch", "Record bus fare 80 or 90",
            "I spent 50", "Summarize a movie", "   ", "x".repeat(241)).forEach { question ->
            assertEquals(question, PennyIntent.Clarify, LocalPennyInterpreter.interpret(question))
        }
        assertEquals(PennyIntent.ExpenseDraft("Bus fare 80"), LocalPennyInterpreter.interpret("Record: Bus fare 80"))
    }

    @Test
    fun distinguishingMissingDataFromZeroDoesNotTreatIncomeAsSpending() {
        assertEquals(PennyAnswer.NoRecords(PennyPeriod.Today), answer("How much did I spend today?"))
        assertEquals(PennyAnswer.Unavailable, engine.answer("How much did I spend today?", today, emptyList(), noPlans, false))
        val income = row(today, 100_00, kind = TransactionKind.Income)
        assertEquals(PennyAnswer.Spending(PennyPeriod.Today, null, BigInteger.ZERO),
            answer("How much did I spend today?", income))
        assertEquals(PennyAnswer.Spending(PennyPeriod.Month, Category.Transport.ledgerId(), BigInteger.ZERO),
            answer("How much did I spend on transport?", income, row(today, 80_00)))
    }

    @Test
    fun sumsExactMinorUnitsAndComparesEquivalentElapsedMonthWindows() {
        val complete = listOf(row(today, Long.MAX_VALUE), row(today.minusDays(1), 88),
            row(today.plusDays(1), 1_00), row(today.minusMonths(1), 10_05),
            row(today.minusMonths(1).plusDays(1), 91_00))
        val comparison = answer("Compare this month with last month", *complete.toTypedArray()) as PennyAnswer.MonthComparison
        assertEquals(Long.MAX_VALUE.minor + 88L.minor, comparison.current)
        assertEquals(1005L.minor, comparison.prior)
        assertEquals(3, comparison.throughDay)
        assertEquals(3, comparison.priorThroughDay)
        assertNull((answer("Compare this month with last month", complete.first()) as PennyAnswer.MonthComparison).prior)
    }

    @Test
    fun comparesCategoriesAndUsesBudgetPeriodsAndNetSavings() {
        val history = listOf(row(today, 8500), row(today.minusDays(2), 3000, Category.Transport))
        val top = answer("Where did most of my money go?", *history.toTypedArray()) as PennyAnswer.Breakdown
        assertEquals(listOf(Category.Food.ledgerId(), Category.Transport.ledgerId()), top.rows.map { it.id })
        val comparison = answer("Compare food and transport", *history.toTypedArray()) as PennyAnswer.Breakdown
        assertEquals(top.rows, comparison.rows)
        val plans = PlanningContent(
            listOf(BudgetProgress(Budget("food", BudgetPeriod.Monthly, Category.Food.ledgerId(), 10000, 80), BigInteger.ZERO)),
            listOf(GoalProgress(SavingsGoal("goal", "Books", 10000, null),
                listOf(SavingsTransfer("saved", "goal", 4000, today.toEpochDay()),
                    SavingsTransfer("taken", "goal", -1500, today.toEpochDay())))), loaded = true
        )
        val budget = engine.answer("What is my remaining budget?", today, history, plans, true) as PennyAnswer.Budgets
        assertEquals(1500L.minor, budget.rows.single().remaining)
        assertEquals(BudgetStatus.NearLimit, budget.rows.single().status)
        assertEquals(PennyAnswer.Budgets(emptyList()), engine.answer("weekly budget", today, history, plans, true))
        assertEquals(PennyAnswer.Savings(2500L.minor, listOf(PennyGoal("Books", 25L.minor, false))),
            engine.answer("How much have I saved?", today, history, plans, true))
        assertEquals(PennyAnswer.Savings(BigInteger.ZERO, emptyList()), answer("How much have I saved?"))
    }

    private fun answer(question: String, vararg rows: LedgerRecord) = engine.answer(question, today, rows.toList(), noPlans, true)

    private fun row(
        date: LocalDate, amount: Long, category: Category = Category.Food, kind: TransactionKind = TransactionKind.Expense
    ) = LedgerRecord("$date:$amount", kind, amount, date.toEpochDay(), category.ledgerId(),
        null, "", null, EntrySource.Keypad, 0, 0)
}
