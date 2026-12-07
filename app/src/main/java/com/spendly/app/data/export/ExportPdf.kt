package com.spendly.app.data.export

import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.spendly.app.R
import com.spendly.app.domain.export.ExportReport
import java.io.OutputStream

private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val SIDE = 42
private const val WIDTH = PAGE_WIDTH - 2 * SIDE
private const val BOTTOM = 783
private const val INK = 0xFF18353D.toInt()

internal fun exportPdf(report: ExportReport, l: ExportLabels, notes: Boolean, output: OutputStream, active: () -> Unit) {
    val document = PdfDocument()
    try {
        val pages = ReportPages(document, report, l)
        try {
            try {
                reportTables(report, l, notes).forEach { pages.table(it, active) }
            } finally {
                pages.finish()
            }
            active()
            document.writeTo(output)
        } finally {
            pages.dispose()
        }
    } finally { document.close() }
}

private class ReportPages(
    private val document: PdfDocument, private val report: ExportReport, private val labels: ExportLabels
) {
    private val font = ResourcesCompat.getFont(labels.context, when (labels.locale.language) {
        "si" -> R.font.abhaya_regular
        "ta" -> R.font.noto_sans_tamil
        else -> R.font.inter_regular
    }) ?: Typeface.DEFAULT
    private val bold = Typeface.create(font, Typeface.BOLD)
    private val logo = BitmapFactory.decodeResource(labels.context.resources, R.drawable.spendly_lockup)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var page: PdfDocument.Page? = null
    private var number = 0
    private var y = 0
    private val canvas: Canvas get() = checkNotNull(page).canvas

    private fun layout(text: String, width: Int, size: Float, strong: Boolean = false): StaticLayout {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK
            textSize = size
            typeface = if (strong) bold else font
            textLocale = labels.locale
        }
        val normalized = text.replace(Regex("[\r\n\t]+"), " ")
        return StaticLayout.Builder.obtain(normalized, 0, normalized.length, p, width.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(true)
            .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
            .build()
    }

    private fun place(layout: StaticLayout, x: Int, top: Int) {
        val saved = canvas.save()
        canvas.translate(x.toFloat(), top.toFloat())
        layout.draw(canvas)
        canvas.restoreToCount(saved)
    }

    private fun start() {
        finishPage()
        page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, ++number).create())
        if (logo != null) {
            val width = 96f
            val height = width * logo.height / logo.width
            canvas.drawBitmap(logo, null, RectF(SIDE.toFloat(), 30f, SIDE + width, 30f + height), paint)
        }
        val x = SIDE + 110
        val title = layout(labels.reportTitle(report), WIDTH - 110, 19f, true)
        place(title, x, 36)
        val range = layout(labels.range(report), WIDTH - 110, 11f)
        place(range, x, 41 + title.height)
        y = maxOf(118, 53 + title.height + range.height)
        paint.color = 0xFF5DE0E6.toInt()
        canvas.drawRect(SIDE.toFloat(), y.toFloat(), (PAGE_WIDTH - SIDE).toFloat(), (y + 2).toFloat(), paint)
        y += 13
    }

    private fun finishPage() {
        val current = page ?: return
        val footer = labels.context.getString(R.string.export_generated,
            labels.date(report.date), number)
        place(layout(footer, WIDTH, 9f), SIDE, 801)
        document.finishPage(current)
        page = null
    }

    fun finish() = finishPage()
    fun dispose() { logo?.recycle() }

    fun table(table: PdfTable, active: () -> Unit) {
        active()
        if (page == null) start()
        val count = table.headings.size
        val widths = List(count) { i ->
            if (count == 6 && i == count - 1) WIDTH - (WIDTH / 7) * 5 else WIDTH / if (count == 6) 7 else count
        }
        val headings = table.headings.mapIndexed { i, text -> layout(text, widths[i] - 14, 10f, true) }
        val titleHeight = layout(table.title, WIDTH, 13f, true).height
        val headingHeight = headings.maxOf { it.height }
        if (y + titleHeight + headingHeight + 40 > BOTTOM) start()
        fun header() {
            place(layout(table.title, WIDTH, 13f, true), SIDE, y)
            y += titleHeight + 4
            paint.color = 0xFFDDF4FA.toInt()
            canvas.drawRect(SIDE.toFloat(), y.toFloat(), (SIDE + widths.sum()).toFloat(),
                (y + headingHeight + 10).toFloat(), paint)
            var x = SIDE
            headings.forEachIndexed { i, cell ->
                place(cell, x + 7, y + 5)
                x += widths[i]
            }
            y += headingHeight + 10
        }
        header()
        val entries = table.rows.iterator()
        if (!entries.hasNext()) {
            val empty = layout(labels.text(R.string.export_empty), WIDTH - 14, 10f)
            place(empty, SIDE + 7, y + 6)
            y += empty.height + 12
        }
        while (entries.hasNext()) {
            active()
            val cells = entries.next().mapIndexed { i, text -> layout(text, widths[i] - 14, 10f) }
            val height = cells.maxOf { it.height }
            if (y + height + 10 > BOTTOM && height < 500) { start(); header() }
            var offset = 0
            while (offset < height) {
                if (BOTTOM - y < 32) { start(); header() }
                val available = BOTTOM - y - 10
                // Move the cut above every line that would otherwise straddle the page edge.
                var cut = minOf(height, offset + available)
                if (cut < height) {
                    var previous: Int
                    do {
                        previous = cut
                        for (cell in cells) {
                            if (cut < cell.height) {
                                val line = cell.getLineForVertical(cut)
                                val lineTop = cell.getLineTop(line)
                                if (lineTop in (offset + 1) until cut) cut = lineTop
                            }
                        }
                    } while (cut != previous)
                }
                val visible = cut - offset
                var x = SIDE
                for ((i, cell) in cells.withIndex()) {
                    val saved = canvas.save()
                    canvas.clipRect(x.toFloat(), (y + 5).toFloat(), (x + widths[i]).toFloat(), (y + 5 + visible).toFloat())
                    place(cell, x + 7, y + 5 - offset)
                    canvas.restoreToCount(saved)
                    x += widths[i]
                }
                offset = cut
                y += visible + 10
                paint.color = 0xFFD3DEE1.toInt()
                canvas.drawLine(SIDE.toFloat(), y.toFloat(), (SIDE + widths.sum()).toFloat(), y.toFloat(), paint)
                if (offset < height) { start(); header() }
            }
        }
        y += 14
    }
}
