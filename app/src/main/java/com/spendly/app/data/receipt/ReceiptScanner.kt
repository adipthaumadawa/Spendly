package com.spendly.app.data.receipt

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.SavedStateHandle
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.spendly.app.domain.ledger.ReceiptInterpretation
import com.spendly.app.domain.ledger.ReceiptOcrLine
import com.spendly.app.domain.ledger.interpretReceipt
import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ReceiptFileProvider : FileProvider()

internal enum class ReceiptScanError { Cancelled, Access, CameraUnavailable, GalleryUnavailable, Image, TooLarge, Unreadable, Ocr }

internal data class ReceiptScanState(
    val preview: Bitmap? = null,
    val waitingForSource: Boolean = false,
    val busy: Boolean = false,
    val recognizedText: String = "",
    val result: ReceiptInterpretation? = null,
    val chosenTotal: Long? = null,
    val error: ReceiptScanError? = null
)

internal class ReceiptScanner(
    private val context: Context,
    private val savedState: SavedStateHandle,
    private val scope: CoroutineScope
) {
    private val folder = File(context.cacheDir, "receipt-camera")
    private val _state = MutableStateFlow(ReceiptScanState(waitingForSource = savedState.get<String>(CAMERA_FILE) != null))
    val state = _state.asStateFlow()
    private var work: Job? = null

    init {
        val current = pendingFile()
        val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        folder.listFiles()?.filter { it != current && it.lastModified() < cutoff }?.forEach(::deleteCameraFile)
    }

    fun prepareCamera(): Uri? {
        if (_state.value.busy || _state.value.waitingForSource) return null
        return try {
            folder.mkdirs()
            val file = File.createTempFile("receipt-", ".jpg", folder)
            savedState[CAMERA_FILE] = file.name
            val uri = cameraUri(file)
            _state.value = _state.value.copy(waitingForSource = true, error = null)
            uri
        } catch (_: IOException) {
            sourceFailed(ReceiptScanError.Image)
            null
        } catch (_: SecurityException) {
            sourceFailed(ReceiptScanError.Access)
            null
        } catch (_: IllegalArgumentException) {
            sourceFailed(ReceiptScanError.CameraUnavailable)
            null
        }
    }

    fun cameraResult(saved: Boolean) {
        val file = pendingFile()
        savedState.remove<String>(CAMERA_FILE)
        if (!saved || file == null) {
            file?.let(::deleteCameraFile)
            _state.value = _state.value.copy(waitingForSource = false,
                error = if (saved) ReceiptScanError.Image else ReceiptScanError.Cancelled)
            return
        }
        load(cameraUri(file), file)
    }

    fun prepareGallery(): Boolean {
        if (_state.value.busy || _state.value.waitingForSource) return false
        _state.value = _state.value.copy(waitingForSource = true, error = null)
        return true
    }

    fun galleryResult(uri: Uri?) {
        if (uri == null) _state.value = _state.value.copy(waitingForSource = false, error = ReceiptScanError.Cancelled)
        else load(uri)
    }

    fun sourceFailed(error: ReceiptScanError) {
        pendingFile()?.let(::deleteCameraFile)
        savedState.remove<String>(CAMERA_FILE)
        _state.value = _state.value.copy(waitingForSource = false, error = error)
    }

    private fun load(uri: Uri, cameraFile: File? = null) {
        val previous = _state.value
        _state.value = previous.copy(waitingForSource = false, busy = true, error = null)
        work = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                val bitmap = withContext(Dispatchers.IO) { decodeReceiptImage(context.contentResolver, uri) }
                _state.value = ReceiptScanState(preview = bitmap)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.value = previous.copy(waitingForSource = false, busy = false, error = when (error) {
                    is ReceiptImageTooLarge -> ReceiptScanError.TooLarge
                    is SecurityException -> ReceiptScanError.Access
                    else -> ReceiptScanError.Image
                })
            } catch (_: OutOfMemoryError) {
                _state.value = previous.copy(waitingForSource = false, busy = false, error = ReceiptScanError.TooLarge)
            } finally {
                cameraFile?.let(::deleteCameraFile)
            }
        }
    }

    fun rotate() {
        val previous = _state.value
        if (previous.busy || previous.waitingForSource) return
        val bitmap = previous.preview ?: return
        _state.value = previous.copy(busy = true)
        work = scope.launch {
            try {
                _state.value = ReceiptScanState(preview = withContext(Dispatchers.Default) { rotateReceiptImage(bitmap) })
            } catch (_: OutOfMemoryError) {
                _state.value = previous.copy(error = ReceiptScanError.TooLarge)
            }
        }
    }

    fun recognize(today: LocalDate) {
        val previous = _state.value
        if (previous.busy || previous.waitingForSource) return
        val bitmap = previous.preview ?: return
        _state.value = ReceiptScanState(preview = bitmap, busy = true)
        work = scope.launch {
            try {
                val recognized = withContext(Dispatchers.Default) { recognizeReceiptText(bitmap) }
                if (recognized.text.isBlank()) {
                    _state.value = ReceiptScanState(preview = bitmap, error = ReceiptScanError.Unreadable)
                } else {
                    val result = interpretReceipt(recognized.text, today, recognized.lines)
                    _state.value = ReceiptScanState(preview = bitmap, recognizedText = recognized.text, result = result,
                        chosenTotal = result.totals.singleOrNull().takeIf { result.totalIssue == null })
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.value = ReceiptScanState(preview = bitmap, error = ReceiptScanError.Ocr)
            } catch (_: OutOfMemoryError) {
                _state.value = ReceiptScanState(preview = bitmap, error = ReceiptScanError.TooLarge)
            }
        }
    }

    fun chooseTotal(total: Long) {
        val current = _state.value
        if (!current.busy && total in current.result?.totals.orEmpty()) {
            _state.value = current.copy(chosenTotal = total)
        }
    }

    fun clear() {
        work?.cancel()
        pendingFile()?.let(::deleteCameraFile)
        savedState.remove<String>(CAMERA_FILE)
        _state.value = ReceiptScanState()
    }

    private fun pendingFile(): File? = savedState.get<String>(CAMERA_FILE)
        ?.takeIf { it.matches(Regex("receipt-[a-zA-Z0-9-]+\\.jpg")) }?.let { File(folder, it) }

    private fun cameraUri(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.receipt-camera", file)

    private fun deleteCameraFile(file: File) {
        try {
            context.revokeUriPermission(cameraUri(file),
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        } catch (_: IllegalArgumentException) {
            // The file can still be removed if its provider is unavailable.
        } catch (_: SecurityException) {
            // The grant may already have been revoked.
        } finally {
            file.delete()
        }
    }

    private companion object {
        const val CAMERA_FILE = "receipt_camera_file"
    }
}

private data class RecognizedReceiptText(val text: String, val lines: List<ReceiptOcrLine>)

private suspend fun recognizeReceiptText(bitmap: Bitmap): RecognizedReceiptText = suspendCancellableCoroutine { continuation ->
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    try {
        recognizer.process(InputImage.fromBitmap(bitmap, 0)).addOnCompleteListener { task ->
            try {
                if (task.isSuccessful) {
                    val result = task.result
                    val lines = result.textBlocks.flatMap { block ->
                        block.lines.map { line ->
                            val bounds = line.boundingBox
                            if (bounds == null) ReceiptOcrLine(line.text)
                            else ReceiptOcrLine(line.text, bounds.left, bounds.top, bounds.right, bounds.bottom)
                        }
                    }
                    continuation.resume(RecognizedReceiptText(result.text, lines))
                }
                else continuation.resumeWithException(task.exception ?: IOException("Receipt recognition failed"))
            } finally {
                recognizer.close()
            }
        }
    } catch (error: Exception) {
        recognizer.close()
        continuation.resumeWithException(error)
    }
}
