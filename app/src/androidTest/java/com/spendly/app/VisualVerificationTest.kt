package com.spendly.app

import android.app.Application
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.spendly.app.data.ledger.LedgerDatabase
import com.spendly.app.data.ledger.RoomLedgerRepository
import com.spendly.app.data.preferences.Language
import com.spendly.app.data.preferences.SetupStep
import com.spendly.app.data.preferences.SpendlyPreferences
import com.spendly.app.data.preferences.TextSize
import com.spendly.app.domain.ledger.*
import com.spendly.app.ui.components.SpendlyScaffold
import com.spendly.app.ui.screens.ledger.DetailScreen
import com.spendly.app.ui.screens.ledger.LedgerContent
import com.spendly.app.ui.screens.ledger.LedgerOperation
import com.spendly.app.ui.screens.ledger.LedgerViewModel
import com.spendly.app.ui.screens.ledger.formatMinor
import com.spendly.app.data.preferences.Appearance
import com.spendly.app.ui.theme.SpendlyTheme
import com.spendly.app.ui.screens.onboarding.PreferencesViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.math.BigInteger
import java.util.Locale

@OptIn(ExperimentalTestApi::class)
class VisualVerificationTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(app, LedgerDatabase::class.java).build()
    private val ledger = RoomLedgerRepository(database)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val file = File(app.cacheDir, "visual-preferences-${System.nanoTime()}.preferences_pb")
    private val preferences = SpendlyPreferences(PreferenceDataStoreFactory.create(scope = scope) { file })
    private val models = ViewModelStore()
    private val note = "Campus workshop supplies, replacement cables, and shared equipment for the student design exhibition"
    private val goal = "Campus equipment reserve"

    @After
    fun close() {
        models.clear()
        database.close()
        runBlocking { scope.coroutineContext[Job]?.cancelAndJoin() }
        file.delete()
    }

    @Test fun populatedEnglish() = verifyLanguage(Language.English)
    @Test fun populatedSinhala() = verifyLanguage(Language.Sinhala)
    @Test fun populatedTamil() = verifyLanguage(Language.Tamil)

    @Test
    fun keyboardDoneClarifiesAmbiguousExpenseAndDismissesImeWithoutSaving() {
        val resources = launch(Language.English)
        fun label(id: Int) = resources.getString(id)
        tap(label(R.string.add_expense))
        tap(label(R.string.text_entry))
        val field = compose.onNodeWithText(label(R.string.expense_sentence_label))
        field.performScrollTo().performClick()
        compose.waitUntil(10_000) { imeVisible() }
        field.performTextInput("Bus fare 80 and 90")
        compose.onNodeWithText(label(R.string.continue_entry)).performScrollTo().assertIsDisplayed()
        capture("keyboard-visible", includeSystemUi = true)
        field.performImeAction()
        val error = label(R.string.expense_text_multiple)
        awaitText(error)
        compose.onNodeWithText(error).performScrollTo().assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        compose.waitUntil(10_000) { !imeVisible() }
        assertEquals(0, runBlocking { ledger.records.first().size })
        capture("keyboard-dismissed", includeSystemUi = true)
    }

    @Test
    fun reducedMotionKeepsLoadingLabelAndLedgerErrorReadable() {
        val readError = mutableStateOf(false)
        compose.setContent {
            SpendlyTheme(appearance = setOf(Appearance.ReduceMotion)) {
                SpendlyScaffold {
                    DetailScreen(null, LedgerContent(readError = readError.value), LedgerOperation(), {}, {}, {})
                }
            }
        }
        compose.onNodeWithText(app.getString(R.string.notice_loading)).assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertCountEquals(0)
        capture("detail-loading")
        compose.runOnIdle { readError.value = true }
        compose.onNodeWithText(app.getString(R.string.ledger_read_error)).assertIsDisplayed()
        capture("detail-error")
    }

    private fun seedVisualLedger() {
        val today = LocalDate.now()
        val category = LedgerCategory("preset:food")
        runBlocking {
            assertNull(ledger.save(EntryDraft(kind = TransactionKind.Income, source = EntrySource.Keypad,
                date = today.toEpochDay(), amount = "9876543210987654.32", incomeSource = IncomeSource.Salary), null, today))
            assertNull(ledger.save(EntryDraft(kind = TransactionKind.Expense, source = EntrySource.Keypad,
                date = today.toEpochDay(), amount = "1234567890123456.78", categoryId = category.id, note = note), category, today))
            assertNull(ledger.planning.saveBudget(Budget("visual-budget", BudgetPeriod.Monthly, null,
                234_567_890_123_456_789L, 80), false, today))
            assertNull(ledger.planning.saveGoal(SavingsGoal("visual-goal", goal, 500_000L, null), false, today))
            assertNull(ledger.planning.moveSavings("visual-allocation", "visual-goal", 125_000L, false, today))
        }
    }

    @Test fun amountLayoutsEnglish() = verifyAmountLayouts(Language.English)
    @Test fun amountLayoutsSinhala() = verifyAmountLayouts(Language.Sinhala)
    @Test fun amountLayoutsTamil() = verifyAmountLayouts(Language.Tamil)

    @Test fun accessibleNarrowEnglish() = verifyNarrowAccessibility(Language.English)
    @Test fun accessibleNarrowSinhala() = verifyNarrowAccessibility(Language.Sinhala)
    @Test fun accessibleNarrowTamil() = verifyNarrowAccessibility(Language.Tamil)

    @Test fun receiptControlsAreLocalizedAndReachableInEnglish() =
        verifyReceiptControls(Language.English)

    @Test fun receiptControlsAreLocalizedAndReachableInSinhala() =
        verifyReceiptControls(Language.Sinhala)

    @Test fun receiptControlsAreLocalizedAndReachableInTamil() =
        verifyReceiptControls(Language.Tamil)

    @Test fun voiceControlsAreLocalizedAndReachableInEnglish() = verifyVoiceControls(Language.English)
    @Test fun voiceControlsAreLocalizedAndReachableInSinhala() = verifyVoiceControls(Language.Sinhala)
    @Test fun voiceControlsAreLocalizedAndReachableInTamil() = verifyVoiceControls(Language.Tamil)

    private fun verifyReceiptControls(language: Language) {
        val resources = launch(language)
        fun label(id: Int) = resources.getString(id)

        awaitText(label(R.string.home))
        compose.onNodeWithContentDescription(label(R.string.add)).performClick()
        tap(label(R.string.scan))
        val cameraLabel = label(R.string.receipt_camera)
        val camera = compose.onNodeWithContentDescription(cameraLabel)
            .assertIsDisplayed().assertHasClickAction()
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        assertEquals(Role.Button, camera.fetchSemanticsNode().config[SemanticsProperties.Role])
        val manual = compose.onNodeWithText(label(R.string.receipt_manual))
            .performScrollTo().assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)
        assertEquals(Role.Button, manual.fetchSemanticsNode().config[SemanticsProperties.Role])
    }

    private fun verifyVoiceControls(language: Language) {
        val resources = launch(language)
        fun label(id: Int) = resources.getString(id)
        awaitText(label(R.string.home))
        compose.onNodeWithContentDescription(label(R.string.add)).performClick()
        tap(label(R.string.voice))
        val microphone = compose.onNodeWithContentDescription(label(R.string.voice_start))
            .assertIsDisplayed().assertHasClickAction()
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        assertEquals(Role.Button, microphone.fetchSemanticsNode().config[SemanticsProperties.Role])
        val textFallback = compose.onNodeWithText(label(R.string.voice_use_text))
            .performScrollTo().assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)
        assertEquals(Role.Button, textFallback.fetchSemanticsNode().config[SemanticsProperties.Role])
    }

    private fun verifyNarrowAccessibility(language: Language) {
        seedVisualLedger()
        val resources = launch(language, narrow = true)
        val locale = Locale.forLanguageTag(language.tag)
        fun label(id: Int) = resources.getString(id)
        fun money(amount: String) = resources.getString(R.string.allowance_value, formatMinor(BigInteger(amount), locale))
        awaitText(label(R.string.plan_unallocated_label))
        assertGroupedText(hasText(money("864197532086294754")), money("864197532086294754"), locale)

        compose.onNodeWithText(label(R.string.activity)).performClick()
        awaitText(note)
        val signed = resources.getString(R.string.expense_signed_amount, money("123456789012345678"))
        assertGroupedText(hasText(signed), signed, locale)
        tap(note)
        tap(label(R.string.delete_amount))
        val dialogTitle = label(R.string.delete_transaction)
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, dialogTitle)).assertIsDisplayed()
        compose.onNodeWithText(label(R.string.cancel_setup)).performScrollTo().performClick()
        compose.onNodeWithContentDescription(label(R.string.back)).performScrollTo().performClick()

        compose.onNodeWithTag("activity_history").performScrollToIndex(0)
        tap(label(R.string.reports))
        tap(label(R.string.report_daily))
        tap(label(R.string.current_period))
        val date = LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
        val dateButton = compose.onNodeWithTag("report_period_date").assertIsDisplayed()
            .assertHasClickAction().assertHeightIsAtLeast(48.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNode(hasText(date) and hasAnyAncestor(hasTestTag("report_period_date")), useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { check(it(layouts)) }
        assertEquals(1, layouts.single().lineCount)
        check(!layouts.single().hasVisualOverflow) {
            val result = layouts.single()
            "Period date overflows: size=${result.size}, width=${result.didOverflowWidth}, height=${result.didOverflowHeight}"
        }
        val export = compose.onNodeWithText(label(R.string.export_action)).assertIsDisplayed()
        check(export.fetchSemanticsNode().boundsInRoot.top >= dateButton.fetchSemanticsNode().boundsInRoot.bottom)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.setInTouchMode(false)
        try {
            for (step in 1..8) {
                val semantics = dateButton.fetchSemanticsNode().config
                if (semantics.contains(SemanticsProperties.Focused) && semantics[SemanticsProperties.Focused]) break
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_TAB)
            }
            dateButton.assertIsFocused()
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_ENTER)
            compose.onNodeWithText(label(R.string.cancel_setup)).assertIsDisplayed().performClick()
        } finally {
            instrumentation.setInTouchMode(true)
        }
        assertEquals(2, runBlocking { ledger.records.first().size })
    }

    private fun verifyAmountLayouts(language: Language) {
        seedVisualLedger()
        val resources = launch(language)
        val locale = Locale.forLanguageTag(language.tag)
        fun label(id: Int) = resources.getString(id)
        val balance = resources.getString(R.string.allowance_value,
            formatMinor(BigInteger("864197532086419754"), locale))
        awaitText(balance)
        assertGroupedText(hasText(balance), balance, locale)
        capture("populated-home-${language.tag}")

        compose.onNodeWithText(label(R.string.activity)).performClick()
        awaitText(note)
        tap(label(R.string.reports))
        awaitText(label(R.string.report_folders))
        awaitText(label(R.string.report_folder_help))
        tap(label(R.string.report_daily))
        awaitText(label(R.string.current_period))
        tap(label(R.string.current_period))
        awaitText(label(R.string.average_daily_spending))
        assertReportAverage(resources, language)
    }

    private fun verifyLanguage(language: Language) {
        seedVisualLedger()
        val resources = launch(language)
        fun label(id: Int, vararg args: Any) = resources.getString(id, *args)
        val suffix = language.tag
        val navigation = listOf(R.string.home, R.string.activity, R.string.goals, R.string.profile)
        awaitText(label(R.string.home))
        val nav = navigation.map { id ->
            compose.onNodeWithText(label(id)).assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)
        }
        nav.first().assertIsSelected()
        compose.onNodeWithContentDescription(label(R.string.add)).assertHasClickAction()
            .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        val xPositions = nav.map { it.fetchSemanticsNode().boundsInRoot.center.x }
        check(xPositions.zipWithNext().all { (a, b) -> a < b })
        awaitText(note, substring = true)
        val locale = Locale.forLanguageTag(suffix)
        val balance = label(R.string.allowance_value, formatMinor(BigInteger("864197532086419754"), locale))
        assertGroupedText(hasText(balance), balance, locale)
        capture("populated-home-$suffix")

        nav[1].performClick()
        awaitText(note)
        val expenseAmount = label(R.string.expense_signed_amount, label(R.string.allowance_value,
            formatMinor(BigInteger("123456789012345678"), Locale.forLanguageTag(suffix))))
        val layout = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(expenseAmount, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { check(it(layout)) }
        assertEquals(1, layout.single().lineCount)
        capture("populated-activity-$suffix")
        tap(note)
        awaitText(label(R.string.expense_details))
        capture("populated-detail-$suffix")
        tap(label(R.string.delete_amount))
        awaitText(label(R.string.delete_transaction))
        capture("delete-dialog-$suffix")
        compose.onNodeWithText(label(R.string.cancel_setup)).performClick()
        compose.onNodeWithContentDescription(label(R.string.back)).performScrollTo().assertIsDisplayed().assertHasClickAction().performClick()

        compose.onNodeWithTag("activity_history").performScrollToIndex(0)
        tap(label(R.string.reports))
        tap(label(R.string.report_daily))
        tap(label(R.string.current_period))
        assertReportAverage(resources, language)
        val chart = label(R.string.notice_chart_summary, "VISUAL_TOTAL")
        val prefix = chart.substringBefore("VISUAL_TOTAL").trim()
        val chartMatcher = hasContentDescription(prefix, substring = true)
        compose.waitUntilAtLeastOneExists(chartMatcher, 10_000)
        compose.onNode(chartMatcher).performScrollTo().assertIsDisplayed()
        capture("populated-report-$suffix")
        compose.onNodeWithContentDescription(label(R.string.back)).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription(label(R.string.back)).performScrollTo().assertIsDisplayed().performClick()

        nav[2].performClick()
        awaitText(goal)
        capture("populated-goals-$suffix")
        nav[3].performClick()
        awaitText(label(R.string.profile_and_settings))
        capture("large-profile-$suffix")
        assertEquals(2, runBlocking { ledger.records.first().size })
    }

    private fun assertReportAverage(resources: Resources, language: Language) {
        val averageLabel = resources.getString(R.string.average_daily_spending)
        val locale = Locale.forLanguageTag(language.tag)
        val amount = resources.getString(R.string.allowance_value,
            formatMinor(BigInteger("123456789012345678"), locale))
        val averageRow = hasAnyAncestor(hasTestTag("report_average_spending"))
        compose.onNode(hasText(averageLabel) and averageRow, useUnmergedTree = true)
            .performScrollTo().assertIsDisplayed()
        assertGroupedText(hasText(amount) and averageRow, amount, locale)
        capture("report-average-${language.tag}")
    }

    private fun assertGroupedText(matcher: SemanticsMatcher, amount: String, locale: Locale) {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNode(matcher, useUnmergedTree = true)
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { check(it(results)) }
        val layout = results.single()
        check(!layout.hasVisualOverflow)
        val raw = layout.layoutInput.text.text
        val lines = (0 until layout.lineCount).map { line ->
            raw.substring(layout.getLineStart(line), layout.getLineEnd(line, visibleEnd = true))
        }
        assertEquals(amount, lines.joinToString(""))
        val separator = DecimalFormatSymbols.getInstance(locale).groupingSeparator
        check(lines.dropLast(1).all { it.endsWith(separator) })
    }

    private fun launch(language: Language, narrow: Boolean = false): Resources {
        runBlocking {
            preferences.move(SetupStep.Language, SetupStep.Complete)
            preferences.setLanguage(language, duringSetup = false)
            preferences.setTextSize(TextSize.Large)
        }
        val preferenceModel = PreferencesViewModel(app, preferences) {}
        val ledgerModel = LedgerViewModel(app, SavedStateHandle(), ledger)
        models.put("preferences", preferenceModel)
        models.put("ledger", ledgerModel)
        compose.activityRule.scenario.onActivity {
            it.enableEdgeToEdge()
            it.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        compose.setContent {
            if (narrow) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 1.15f)) {
                    Box(Modifier.width(320.dp).fillMaxHeight()) { SpendlyRoot(preferenceModel, ledgerModel) }
                }
            } else SpendlyRoot(preferenceModel, ledgerModel)
        }
        val config = Configuration(app.resources.configuration)
        config.setLocale(Locale.forLanguageTag(language.tag))
        return app.createConfigurationContext(config).resources
    }

    private fun imeVisible(): Boolean = compose.runOnUiThread {
        ViewCompat.getRootWindowInsets(compose.activity.window.decorView)?.isVisible(WindowInsetsCompat.Type.ime()) == true
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performScrollTo().assertIsDisplayed().performClick()
    }

    private fun awaitText(text: String, substring: Boolean = false) {
        compose.waitUntilAtLeastOneExists(hasText(text, substring = substring), 10_000)
    }

    private fun capture(name: String, includeSystemUi: Boolean = false) {
        if (InstrumentationRegistry.getArguments().getString("spendlyVisualCapture") != "true") return
        val bitmap = if (includeSystemUi) {
            checkNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        } else compose.onAllNodes(isRoot()).onLast().captureToImage().asAndroidBitmap()
        File(app.cacheDir, "visual-verify-$name.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
