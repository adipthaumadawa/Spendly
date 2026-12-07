package com.spendly.app.ui.screens.export

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.spendly.app.data.export.removeUnfinishedExport
import com.spendly.app.data.export.isExportDocument
import com.spendly.app.domain.export.ExportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal data class ChosenExport(val uri: Uri, val format: ExportFormat)

internal class ExportDestination(private val discard: (Uri) -> Unit) {
    var pending by mutableStateOf<ChosenExport?>(null)
        private set
    private var requested by mutableStateOf<ExportFormat?>(null)
    val waiting get() = requested != null
    lateinit var launch: (Intent) -> Unit

    fun choose(format: ExportFormat, name: String) {
        if (waiting) return
        clear()
        requested = format
        try {
            launch(Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(format.mime)
                .putExtra(Intent.EXTRA_TITLE, name))
        } catch (error: RuntimeException) {
            requested = null
            throw error
        }
    }

    fun received(uri: Uri?) {
        val format = requested
        requested = null
        if (format != null && uri?.scheme == "content") pending = ChosenExport(uri, format)
    }

    fun take(): ChosenExport? = pending.also { pending = null }

    fun clear() {
        take()?.let { discard(it.uri) }
        requested = null
    }
}

internal val LocalExportDestination = staticCompositionLocalOf<ExportDestination?> { null }
internal val LocalExportAccess = staticCompositionLocalOf<() -> Boolean> { { false } }

/** Installed above the authentication gate. A picker result selects a URI but cannot write a report. */
@Composable
internal fun rememberExportDestination(): ExportDestination {
    val context: Context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val destination = remember(context, scope) {
        ExportDestination { uri -> scope.launch(Dispatchers.IO) { removeUnfinishedExport(context, uri) } }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { response ->
        destination.received(response.data?.data?.takeIf { response.resultCode == Activity.RESULT_OK &&
            isExportDocument(context, it) })
    }
    SideEffect { destination.launch = { picker.launch(it) } }
    return destination
}
