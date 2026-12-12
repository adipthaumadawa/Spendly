package com.spendly.app.ui.screens.entry

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendly.app.R
import com.spendly.app.data.receipt.ReceiptScanError
import com.spendly.app.data.receipt.ReceiptScanner
import com.spendly.app.domain.ledger.ReceiptTotalIssue
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.ledger.dateLabel
import com.spendly.app.ui.screens.ledger.money
import com.spendly.app.ui.screens.onboarding.ChoiceChip
import java.time.LocalDate

internal class TakeReceiptPicture : ActivityResultContracts.TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent =
        super.createIntent(context, input).apply {
            clipData = ClipData.newRawUri("receipt", input)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReceiptScanScreen(
    scanner: ReceiptScanner, today: LocalDate, back: () -> Unit, review: () -> Unit, manual: () -> Unit
) {
    val state by scanner.state.collectAsStateWithLifecycle()
    val camera = rememberLauncherForActivityResult(TakeReceiptPicture(), scanner::cameraResult)
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia(), scanner::galleryResult)
    var showText by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.recognizedText) { showText = false }
    val ready = !state.busy && !state.waitingForSource
    SpendlyScreen {
        EntryHeading(stringResource(R.string.receipt_scan_title), back)
        Text(stringResource(R.string.receipt_scan_intro))
        Text(stringResource(R.string.receipt_script_support), style = MaterialTheme.typography.bodySmall)
        Surface(Modifier.fillMaxWidth().height(310.dp), shape = MaterialTheme.shapes.large, color = Color(0xFF18353D)) {
            Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                val bitmap = state.preview
                if (bitmap == null) Image(painterResource(R.drawable.receipt_guide), null, Modifier.size(160.dp, 210.dp))
                else Image(bitmap.asImageBitmap(), stringResource(R.string.receipt_preview),
                    Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
        }
        val cameraLabel = stringResource(if (state.preview == null) R.string.receipt_camera else R.string.receipt_retake)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(onClick = {
                val uri = scanner.prepareCamera() ?: return@Surface
                try {
                    camera.launch(uri)
                } catch (_: ActivityNotFoundException) {
                    scanner.sourceFailed(ReceiptScanError.CameraUnavailable)
                } catch (_: SecurityException) {
                    scanner.sourceFailed(ReceiptScanError.Access)
                }
            }, enabled = ready, modifier = Modifier.size(64.dp).semantics { role = Role.Button }, color = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary, shape = CircleShape) {
                Box(contentAlignment = Alignment.Center) {
                    Image(painterResource(R.drawable.receipt_camera), cameraLabel, Modifier.size(32.dp))
                }
            }
            if (state.preview != null) {
                TextButton(scanner::rotate, enabled = ready, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.receipt_rotate), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Surface(onClick = {
            if (scanner.prepareGallery()) {
                try {
                    gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } catch (_: ActivityNotFoundException) {
                    scanner.sourceFailed(ReceiptScanError.GalleryUnavailable)
                } catch (_: SecurityException) {
                    scanner.sourceFailed(ReceiptScanError.Access)
                }
            }
        }, enabled = ready, modifier = Modifier.fillMaxWidth().semantics { role = Role.Button }, shape = MaterialTheme.shapes.medium) {
            Box(Modifier.heightIn(min = 52.dp).padding(12.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(if (state.preview == null) R.string.receipt_gallery else R.string.receipt_replace))
            }
        }
        state.error?.let { error ->
            Text(stringResource(when (error) {
                ReceiptScanError.Cancelled -> R.string.receipt_cancelled
                ReceiptScanError.Access -> R.string.receipt_access_error
                ReceiptScanError.CameraUnavailable -> R.string.receipt_camera_unavailable
                ReceiptScanError.GalleryUnavailable -> R.string.receipt_gallery_unavailable
                ReceiptScanError.Image -> R.string.receipt_image_error
                ReceiptScanError.TooLarge -> R.string.receipt_too_large
                ReceiptScanError.Unreadable -> R.string.receipt_unreadable
                ReceiptScanError.Ocr -> R.string.receipt_ocr_error
            }), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
        }
        if (state.busy) {
            SpendlyLoading()
            Text(stringResource(R.string.receipt_processing), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        if (state.preview != null && state.result == null) {
            SpendlyPrimaryButton(stringResource(R.string.receipt_read), { scanner.recognize(today) },
                Modifier.fillMaxWidth(), enabled = ready, minHeight = 52.dp)
        }
        state.result?.let { result ->
            SpendlyCard {
                SectionHeading(stringResource(R.string.receipt_details))
                result.merchant?.let { Text(stringResource(R.string.receipt_merchant_value, it)) }
                result.date?.let { Text(stringResource(R.string.receipt_date_value, dateLabel(it.toEpochDay(), today))) }
                if (result.date == null) Text(stringResource(R.string.receipt_choose_date_in_review))
                val issue = result.totalIssue
                if (issue != null) {
                    Text(stringResource(when (issue) {
                        ReceiptTotalIssue.Missing -> R.string.receipt_missing_total
                        ReceiptTotalIssue.Invalid -> R.string.receipt_invalid_total
                        ReceiptTotalIssue.Ambiguous -> R.string.receipt_ambiguous_total
                        ReceiptTotalIssue.Currency -> R.string.receipt_currency
                    }), color = MaterialTheme.colorScheme.error)
                }
                if (issue == null) state.chosenTotal?.let {
                    Text(stringResource(R.string.receipt_total_value, money(it)))
                } else if (issue == ReceiptTotalIssue.Ambiguous) {
                    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        result.totals.forEach { amount ->
                            ChoiceChip(money(amount), amount == state.chosenTotal,
                                { scanner.chooseTotal(amount) }, enabled = ready)
                        }
                    }
                }
                TextButton({ showText = !showText }) {
                    Text(stringResource(if (showText) R.string.receipt_hide_text else R.string.receipt_show_text),
                        color = MaterialTheme.colorScheme.onSurface)
                }
                if (showText) Text(state.recognizedText)
            }
            if (state.chosenTotal != null) {
                SpendlyPrimaryButton(stringResource(R.string.receipt_review), review, Modifier.fillMaxWidth(),
                    enabled = ready, minHeight = 52.dp)
            }
        }
        val manualLabel = stringResource(R.string.receipt_manual)
        if (state.preview == null) {
            SpendlyPrimaryButton(manualLabel, manual, Modifier.fillMaxWidth(), enabled = ready, minHeight = 52.dp)
        } else {
            OutlinedButton(manual, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = ready) {
                Text(manualLabel, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
