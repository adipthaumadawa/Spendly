package com.spendly.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import com.spendly.app.data.export.*
import com.spendly.app.domain.export.*
import com.spendly.app.domain.ledger.*
import java.io.File
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ReportExportFilesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val today = LocalDate.of(2026, 4, 5)
    private val query = ExportQuery(ExportKind.Calendar, ReportPeriod.Daily, today)

    @Test
    fun exportCopyStopsBeforeWritingAnotherChunkWhenAccessEnds() = runBlocking {
        val input = java.io.ByteArrayInputStream(ByteArray(70_000) { 42 })
        val output = java.io.ByteArrayOutputStream()
        var checks = 0
        val failure = runCatching {
            copyAuthorizedReport(input, output) {
                if (++checks == 2) throw kotlinx.coroutines.CancellationException("Synthetic lock")
            }
        }.exceptionOrNull()
        assertTrue(failure is kotlinx.coroutines.CancellationException)
        assertEquals(2, checks)
        assertArrayEquals(ByteArray(32 * 1024) { 42 }, output.toByteArray())
    }

    @Test
    fun brandedPdfPaginatesAndRendersSinhalaAndTamilText() = runBlocking {
        for ((language, sample) in listOf("si" to "කෑම", "ta" to "உணவு")) {
            val localized = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(language))
            })
            val report = report(List(129) { sample + " ROW" + it })
            val file = generateExport(context, report, ExportLabels(localized, emptyList()), ExportFormat.Pdf, true) {}
            try {
                assertEquals("%PDF", file.inputStream().use { String(ByteArray(4).also(it::read), Charsets.US_ASCII) })
                PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
                    assertTrue(pdf.pageCount >= 4)
                    pdf.openPage(0).use { page ->
                        val image = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                        try {
                            image.eraseColor(android.graphics.Color.WHITE)
                            page.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            assertTrue((40..520 step 2).any { x ->
                                (40..100 step 2).any { y -> image.getPixel(x, y) != android.graphics.Color.WHITE }
                            })
                            if (Build.VERSION.SDK_INT >= 35) {
                                val ranges = if (language == "si") '\u0d80'..'\u0dff' else '\u0b80'..'\u0bff'
                                assertTrue(page.textContents.any { item -> item.text.any { it in ranges } })
                            }
                        } finally { image.recycle() }
                    }
                    val differentLastRow = report(List(129) {
                        if (it == 128) (if (language == "si") "ගමන්" else "பயணம்") + " FINAL" else sample + " ROW" + it
                    })
                    val comparison = generateExport(context, differentLastRow, ExportLabels(localized, emptyList()),
                        ExportFormat.Pdf, true) {}
                    try {
                        PdfRenderer(ParcelFileDescriptor.open(comparison, ParcelFileDescriptor.MODE_READ_ONLY)).use { other ->
                            assertEquals(pdf.pageCount, other.pageCount)
                            pdf.openPage(pdf.pageCount - 1).use { finalPage ->
                                other.openPage(other.pageCount - 1).use { changed ->
                                    assertTrue("Final $language row must change pixels in the notes column",
                                        pageDiffers(finalPage, changed, 410..550, 140..775))
                                }
                            }
                            pdf.openPage(0).use { first ->
                                other.openPage(other.pageCount - 1).use { last ->
                                    assertTrue("Page numbers must alter the footer", pageDiffers(first, last, 40..550, 795..825))
                                }
                            }
                        }
                    } finally { comparison.delete() }
                }
            } finally { file.delete() }
        }
    }

    @Test
    fun emptyPdfAndCsvSharingUsePrivateCacheAndReadOnlyGrant() = runBlocking {
        val labels = ExportLabels(context, emptyList())
        val pdf = generateExport(context, report(emptyList()), labels, ExportFormat.Pdf, false) {}
        val csv = generateExport(context, report(listOf("=2+2")), labels, ExportFormat.Csv, false) {}
        val withNotes = generateExport(context, report(listOf("=2+2")), labels, ExportFormat.Csv, true) {}
        try {
            PdfRenderer(ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY)).use {
                assertEquals(1, it.pageCount)
            }
            val intent = exportShareIntent(context, csv, ExportFormat.Csv)
            val uri = intent.clipData!!.getItemAt(0).uri
            val provider = context.packageManager.resolveContentProvider(checkNotNull(uri.authority), 0)!!
            assertEquals(Intent.ACTION_SEND, intent.action)
            assertEquals("text/csv", intent.type)
            assertEquals("content", uri.scheme)
            assertFalse(provider.exported)
            assertTrue(provider.grantUriPermissions)
            assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
            assertEquals(0, intent.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            val content = context.contentResolver.openInputStream(uri)!!.bufferedReader(Charsets.UTF_8).use { it.readText() }
            assertTrue(content.startsWith("\uFEFF"))
            assertTrue(content.contains("2026-04-05"))
            assertTrue(content.contains("12.34"))
            assertFalse(content.contains("=2+2"))
            assertTrue(withNotes.readText().contains("\"'=2+2\""))
            val outside = File.createTempFile("not-exported-", ".csv", context.cacheDir)
            try { assertTrue(runCatching { exportShareUri(context, outside) }.isFailure) }
            finally { outside.delete() }
            csv.setLastModified(1)
            pruneExportCache(context)
            assertFalse(csv.exists())
        } finally {
            pdf.delete()
            csv.delete()
            withNotes.delete()
        }
    }

    @Test
    fun populatedCsvFileContainsSyntheticRowsExactAmountsAndOptionalFormulaSafeNotes() = runBlocking {
        val records = listOf(
            LedgerRecord("synthetic-expense", TransactionKind.Expense, 12_525, today.toEpochDay(),
                "preset:food", null, "Synthetic lunch", PaymentMethod.Cash, EntrySource.Keypad, 1, 1),
            LedgerRecord("synthetic-income", TransactionKind.Income, 30_000, today.toEpochDay(),
                null, IncomeSource.Salary, "Synthetic salary", null, EntrySource.Keypad, 2, 2),
            LedgerRecord("synthetic-formula-note", TransactionKind.Expense, 500, today.toEpochDay(),
                "preset:food", null, "\t=2+2", PaymentMethod.Cash, EntrySource.Keypad, 3, 3)
        )
        val report = prepareExport(query, today, records, PlanningContent(loaded = true))!!
        assertEquals(java.math.BigInteger("13025"), report.totals!!.expenses)
        assertEquals(java.math.BigInteger("30000"), report.totals.income)
        assertEquals(3, report.ledgerRows.size)
        val localized = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
            setLocale(Locale.ENGLISH)
        })
        val labels = ExportLabels(localized, emptyList())
        val included = generateExport(context, report, labels, ExportFormat.Csv, true) {}
        val excluded = generateExport(context, report, labels, ExportFormat.Csv, false) {}
        try {
            val withNotes = included.readBytes().toString(Charsets.UTF_8)
            val withoutNotes = excluded.readBytes().toString(Charsets.UTF_8)
            assertTrue(withNotes.startsWith("\uFEFF"))
            assertTrue(withNotes.contains("Synthetic lunch"))
            assertTrue(withNotes.contains("Synthetic salary"))
            assertTrue(withNotes.contains(",125.25,"))
            assertTrue(withNotes.contains(",300.00,"))
            assertTrue(withNotes.contains(",5.00,"))
            assertTrue(withNotes.contains("\"'\t=2+2\""))
            assertFalse(withoutNotes.contains("Synthetic lunch"))
            assertFalse(withoutNotes.contains("=2+2"))
            assertEquals(4, withNotes.split("\r\n").count { it.isNotEmpty() })
        } finally {
            included.delete()
            excluded.delete()
        }
    }

    @Test
    fun savingsCsvKeepsGoalTotalsOutOfTheTransferAmountColumn() {
        val goal = GoalProgress(SavingsGoal("goal", "Synthetic goal", 10000, null), listOf(
            SavingsTransfer("one", "goal", 2500, today.toEpochDay()),
            SavingsTransfer("two", "goal", -500, today.toEpochDay())
        ))
        val savings = prepareExport(query.copy(kind = ExportKind.Savings), today, emptyList(),
            PlanningContent(goals = listOf(goal), loaded = true))!!
        val localized = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
            setLocale(Locale.ENGLISH)
        })
        val output = java.io.ByteArrayOutputStream()
        exportCsv(savings, ExportLabels(localized, emptyList()), false, output) {}
        val csv = output.toString(Charsets.UTF_8.name())
        assertTrue(csv.contains("\"Goal summary\",\"\",\"Synthetic goal\",\"\",20.00,100.00"))
        assertTrue(csv.contains("\"Savings contribution\",25.00"))
        assertTrue(csv.contains("\"Savings withdrawal\",-5.00"))
    }

    @Test
    fun createDocumentResultOnlyQueuesDestinationUntilExplicitSave() {
        val removed = mutableListOf<android.net.Uri>()
        val state = com.spendly.app.ui.screens.export.ExportDestination(removed::add)
        lateinit var launch: Intent
        state.launch = { launch = it }
        state.choose(ExportFormat.Pdf, "Synthetic.pdf")
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, launch.action)
        assertEquals("application/pdf", launch.type)
        assertEquals(0, launch.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        assertTrue(state.waiting)
        val uri = android.net.Uri.parse("content://test.documents/document/synthetic")
        state.received(uri)
        assertEquals(uri, state.pending?.uri)
        assertTrue(removed.isEmpty())
        assertEquals(uri, state.take()?.uri)
        assertNull(state.pending)
        state.choose(ExportFormat.Csv, "Synthetic.csv")
        state.received(uri)
        state.clear()
        assertEquals(listOf(uri), removed)
    }

    private fun pageDiffers(first: PdfRenderer.Page, second: PdfRenderer.Page, xs: IntRange, ys: IntRange): Boolean {
        val left = Bitmap.createBitmap(first.width, first.height, Bitmap.Config.ARGB_8888)
        val right = Bitmap.createBitmap(second.width, second.height, Bitmap.Config.ARGB_8888)
        return try {
            left.eraseColor(android.graphics.Color.WHITE)
            right.eraseColor(android.graphics.Color.WHITE)
            first.render(left, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            second.render(right, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            ys.any { y -> xs.any { x -> left.getPixel(x, y) != right.getPixel(x, y) } }
        } finally {
            left.recycle()
            right.recycle()
        }
    }

    private fun report(notes: List<String>): ExportReport =
        prepareExport(query, today, notes.mapIndexed { index, note ->
            LedgerRecord("example-$index", TransactionKind.Expense, 1234, today.toEpochDay(), "preset:food",
                null, note, PaymentMethod.Cash, EntrySource.Keypad, 0, 0)
        }, PlanningContent(loaded = true))!!
}
