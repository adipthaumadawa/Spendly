package com.spendly.app

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.spendly.app.data.ledger.LedgerDatabase
import com.spendly.app.data.ledger.RoomLedgerRepository
import com.spendly.app.ui.navigation.SpendlyApp
import com.spendly.app.domain.ledger.*
import java.time.LocalDate
import com.spendly.app.ui.screens.ledger.LedgerViewModel
import com.spendly.app.ui.theme.SpendlyTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SpendlyShellTest {
    @get:Rule val compose = createComposeRule()
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(application, LedgerDatabase::class.java).build()
    private val repository = RoomLedgerRepository(database)
    private val model = LedgerViewModel(application, SavedStateHandle(), repository)
    private val models = ViewModelStore().apply { put("ledger", model) }

    @Before
    fun launchShell() {
        compose.setContent { SpendlyTheme { SpendlyApp(model) } }
    }

    @After
    fun tearDown() {
        models.clear()
        database.close()
    }

    @Test
    fun freshHomeShowsEmptyState() {
        awaitText("No balance yet")
        compose.onNodeWithText("Home").assertIsSelected()
        compose.onNodeWithText("No transactions yet.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tabsAndAddActionKeepSelectedDestination() {
        compose.onNodeWithText("Activity").performClick()
        awaitText("No transactions yet.")
        compose.onNodeWithText("Goals").performClick()
        awaitText("No savings goals yet.")
        compose.onNodeWithText("No savings goals yet.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Profile").performClick()
        compose.onNodeWithText("Profile and settings").assertIsDisplayed()
        compose.onNodeWithContentDescription("Add").performClick()
        compose.onNodeWithText("Keypad").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Profile and settings").assertIsDisplayed()
    }

    @Test
    fun expenseReviewQuickAddIncomeAndHomeBalancesUseSavedRecords() {
        awaitText("No balance yet")
        click("Add Expense")
        click("Keypad")
        click("Food")
        click("2")
        click("5")
        click("0")
        click("Continue")
        compose.onNodeWithText("Review expense").assertIsDisplayed()
        assertTrue(runBlocking { repository.records.first() }.isEmpty())
        click("Cash")
        click("Save Expense")
        awaitText("Rs. -250")
        assertEquals(1, runBlocking { repository.records.first() }.size)

        click("Food · Rs. 250")
        compose.onNodeWithText("Review expense").assertIsDisplayed()
        click("Cancel and discard")
        assertEquals(1, runBlocking { repository.records.first() }.size)

        click("Add Income")
        click("Salary")
        click("5")
        click("0")
        click("0")
        click("Save Income")
        awaitText("Rs. 250")
        assertEquals(2, runBlocking { repository.records.first() }.size)
    }

    @Test
    fun textSuggestionCanBeOverriddenAndSavedTransactionCanBeEditedAndDeleted() {
        awaitText("No balance yet")
        click("Add Expense")
        click("Text")
        click("Enter details manually")
        compose.onNodeWithText("Amount · LKR").performScrollTo().performTextInput("18.50")
        compose.onNodeWithText("Note (optional)").performScrollTo().performTextInput("Bus fare")
        closeSoftKeyboard()
        click("Suggested category: Transport · Use suggestion")
        click("Other")
        click("Continue")
        awaitText("Review expense")
        assertTrue(runBlocking { repository.records.first() }.isEmpty())
        click("Save Expense")
        awaitText("Rs. -18.50")
        assertEquals("preset:other", runBlocking { repository.records.first() }.single().categoryId)

        compose.onNodeWithText("Activity").performClick()
        click("Bus fare")
        click("Edit")
        click("Transport")
        click("Continue")
        click("Save changes")
        awaitText("Expense details")
        assertEquals("preset:transport", runBlocking { repository.records.first() }.single().categoryId)

        click("Delete")
        compose.onNodeWithText("Delete transaction?").assertIsDisplayed()
        compose.onAllNodesWithText("Delete").onLast().performClick()
        awaitText("No transactions yet.")
        assertTrue(runBlocking { repository.records.first() }.isEmpty())
    }

    @Test
    fun naturalTextRequiresClarificationAndOnlySavesTheConfirmedReview() {
        awaitText("No balance yet")
        click("Add Expense")
        click("Text")
        val sentence = compose.onNodeWithText("Expense description")
        sentence.performScrollTo().performTextInput("Bus fare 80 and 90")
        closeSoftKeyboard()
        click("Continue")
        try {
            compose.waitUntil(10_000) { model.textIssue.value != null }
        } catch (failure: ComposeTimeoutException) {
            throw AssertionError(
                "Natural expense clarification did not update. " +
                    "Draft='${model.expenseText.value}', issue=${model.textIssue.value}, " +
                    "semantics=${compose.onRoot().printToString()}", failure
            )
        }
        assertEquals(ExpenseTextIssue.MultipleAmounts, model.textIssue.value)
        compose.onNodeWithText("I found more than one number", substring = true).performScrollTo().assertIsDisplayed()
        assertTrue(runBlocking { repository.records.first() }.isEmpty())

        sentence.performScrollTo().performTextReplacement("பஸ் கட்டணம் 80")
        // The physical IME occasionally consumes the subsequent review action after replacement.
        closeSoftKeyboard()
        click("Continue")
        awaitText("Review expense")
        compose.onNodeWithText("Transport").performScrollTo().assertIsNotSelected()
        assertTrue(runBlocking { repository.records.first() }.isEmpty())
        click("Edit amount")
        awaitText("New Expense")
        compose.onNodeWithText("Amount · LKR").performScrollTo().performTextReplacement("81.25")
        closeSoftKeyboard()
        click("Continue")
        awaitText("Review expense")
        click("Suggested category: Transport · Use suggestion")
        click("Other")
        assertTrue(runBlocking { repository.records.first() }.isEmpty())
        click("Save Expense")
        awaitText("Rs. -81.25")
        val saved = runBlocking { repository.records.first().single() }
        assertEquals(8125L, saved.amountMinor)
        assertEquals("பஸ் கட்டணம்", saved.note)
        assertEquals("preset:other", saved.categoryId)
    }

    @Test
    fun reportsReactToRoomUpdatesAndOpenContributingTransactions() {
        compose.onNodeWithText("Activity").performClick()
        click("Reports")
        click("Daily")
        click("Current period")
        compose.onNodeWithText("No transactions in this period.").performScrollTo().assertIsDisplayed()

        val today = LocalDate.now()
        val transport = LedgerCategory("preset:transport")
        val draft = EntryDraft(kind = TransactionKind.Expense, source = EntrySource.Keypad,
            date = today.toEpochDay(), amount = "40", categoryId = transport.id, note = "Rail fare")
        runBlocking {
            assertNull(repository.save(draft, transport, today))
            assertNull(repository.save(EntryDraft(kind = TransactionKind.Income, source = EntrySource.Keypad,
                date = today.toEpochDay(), amount = "100", incomeSource = IncomeSource.Salary), null, today))
        }
        awaitText("Rs. 60")
        val original = runBlocking { repository.records.first().single { it.id == draft.id } }
        runBlocking {
            assertNull(repository.save(draft.copy(amount = "60", originalUpdatedAt = original.updatedAt), transport, today))
        }
        awaitText("Rs. 40")

        click("Table")
        compose.onNodeWithText("Share").performScrollTo().assertIsDisplayed()
        click("Transport")
        awaitText("Category report: Transport")
        compose.onNodeWithContentDescription("Back").performScrollTo().performClick()
        awaitText("Daily report")
        click("Total spent")
        click("Rail fare")
        compose.onNodeWithText("Expense details").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Rail fare").assertIsDisplayed()

        val changed = runBlocking { repository.records.first().single { it.id == draft.id } }
        assertTrue(runBlocking { repository.delete(changed) })
        awaitText("No transactions in this period.")
    }

    @Test
    fun activitySearchAndTypeDateFiltersWorkTogether() {
        val today = LocalDate.now()
        val food = LedgerCategory("preset:food")
        runBlocking {
            assertNull(repository.save(EntryDraft(kind = TransactionKind.Expense, source = EntrySource.Keypad,
                date = today.toEpochDay(), amount = "30", categoryId = food.id, note = "Campus snack"), food, today))
            assertNull(repository.save(EntryDraft(kind = TransactionKind.Income, source = EntrySource.Keypad,
                date = today.minusDays(1).toEpochDay(), amount = "100", incomeSource = IncomeSource.Salary,
                note = "Campus stipend"), null, today))
        }
        compose.onNodeWithText("Activity").performClick()
        compose.onNodeWithText("Search transactions or categories").performTextInput("stipend")
        compose.onNodeWithTag("activity_history").performScrollToNode(hasText("Campus stipend"))
        compose.onNodeWithText("Campus stipend").assertIsDisplayed()
        compose.onNodeWithTag("activity_history").performScrollToNode(hasText("Filters"))
        click("Filters")
        selectRadio("Income")
        selectRadio("Today")
        click("Apply filters")
        awaitText("No matching transactions.")
        click("Clear filters")
        awaitText("Campus snack")
    }

    @Test
    fun weeklyBudgetWarnsAfterExpenseIsRecordedAndOpensFromReports() {
        awaitText("No balance yet")
        compose.onNodeWithText("Goals").performClick()
        click("Budget")
        selectRadio("Weekly")
        click("Create budget")
        click("1")
        click("0")
        click("0")
        click("Save budget")
        awaitText("Rs. 100 left")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Home").performClick()
        click("Add Expense")
        click("Keypad")
        click("Food")
        click("1")
        click("2")
        click("5")
        click("Continue")
        click("Save Expense")
        awaitText("Overall budget · Weekly · Over the limit. Over by Rs. 25")
        assertEquals(12500L, runBlocking { repository.records.first().single().amountMinor })
        compose.onNodeWithText("Confirm").performClick()
        awaitText("Overall budget · Weekly · Over the limit. Over by Rs. 25")
        compose.onNodeWithText("Activity").performClick()
        click("Reports")
        click("Budget")
        selectRadio("Weekly")
        awaitText("Over by Rs. 25")
        click("Over by Rs. 25")
        click("Delete budget")
        compose.onAllNodesWithText("Delete budget").onLast().performClick()
        awaitText("No overall budget for this period.")
        assertEquals(1, runBlocking { repository.records.first().size })
    }

    @Test
    fun goalFundingAndWithdrawalSwitchCompletionWithoutLedgerEntries() {
        val today = LocalDate.now()
        val income = EntryDraft(kind = TransactionKind.Income, source = EntrySource.Keypad,
            date = today.toEpochDay(), amount = "100", incomeSource = IncomeSource.Salary)
        assertNull(runBlocking { repository.save(income, null, today) })
        awaitText("Rs. 100")
        compose.onNodeWithText("Goals").performClick()
        click("Create new goal")
        compose.onNodeWithText("Goal name").performScrollTo().performTextInput("Campus fund")
        compose.onNodeWithText("Target amount (LKR)").performScrollTo().performTextInput("50")
        click("Save goal")
        awaitText("Campus fund")
        enterSavingsAmount("50")
        click("Confirm contribution")
        awaitText("Goal completed")
        selectRadio("Withdraw")
        enterSavingsAmount("5")
        click("Confirm withdrawal")
        awaitText("Rs. 45 of Rs. 50")
        assertEquals(1, runBlocking { repository.records.first().size })
        compose.onNodeWithContentDescription("Back").performClick()
        awaitText("Unallocated funds · Rs. 55")
        awaitText("Campus fund")
        selectRadio("Completed goals")
        awaitText("No completed goals yet.")
    }

    private fun enterSavingsAmount(amount: String) {
        compose.onNodeWithText("Amount (LKR)").performScrollTo().performTextInput(amount)
    }

    private fun selectRadio(text: String) {
        compose.onNode(hasText(text) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .performScrollTo().performClick()
    }

    private fun click(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun awaitText(text: String) {
        try {
            compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().size == 1 }
        } catch (failure: ComposeTimeoutException) {
            throw AssertionError("Timed out waiting for '$text'. Semantics: ${compose.onRoot().printToString()}", failure)
        }
    }
}
