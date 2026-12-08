package com.spendly.app

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.spendly.app.data.ledger.LedgerDatabase
import com.spendly.app.data.ledger.RoomLedgerRepository
import com.spendly.app.data.preferences.Appearance
import com.spendly.app.data.preferences.PreferencesState
import com.spendly.app.ui.navigation.SpendlyApp
import com.spendly.app.ui.screens.ledger.LedgerViewModel
import com.spendly.app.ui.theme.SpendlyTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import java.io.File

@OptIn(ExperimentalTestApi::class)
class VisualAuditTest {
    @get:Rule val compose = createComposeRule()

    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(application, LedgerDatabase::class.java).build()
    private val ledger = LedgerViewModel(application, SavedStateHandle(), RoomLedgerRepository(database))
    private val models = ViewModelStore().apply { put("visual-ledger", ledger) }
    private val appearance = mutableStateOf(emptySet<Appearance>())

    @After
    fun close() {
        models.clear()
        database.close()
    }

    @Test
    fun capturesRepresentativeShellScreensAndKeepsSimpleActionsReachable() {
        compose.setContent {
            SpendlyTheme(appearance = appearance.value) {
                SpendlyApp(ledger, PreferencesState(appearance = appearance.value))
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("No balance yet"), 10_000)
        capture("home")
        compose.onNodeWithText("Add Expense").performClick()
        compose.onNodeWithText("Keypad").assertIsDisplayed()
        capture("add-method")
        compose.onNodeWithText("Text").performClick()
        compose.onNodeWithText("New Expense", ignoreCase = true).assertIsDisplayed()
        capture("text-entry")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Back").performClick()

        compose.runOnIdle { appearance.value = setOf(Appearance.Simple) }
        compose.onNodeWithText("Scan").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Spent today").performScrollTo()
        capture("simple")
        compose.runOnIdle { appearance.value = appearance.value + Appearance.Dark + Appearance.ReduceMotion }
        compose.onNodeWithText("Type amount").assertIsDisplayed()
        capture("simple-dark")
        compose.runOnIdle { appearance.value = setOf(Appearance.Simple, Appearance.HighContrast) }
        compose.onNodeWithText("Type amount").assertIsDisplayed()
        capture("simple-contrast")
        compose.onNodeWithText("Profile").performClick()
        compose.onNodeWithText("Profile and settings").assertIsDisplayed()
        capture("profile")
        compose.runOnIdle { appearance.value = emptySet() }
        capture("profile-light")
    }

    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("spendlyVisualCapture") != "true") return
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(application.cacheDir, "visual-audit-$name.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
