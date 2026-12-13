package com.spendly.app

import androidx.test.espresso.Espresso.closeSoftKeyboard
import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import com.spendly.app.data.ledger.LedgerDatabase
import com.spendly.app.data.ledger.RoomLedgerRepository
import com.spendly.app.ui.screens.ledger.LedgerViewModel
import com.spendly.app.domain.ledger.*
import com.spendly.app.data.security.LockTimeout
import com.spendly.app.data.security.PinVerifier
import com.spendly.app.data.security.SecurityConfig
import com.spendly.app.data.security.SecurityStore
import com.spendly.app.ui.screens.security.AppSecurityViewModel
import java.time.LocalDate
import androidx.test.core.app.ApplicationProvider
import com.spendly.app.data.preferences.*
import com.spendly.app.ui.screens.onboarding.PreferencesViewModel
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OnboardingTest {
    @get:Rule val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val directory = checkNotNull(app.cacheDir).resolve("onboarding-${System.nanoTime()}").apply { mkdir() }
    private val file = File(directory, "test.preferences_pb")
    private var scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var repository = repository()
    private val oldModels = mutableListOf<ViewModelStore>()
    private val ledgerDatabase = Room.inMemoryDatabaseBuilder(app, LedgerDatabase::class.java).build()
    private val ledgerRepository = RoomLedgerRepository(ledgerDatabase)
    private val ledger = LedgerViewModel(app, SavedStateHandle(), ledgerRepository)
    private val ledgerStore = ViewModelStore().apply { put("ledger", ledger) }

    private fun repository() = SpendlyPreferences(PreferenceDataStoreFactory.create(scope = scope) { file })

    private fun newModel(): PreferencesViewModel {
        val model = PreferencesViewModel(app, repository) {}
        oldModels += ViewModelStore().apply { put("test-preferences", model) }
        return model
    }

    @After
    fun tearDown() {
        ledgerStore.clear()
        ledgerDatabase.close()
        oldModels.forEach(ViewModelStore::clear)
        runBlocking { scope.coroutineContext[Job]?.cancelAndJoin() }
        directory.deleteRecursively()
    }

    @Test
    fun completesSkippableFlowAndReopensHomeFromDisk() {
        val first = newModel()
        val shown = androidx.compose.runtime.mutableStateOf(first)
        compose.setContent { SpendlyRoot(shown.value, ledger) }
        awaitText("Choose your language", 8_000)
        click("Continue")
        click("Next")
        click("Skip for now")
        compose.onNodeWithText("Choose Your Categories").assertExists()
        click("Food")
        click("Continue")
        click("Skip for now")
        compose.onNodeWithText("Meet your financial companion").assertExists()
        click("Skip for now")
        awaitText("No balance yet")
        val saved = runBlocking { repository.state.first() }
        assertEquals(SetupStep.Complete, saved.step)
        assertFalse(Category.Food in saved.categories)
        assertFalse(saved.reminderEnabled)

        oldModels.forEach(ViewModelStore::clear)
        runBlocking { scope.coroutineContext[Job]?.cancelAndJoin() }
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        repository = repository()
        val restarted = newModel()
        compose.runOnIdle { shown.value = restarted }
        awaitText("No balance yet")
        compose.onNodeWithText("Choose your language").assertDoesNotExist()
        compose.onNodeWithText("Profile").performClick()
        compose.onNodeWithText("தமிழ்").performScrollTo().performClick()
        awaitText("சுயவிவரமும் அமைப்புகளும்")
        assertEquals(Language.Tamil, runBlocking { repository.state.first() }.language)
    }

    @Test
    fun persistsCustomAllowanceAndPreferencesWithoutCreatingRecords() = runBlocking {
        repository.setLanguage(Language.Sinhala, true)
        repository.move(SetupStep.Welcome, SetupStep.Allowance)
        repository.saveAllowance(Allowance(250050, Period.Custom, 10), true)
        repository.saveCategories(setOf(Category.Bills), setOf("Books"), true)
        repository.saveReminder(true, 21, true)
        repository.move(SetupStep.Companion, SetupStep.Complete)
        repository.setTextSize(TextSize.Large)
        val saved = repository.state.first()
        assertEquals(Allowance(250050, Period.Custom, 10), saved.allowance)
        assertEquals(setOf(Category.Bills), saved.categories)
        assertEquals(setOf("Books"), saved.customCategories)
        assertTrue(saved.reminderEnabled)
        assertEquals(21, saved.reminderHour)
        assertEquals(TextSize.Large, saved.textSize)
    }

    @Test
    fun settingsAndSimpleHomeRemainUsableWithLargeSystemText() {
        runBlocking {
            repository.move(SetupStep.Language, SetupStep.Complete)
            repository.setTextSize(TextSize.Large)
        }
        val model = newModel()
        compose.setContent {
            val density = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, 1.7f)
            ) { SpendlyRoot(model, ledger) }
        }
        awaitText("No balance yet")
        compose.onNodeWithText("Profile").performClick()
        click("Dark mode")
        click("High contrast")
        click("Reduce motion")
        click("Simple mode")
        click("Privacy and security")
        click("Hide amounts on Home")
        compose.onNodeWithContentDescription("Back").performClick()
        click("Notification settings")
        compose.onNodeWithText("Enable notifications").performScrollTo().assertIsDisplayed()
        click("Daily expense reminder")
        compose.onNodeWithText("Customize time", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Home").performClick()
        awaitText("Spent today")
        click("Speak")
        awaitText("Voice entry")
        compose.onNodeWithContentDescription("Back").performClick()
        click("Type amount")
        awaitText("Food")
        val saved = runBlocking { repository.state.first() }
        assertEquals(Appearance.entries.toSet(), saved.appearance)
        assertEquals(TextSize.Large, saved.textSize)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Profile").performClick()
        click("தமிழ்")
        awaitText("இருண்ட பயன்முறை")
        compose.onNodeWithText("இருண்ட பயன்முறை").performScrollTo().assertIsDisplayed()
        click("සිංහල")
        awaitText("අඳුරු මාදිලිය")
        compose.onNodeWithText("අඳුරු මාදිලිය").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun reminderEntryRequestOpensExpenseMethods() {
        runBlocking { repository.move(SetupStep.Language, SetupStep.Complete) }
        val model = newModel()
        compose.setContent { SpendlyRoot(model, ledger, addRequest = 1) }
        awaitText("Keypad")
        compose.onNodeWithText("Keypad").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun reportExportRequiresUnlockAndBlocksHiddenAmounts() {
        runBlocking {
            repository.move(SetupStep.Language, SetupStep.Complete)
            val today = LocalDate.now()
            val food = LedgerCategory(Category.Food.ledgerId())
            assertNull(ledgerRepository.save(EntryDraft(kind = TransactionKind.Expense, source = EntrySource.Keypad,
                date = today.toEpochDay(), amount = "80.25", categoryId = food.id, note = "Synthetic private report note"),
                food, today))
        }
        val prefs = newModel()
        val verifier = com.spendly.app.data.security.PinVerifier.create("2851".toCharArray(), true)
        val store = object : com.spendly.app.data.security.SecurityStore {
            override fun read() = com.spendly.app.data.security.SecurityConfig(verifier)
            override fun write(value: com.spendly.app.data.security.SecurityConfig) = Unit
            override fun disable() = error("Unexpected disable")
        }
        val lock = com.spendly.app.ui.screens.security.AppSecurityViewModel(app, store) {}
        oldModels += ViewModelStore().apply { put("export-security", lock) }
        compose.setContent {
            androidx.compose.runtime.LaunchedEffect(Unit) { lock.foreground() }
            SpendlyRoot(prefs, ledger, security = lock)
        }
        awaitText("Unlock Spendly")
        compose.onNodeWithText("Export").assertDoesNotExist()
        for (digit in "2851") click(digit.toString())
        awaitText("Activity", 45_000)
        compose.onNodeWithText("Activity").performClick()
        click("Reports")
        click("Daily")
        click("Current period")
        awaitText("Daily report")
        click("Export")
        awaitText("Report preview")
        compose.onNodeWithText("Synthetic private report note").assertDoesNotExist()
        click("Include transaction descriptions and notes")
        awaitText("Synthetic private report note")
        click("Share report")
        awaitText("Continue to sharing")
        compose.runOnIdle { lock.lock() }
        awaitText("Unlock Spendly")
        compose.onNodeWithText("Continue to sharing").assertDoesNotExist()
        runBlocking { repository.setAppearance(Appearance.HideAmounts, true) }
        for (digit in "2851") click(digit.toString())
        awaitText("To export a report, turn off Hide amounts in Privacy and security.", 45_000)
        compose.onNodeWithText("Report preview").assertDoesNotExist()
        compose.onNodeWithText("Share report").assertDoesNotExist()
    }

    @Test
    fun pendingReminderCannotOpenExpenseEntryUntilPinUnlocks() {
        runBlocking { repository.move(SetupStep.Language, SetupStep.Complete) }
        val prefs = newModel()
        val verifier = com.spendly.app.data.security.PinVerifier.create("2851".toCharArray(), true)
        val store = object : com.spendly.app.data.security.SecurityStore {
            var saved = com.spendly.app.data.security.SecurityConfig(verifier)
            override fun read() = saved
            override fun write(value: com.spendly.app.data.security.SecurityConfig) { saved = value }
            override fun disable() = error("Unexpected disable")
        }
        val lock = com.spendly.app.ui.screens.security.AppSecurityViewModel(app, store) {}
        oldModels += ViewModelStore().apply { put("security", lock) }
        var handled = false
        compose.setContent {
            androidx.compose.runtime.LaunchedEffect(Unit) { lock.foreground() }
            SpendlyRoot(prefs, ledger, addRequest = 1, security = lock) { handled = true }
        }
        awaitText("Unlock Spendly")
        compose.onNodeWithText("Keypad").assertDoesNotExist()
        compose.runOnIdle { assertFalse(handled) }
        for (digit in "1111") click(digit.toString())
        awaitText("Incorrect PIN.", 45_000)
        compose.onNodeWithText("Keypad").assertDoesNotExist()
        for (digit in "2851") click(digit.toString())
        awaitText("Keypad", 15_000)
        compose.runOnIdle { assertTrue(handled) }
    }

    @Test
    fun pennyUsesRecordedDataAndDraftStaysUnconfirmed() {
        runBlocking {
            repository.move(SetupStep.Language, SetupStep.Complete)
            val today = LocalDate.now()
            val food = LedgerCategory(Category.Food.ledgerId())
            assertNull(ledgerRepository.save(EntryDraft(kind = TransactionKind.Expense, source = EntrySource.Keypad,
                date = today.toEpochDay(), amount = "80.25", categoryId = food.id), food, today))
        }
        val model = newModel()
        compose.setContent { SpendlyRoot(model, ledger) }
        awaitText("Profile")
        compose.onNodeWithText("Profile").performClick()
        click("Penny")
        click("Turn on Penny assistant")
        awaitText("Penny assistant")
        click("How much did I spend today?")
        awaitText("Today · Recorded spending: Rs. 80.25")
        compose.onNodeWithText("Ask something").performScrollTo().performTextInput("Record: Bus fare 90")
        click("Send question")
        click("Open expense draft")
        awaitText("Bus fare 90")
        assertEquals(1, runBlocking { ledgerRepository.records.first().size })
        click("Continue")
        awaitText("Review expense")
        assertEquals(1, runBlocking { ledgerRepository.records.first().size })
        assertTrue(runBlocking { repository.state.first().learnedCategories.isEmpty() })
    }

    @Test
    fun pennyClearHideAndDisableProtectConversation() {
        runBlocking {
            repository.move(SetupStep.Language, SetupStep.Complete)
            repository.setPennyAssistant(true)
        }
        val model = newModel()
        compose.setContent { SpendlyRoot(model, ledger) }
        awaitText("Profile")
        compose.onNodeWithText("Profile").performClick()
        click("Penny")
        click("How much did I spend today?")
        awaitText("Today · No transactions recorded.")
        click("Clear conversation")
        compose.onNodeWithText("Today · No transactions recorded.").assertDoesNotExist()
        click("How much did I spend today?")
        awaitText("Today · No transactions recorded.")
        runBlocking { repository.setAppearance(Appearance.HideAmounts, true) }
        awaitText("Conversation is paused while amounts are hidden.")
        compose.waitUntil(6_000) { ledger.pennyConversation.state.value.messages.isEmpty() }
        compose.onNodeWithText("Ask something").assertDoesNotExist()
        click("Enable Penny assistant")
        awaitText("Turn on Penny assistant")
        assertFalse(runBlocking { repository.state.first().pennyAssistantEnabled })
        assertTrue(runBlocking { ledgerRepository.records.first().isEmpty() })
    }

    @Test
    fun noSpendCheckInAndGardenSurvivePreferenceStoreReopen() {
        runBlocking {
            repository.move(SetupStep.Language, SetupStep.Complete)
            repository.showProgressOnHome(true)
            repository.showPennyOnHome(true)
            assertNull(ledgerRepository.planning.saveBudget(
                Budget("garden", BudgetPeriod.Monthly, null, 10000L, 80), false
            ))
        }
        val shown = androidx.compose.runtime.mutableStateOf(newModel())
        compose.setContent { androidx.compose.runtime.key(shown.value) { SpendlyRoot(shown.value, ledger) } }
        awaitText("No balance yet")
        compose.onNodeWithContentDescription("Penny").performScrollTo().performClick()
        click("How is my budget?")
        awaitText("Your budgets are within their warning thresholds.")
        compose.onNodeWithContentDescription("Back").performClick()
        awaitText("Streaks & Badges")
        click("Streaks & Badges")
        click("Log a no-spend day")
        awaitText("Remove today's check-in")
        awaitText("Longest streak · 0 days")
        click("Open my garden")
        awaitText("1 of 1 tracked days within budget")
        assertTrue(runBlocking { ledgerRepository.records.first() }.isEmpty())

        oldModels.forEach(ViewModelStore::clear)
        runBlocking { scope.coroutineContext[Job]?.cancelAndJoin() }
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        repository = repository()
        val saved = runBlocking { repository.state.first().progress }
        assertTrue(saved.showOnHome)
        assertTrue(saved.showPenny)
        assertEquals(setOf(LocalDate.now().toEpochDay()), saved.noSpendDays)
        val reopened = newModel()
        compose.runOnIdle { shown.value = reopened }
        awaitText("No balance yet")
        click("Streaks & Badges")
        click("Open my garden")
        awaitText("1 of 1 tracked days within budget")
        compose.onNodeWithContentDescription("Back").performClick()
        awaitText("Remove today's check-in")
        click("Remove today's check-in")
        awaitText("Log a no-spend day")
    }

    @Test
    fun streakBadgesReactToBackdatedExpenseEditsAndDeletion() {
        val today = LocalDate.now()
        val food = LedgerCategory(Category.Food.ledgerId())
        val dates = (1L..3L).map { today.minusDays(it).toEpochDay() }
        val entries = dates.map { date ->
            EntryDraft(kind = TransactionKind.Expense, source = EntrySource.Keypad,
                date = date, amount = "1", categoryId = food.id)
        }
        runBlocking {
            repository.move(SetupStep.Language, SetupStep.Complete)
            entries.forEach { assertNull(ledgerRepository.save(it, food, today)) }
        }
        val model = newModel()
        compose.setContent { SpendlyRoot(model, ledger) }
        awaitText("Rs. -3")
        compose.onNodeWithText("Goals").performClick()
        click("Streak")
        awaitText("Longest streak · 3 days")
        compose.onNodeWithText("Three days").performScrollTo().assertIsDisplayed()

        runBlocking {
            val draft = entries[1]
            val original = ledgerRepository.records.first().single { it.id == draft.id }
            assertNull(ledgerRepository.save(draft.copy(date = today.toEpochDay(),
                originalUpdatedAt = original.updatedAt), food, today))
        }
        awaitText("Longest streak · 2 days")
        runBlocking {
            val record = ledgerRepository.records.first().single { it.id == entries[1].id }
            assertTrue(ledgerRepository.delete(record))
        }
        awaitText("Longest streak · 1 day")
    }

    @Test
    fun categoryLearningRequiresApprovalAndCanBeForgottenWithoutDeletingTheExpense() {
        runBlocking { repository.move(SetupStep.Language, SetupStep.Complete) }
        val model = newModel()
        compose.setContent { SpendlyRoot(model, ledger) }
        awaitText("No balance yet")
        assertFalse(runBlocking { repository.state.first().categoryLearning })
        compose.onNodeWithText("Profile").performClick()
        click("Privacy and security")
        click("Allow category learning")
        compose.waitUntil(6_000) { runBlocking { repository.state.first().categoryLearning } }
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Home").performClick()

        enterBusFare("80")
        click("Education")
        click("Remember this category for this description")
        click("Cancel and discard")
        assertTrue(runBlocking { repository.state.first().learnedCategories.isEmpty() })
        assertTrue(runBlocking { ledgerRepository.records.first().isEmpty() })
        compose.onNodeWithContentDescription("Back").performClick()

        enterBusFare("80")
        click("Education")
        click("Remember this category for this description")
        click("Save Expense")
        awaitText("Rs. -80")
        assertEquals(mapOf("bus fare" to "preset:education"), runBlocking { repository.state.first().learnedCategories })

        enterBusFare("65")
        compose.onNodeWithText("Remembered category: Education · Use suggestion")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Education").performScrollTo().assertIsNotSelected()
        click("Cancel and discard")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Profile").performClick()
        click("Privacy and security")
        click("Forget preference for “bus fare”")
        awaitText("No learned category preferences yet.")
        assertEquals("preset:education", runBlocking { ledgerRepository.records.first().single().categoryId })
    }

    @Test
    fun categoryPreferencesPersistAndStorageEnforcesConsent() = runBlocking {
        val food = Category.Food.ledgerId()
        val education = Category.Education.ledgerId()
        repository.rememberCategory("Bus fare", food)
        assertTrue(repository.state.first().learnedCategories.isEmpty())
        repository.setCategoryLearning(true)
        repository.rememberCategory("Bus fare", food)
        repository.rememberCategory(" bus  FARE ", education)
        scope.coroutineContext[Job]?.cancelAndJoin()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        repository = repository()
        assertTrue(repository.state.first().categoryLearning)
        assertEquals(mapOf("bus fare" to education), repository.state.first().learnedCategories)
        repository.setCategoryLearning(false)
        repository.rememberCategory("Bus fare", food)
        assertEquals(mapOf("bus fare" to education), repository.state.first().learnedCategories)
        repository.forgetAllCategories()
        assertTrue(repository.state.first().learnedCategories.isEmpty())
    }

    private fun enterBusFare(amount: String) {
        click("Add Expense")
        click("Text")
        compose.onNodeWithText("Expense description").performScrollTo().performTextInput("Bus fare $amount")
        closeSoftKeyboard()
        click("Continue")
        val reviewOpened = runCatching {
            compose.waitUntil(6_000) {
                compose.onAllNodesWithText("Review expense").fetchSemanticsNodes().size == 1
            }
        }.isSuccess
        val draftAtFailure = runBlocking { ledger.draft.first() }
        val operationAtFailure = ledger.operation.value
        assertTrue("Review did not open after confirming the synthetic text draft. " +
            "draft=$draftAtFailure, operation=$operationAtFailure, issue=${ledger.textIssue.value}\n" +
            compose.onRoot().printToString(), reviewOpened)
        awaitText("Review expense")
    }

    private fun awaitText(label: String, timeout: Long = 6_000) {
        compose.waitUntil(timeout) { compose.onAllNodesWithText(label).fetchSemanticsNodes().size == 1 }
    }

    @Test
    fun reminderWaitsForUnlockAndKeepsTheActiveDraftUntilDismissed() {
        runBlocking { repository.move(SetupStep.Language, SetupStep.Complete) }
        val model = newModel()
        val security = AppSecurityViewModel(app, object : SecurityStore {
            private var config: SecurityConfig? = SecurityConfig(
                PinVerifier.create("2851".toCharArray(), true), LockTimeout.Immediate, biometrics = false
            )
            override fun read() = config
            override fun write(value: SecurityConfig) { config = value }
            override fun disable() { config = null }
        }) {}
        oldModels += ViewModelStore().apply { put("security", security) }
        val request = androidx.compose.runtime.mutableIntStateOf(0)
        var handled = 0
        compose.setContent {
            SpendlyRoot(model, ledger, request.intValue, security) {
                handled++
                request.intValue = 0
            }
        }
        awaitText("Unlock Spendly")
        compose.runOnIdle { security.foreground(); security.submit("2851".toCharArray()) }
        awaitText("No balance yet", 45_000)
        click("Add Expense")
        click("Keypad")
        awaitText("Food")
        lateinit var pendingDraft: EntryDraft
        compose.runOnIdle {
            ledger.change { it.copy(amount = "125.50", note = "Synthetic draft") }
            pendingDraft = checkNotNull(ledger.draft.value)
            security.lock()
            request.intValue = 1
        }
        awaitText("Unlock Spendly")
        compose.onNodeWithText("Keypad").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(0, handled)
            security.submit("2851".toCharArray())
        }
        awaitText("Food", 45_000)
        compose.runOnIdle {
            assertEquals(pendingDraft, ledger.draft.value)
            assertEquals(0, handled)
        }
        compose.onNodeWithContentDescription("Back").performClick()
        awaitText("Keypad")
        compose.runOnIdle {
            assertNull(ledger.draft.value)
            assertEquals(1, handled)
        }
        compose.onNodeWithContentDescription("Back").performClick()
        awaitText("No balance yet")
    }

    private fun click(label: String) {
        compose.onNodeWithText(label).performScrollTo().performClick()
    }
}
