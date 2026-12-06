package com.spendly.app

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
import androidx.test.core.app.ApplicationProvider
import com.spendly.app.data.preferences.*
import com.spendly.app.ui.screens.onboarding.PreferencesViewModel
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    private val ledger = LedgerViewModel(app, SavedStateHandle(), RoomLedgerRepository(ledgerDatabase))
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

    private fun awaitText(label: String, timeout: Long = 6_000) {
        compose.waitUntil(timeout) { compose.onAllNodesWithText(label).fetchSemanticsNodes().size == 1 }
    }

    private fun click(label: String) {
        compose.onNodeWithText(label).performScrollTo().performClick()
    }
}
