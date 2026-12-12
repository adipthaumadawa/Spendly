package com.spendly.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.spendly.app.data.ledger.LedgerDatabase
import com.spendly.app.data.ledger.RoomLedgerRepository
import com.spendly.app.data.receipt.ReceiptScanner
import com.spendly.app.domain.ledger.EntrySource
import com.spendly.app.ui.navigation.SpendlyApp
import com.spendly.app.ui.screens.entry.TakeReceiptPicture
import com.spendly.app.ui.screens.ledger.LedgerViewModel
import com.spendly.app.ui.theme.SpendlyTheme
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

class ReceiptUiTest {
    @get:Rule val compose = createComposeRule()
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(application, LedgerDatabase::class.java).build()
    private val repository = RoomLedgerRepository(database)
    private val model = LedgerViewModel(application, SavedStateHandle(), repository)
    private val models = ViewModelStore().apply { put("ledger", model) }
    private val folder = File(application.cacheDir, "receipt-camera")
    private var fixture: File? = null
    private var cameraMode = CameraMode.Cancel
    private var selectedImage: Uri? = null

    private enum class CameraMode { Cancel, Deny, Capture }

    @Test
    fun receiptCleanupKeepsPendingCaptureAndRemovesStaleFile() = runBlocking {
        folder.mkdirs()
        val stale = File.createTempFile("receipt-", ".jpg", folder)
        val pending = File.createTempFile("receipt-", ".jpg", folder)
        try {
            val old = System.currentTimeMillis() - 48 * 60 * 60 * 1000L
            assertTrue(stale.setLastModified(old))
            assertTrue(pending.setLastModified(old))
            val scanner = ReceiptScanner(application, SavedStateHandle(mapOf("receipt_camera_file" to pending.name)), this)
            assertFalse(stale.exists())
            assertTrue(pending.exists())
            assertTrue(scanner.state.value.waitingForSource)
            scanner.clear()
            assertFalse(pending.exists())
        } finally {
            stale.delete()
            pending.delete()
        }
    }

