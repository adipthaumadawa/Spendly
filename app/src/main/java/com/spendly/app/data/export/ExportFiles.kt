package com.spendly.app.data.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import com.spendly.app.domain.export.ExportFormat
import com.spendly.app.domain.export.ExportReport
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class ExportFileProvider : FileProvider()

private const val EXPORT_CACHE = "report-exports"
private const val EXPORT_PREFIX = "Spendly-"
private const val SHARE_AGE = 24 * 60 * 60 * 1000L

internal fun exportFilename(report: ExportReport, format: ExportFormat): String =
    "Spendly-${report.query.kind.name.lowercase()}-${report.date}.${format.extension}"

internal fun exportCache(context: Context): File = File(context.cacheDir, EXPORT_CACHE)

internal fun pruneExportCache(context: Context, now: Long = System.currentTimeMillis()) {
    exportCache(context).listFiles()?.filter { it.name.startsWith(EXPORT_PREFIX) && now - it.lastModified() >= SHARE_AGE }
        ?.forEach { file ->
            runCatching {
                context.revokeUriPermission(exportShareUri(context, file), Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            file.delete()
        }
}

internal suspend fun generateExport(
    context: Context, report: ExportReport, labels: ExportLabels, format: ExportFormat, notes: Boolean,
    register: (File) -> Unit
): File {
    val job = currentCoroutineContext()
    job.ensureActive()
    pruneExportCache(context)
    val folder = exportCache(context)
    folder.mkdirs()
    val file = File.createTempFile(EXPORT_PREFIX + report.date + "-", ".${format.extension}", folder)
    register(file)
    try {
        file.outputStream().buffered().use { output ->
            when (format) {
                ExportFormat.Pdf -> exportPdf(report, labels, notes, output) { job.ensureActive() }
                ExportFormat.Csv -> exportCsv(report, labels, notes, output) { job.ensureActive() }
            }
        }
        job.ensureActive()
        return file
    } catch (error: Throwable) {
        file.delete()
        throw error
    }
}

internal fun exportShareUri(context: Context, file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.report-exports", file)

internal fun exportShareIntent(context: Context, file: File, format: ExportFormat): Intent {
    val uri = exportShareUri(context, file)
    return Intent(Intent.ACTION_SEND).setType(format.mime)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .apply { clipData = ClipData.newUri(context.contentResolver, file.name, uri) }
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}

internal suspend fun writeExportDestination(
    context: Context, file: File, uri: Uri, authorize: suspend () -> Unit
) {
    require(isExportDocument(context, uri))
    authorize()
    context.contentResolver.openOutputStream(uri, "w")?.use { output ->
        file.inputStream().buffered().use { input -> copyAuthorizedReport(input, output, authorize) }
    } ?: throw IOException("Document provider returned no output stream")
}

internal suspend fun copyAuthorizedReport(input: InputStream, output: OutputStream, authorize: suspend () -> Unit) {
    val job = currentCoroutineContext()
    val buffer = ByteArray(32 * 1024)
    while (true) {
        job.ensureActive()
        val count = input.read(buffer)
        authorize()
        job.ensureActive()
        if (count < 0) break
        output.write(buffer, 0, count)
    }
}

internal fun isExportDocument(context: Context, uri: Uri): Boolean =
    uri.scheme == "content" && uri.authority?.startsWith(context.packageName) == false &&
        DocumentsContract.isDocumentUri(context, uri)

internal fun removeUnfinishedExport(context: Context, uri: Uri) {
    if (!isExportDocument(context, uri)) return
    runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
}
