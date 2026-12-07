package com.spendly.app

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.spendly.app.data.ledger.LedgerDatabase
import com.spendly.app.data.ledger.RoomLedgerRepository
import com.spendly.app.data.voice.*
import com.spendly.app.domain.ledger.EntrySource
import com.spendly.app.ui.navigation.SpendlyApp
import com.spendly.app.ui.screens.entry.LocalVoiceRecognizer
import com.spendly.app.ui.screens.ledger.LedgerViewModel
import com.spendly.app.ui.theme.SpendlyTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

class VoiceUiTest {
    @get:Rule val compose = createComposeRule()
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(application, LedgerDatabase::class.java).build()
    private val repository = RoomLedgerRepository(database)
    private val model = LedgerViewModel(application, SavedStateHandle(), repository)
    private val models = ViewModelStore().apply { put("ledger", model) }
    private val recognizer = TestRecognizer()
    private var grant = true
    private var permissionRequests = 0

    private class TestRecognizer : VoiceRecognizer {
        var offline = true
        var service = true
        var mode: VoiceMode? = null
        var closed = false
        private var emit: ((VoiceEvent) -> Unit)? = null
        override fun available(mode: VoiceMode) = if (mode == VoiceMode.OnDevice) offline else service
        override fun start(mode: VoiceMode, language: String, emit: (VoiceEvent) -> Unit) {
            this.mode = mode
            this.emit = emit
            closed = false
            emit(VoiceEvent.Listening)
        }
        override fun stop() { emit?.invoke(VoiceEvent.Processing) }
        override fun close() { closed = true; emit = null }
        fun deliver(event: VoiceEvent) { emit?.invoke(event) }
    }

    private val permissionOwner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?
            ) {
                check(contract is ActivityResultContracts.RequestPermission && input == android.Manifest.permission.RECORD_AUDIO)
                permissionRequests++
                Handler(Looper.getMainLooper()).post { dispatchResult(requestCode, grant) }
            }
        }
    }

    @Before
    fun setup() {
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides permissionOwner,
                LocalVoiceRecognizer provides { recognizer }) {
                SpendlyTheme { SpendlyApp(model) }
            }
        }
    }

    @After
    fun teardown() {
        models.clear()
        database.close()
    }

    @Test
    fun alternativeAndEditedSpeechRequireExplicitExpenseConfirmation() {
        openVoice()
        microphone("Start recording")
        awaitText("Listening · Microphone on")
        microphone("Stop recording")
        awaitText("Processing speech…")
        compose.runOnIdle {
            assertEquals(VoiceMode.OnDevice, recognizer.mode)
            recognizer.deliver(VoiceEvent.Result(listOf("Bus fare 80 90", "Bus fare 90")))
        }
        compose.onNodeWithText("Continue").assertDoesNotExist()
        microphone("Record again")
        awaitText("Listening · Microphone on")
        click("Cancel recording")
        awaitText("Transcription ready")
        click("Bus fare 80 90")
        click("Continue")
        awaitText("I found more than one number.", substring = true)
        compose.onNodeWithText("Editable transcription").performScrollTo().performTextReplacement("Bus fare 81.25")
        awaitText("Bus fare 81.25")
        compose.onNodeWithText("Continue").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        awaitText("Review expense")
        assertTrue(runBlocking { repository.records.first().isEmpty() })
        click("Suggested category: Transport · Use suggestion")
        click("Save Expense")
        awaitText("Rs. -81.25")
        val record = runBlocking { repository.records.first().single() }
        assertEquals(8125L, record.amountMinor)
        assertEquals(EntrySource.Voice, record.source)
        assertEquals("preset:transport", record.categoryId)
    }

    @Test
    fun deniedPermissionAndRecognitionFailureCanRetryOrUseText() {
        grant = false
        openVoice()
        microphone("Start recording")
        awaitText("Microphone access was denied.", substring = true)
        compose.runOnIdle {
            assertEquals(1, permissionRequests)
            assertNull(recognizer.mode)
            grant = true
        }
        microphone("Start recording")
        awaitText("Listening · Microphone on")
        compose.runOnIdle { recognizer.deliver(VoiceEvent.Failure(VoiceError.NoSpeech)) }
        awaitText("No speech was recognized.", substring = true)
        microphone("Start recording")
        click("Cancel recording")
        compose.runOnIdle { assertTrue(recognizer.closed) }
        click("Use text instead")
        awaitText("New Expense")
        assertTrue(runBlocking { repository.records.first().isEmpty() })
    }

    @Test
    fun serviceRequiresConsentForEachAttemptAndHandlesNetworkFailure() {
        recognizer.offline = false
        openVoice()
        microphone("Start recording")
        awaitText("Use the device speech service?")
        compose.runOnIdle {
            assertNull(recognizer.mode)
            assertEquals(0, permissionRequests)
        }
        compose.onNode(hasText("Cancel") and hasClickAction()).performClick()
        microphone("Start recording")
        compose.onNodeWithText("Use speech service").performClick()
        awaitText("Listening · Microphone on")
        compose.runOnIdle {
            assertEquals(VoiceMode.Service, recognizer.mode)
            recognizer.deliver(VoiceEvent.Failure(VoiceError.Network))
        }
        awaitText("The speech service could not connect", substring = true)
        microphone("Start recording")
        awaitText("Use the device speech service?")
        compose.runOnIdle { assertEquals(1, permissionRequests) }
    }

    private fun openVoice() {
        awaitText("No balance yet")
        click("Add Expense")
        click("Voice")
        awaitText("Voice entry")
    }

    private fun microphone(label: String) =
        compose.onNodeWithContentDescription(label).performScrollTo().performClick()

    private fun click(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun awaitText(text: String, substring: Boolean = false) {
        compose.waitUntil(10_000) { compose.onAllNodesWithText(text, substring).fetchSemanticsNodes().size == 1 }
    }
}