    private val resultOwner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?
            ) {
                val handler = Handler(Looper.getMainLooper())
                when (contract) {
                    is TakeReceiptPicture -> when (cameraMode) {
                        CameraMode.Deny -> throw SecurityException("Test camera access denied")
                        CameraMode.Cancel -> handler.post { dispatchResult(requestCode, false) }
                        CameraMode.Capture -> {
                            application.contentResolver.openOutputStream(input as Uri)!!.use { output ->
                                syntheticReceipt().compress(Bitmap.CompressFormat.PNG, 100, output)
                            }
                            handler.post { dispatchResult(requestCode, true) }
                        }
                    }
                    is ActivityResultContracts.PickVisualMedia -> {
                        val uri = selectedImage
                        handler.post { dispatchResult(requestCode, uri) }
                    }
                    else -> error("Unexpected receipt activity result contract")
                }
            }
        }
    }

    @Before
    fun launchShell() {
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides resultOwner) {
                SpendlyTheme { SpendlyApp(model) }
            }
        }
    }

    @After
    fun tearDown() {
        models.clear()
        database.close()
        fixture?.delete()
    }

    @Test
    fun cameraAndGalleryResultsRunRealOcrAndSaveOnlyTheEditedReview() {
        cameraMode = CameraMode.Capture
        openScanner()
        compose.onNodeWithContentDescription("Take receipt photo").performScrollTo().performClick()
        awaitPreview()
        // The captured file is released once the in-memory preview is ready.
        compose.waitUntil(6_000) { folder.listFiles().orEmpty().none { it.name.startsWith("receipt-") } }
        click("Rotate photo")
        compose.waitUntil(6_000) { model.receipts.state.value.preview?.width == 850 }

        folder.mkdirs()
        val galleryFile = File.createTempFile("fixture-", ".png", folder)
        fixture = galleryFile
        galleryFile.outputStream().use { syntheticReceipt().compress(Bitmap.CompressFormat.PNG, 100, it) }
        selectedImage = FileProvider.getUriForFile(application, "${application.packageName}.receipt-camera", galleryFile)
        click("Replace photo from gallery")
        compose.waitUntil(6_000) { model.receipts.state.value.preview?.width == 1000 }
        click("Read receipt")
        awaitText("Detected total · Rs. 250", 25_000)
        assertTrue(runBlocking { repository.records.first().isEmpty() })

        click("Review receipt expense")
        awaitText("Review expense")
        assertTrue(runBlocking { repository.records.first().isEmpty() })
        assertEquals("SAMPLE CAFE", model.draft.value?.note)
        click("Suggested category: Food · Use suggestion")
        compose.onNodeWithText("Merchant or note (optional)").performScrollTo().performTextReplacement("Verified cafe")
        click("Edit amount")
        compose.onNodeWithText("Amount · LKR").performScrollTo().performTextReplacement("251.25")
        closeSoftKeyboard()
        click("Continue")
        awaitText("Review expense")
        assertTrue(runBlocking { repository.records.first().isEmpty() })
        click("Save Expense")
        awaitText("Rs. -251.25")

        val record = runBlocking { repository.records.first().single() }
        assertEquals(25125L, record.amountMinor)
        assertEquals("Verified cafe", record.note)
        assertEquals("preset:food", record.categoryId)
        assertEquals(LocalDate.of(2025, 3, 15).toEpochDay(), record.date)
        assertEquals(EntrySource.Receipt, record.source)
        assertTrue(galleryFile.exists())
        assertNull(model.receipts.state.value.preview)
    }

    @Test
    fun cancelledSourcesAndAccessDenialLeaveAnEmptyDraftAndNoTempFiles() {
        openScanner()
        click("Gallery")
        awaitText("No new photo was selected.")
        cameraMode = CameraMode.Cancel
        compose.onNodeWithContentDescription("Take receipt photo").performScrollTo().performClick()
        awaitText("No new photo was selected.")
        assertTrue(folder.listFiles().orEmpty().none { it.name.startsWith("receipt-") })
        cameraMode = CameraMode.Deny
        compose.onNodeWithContentDescription("Take receipt photo").performScrollTo().performClick()
        awaitText("The camera or photo app denied access.", substring = true)
        assertTrue(folder.listFiles().orEmpty().none { it.name.startsWith("receipt-") })
        assertTrue(runBlocking { repository.records.first().isEmpty() })
        click("Enter amount manually")
        compose.onNodeWithText("Amount · LKR").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Choose receipt date").performScrollTo().assertIsDisplayed()

        val permissions = application.packageManager.getPackageInfo(application.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse(permissions.any { it in setOf("android.permission.CAMERA", "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE", "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.READ_MEDIA_IMAGES") })
    }

    private fun openScanner() {
        awaitText("No balance yet")
        click("Add Expense")
        click("Scan")
        awaitText("Scan Expense")
    }

    private fun awaitPreview() {
        compose.waitUntil(8_000) {
            compose.onAllNodesWithContentDescription("Receipt image preview").fetchSemanticsNodes().size == 1
        }
    }

    private fun click(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun awaitText(text: String, timeout: Long = 10_000, substring: Boolean = false) {
        compose.waitUntil(timeout) { compose.onAllNodesWithText(text, substring).fetchSemanticsNodes().size == 1 }
    }

    private fun syntheticReceipt(): Bitmap = Bitmap.createBitmap(1000, 850, Bitmap.Config.ARGB_8888).also { bitmap ->
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 44f
            typeface = Typeface.MONOSPACE
        }
        listOf("SAMPLE CAFE", "DATE: 2025-03-15", "Lunch          200.00", "SubTotal       200.00",
            "VAT             50.00", "GRAND TOTAL LKR 250.00", "CASH PAID      500.00", "CHANGE         250.00")
            .forEachIndexed { index, line -> canvas.drawText(line, 70f, 100f + 75f * index, paint) }
    }
}
