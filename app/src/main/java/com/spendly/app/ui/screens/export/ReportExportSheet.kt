package com.spendly.app.ui.screens.export

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.spendly.app.R
import com.spendly.app.data.export.*
import com.spendly.app.domain.export.*
import com.spendly.app.domain.ledger.*
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.ledger.LedgerContent
import com.spendly.app.ui.screens.ledger.LedgerDatePicker
import com.spendly.app.ui.screens.onboarding.ChoiceChip
import com.spendly.app.ui.screens.onboarding.PreferenceSwitch
import com.spendly.app.ui.screens.reports.title
import com.spendly.app.ui.screens.security.LocalAppSecurity
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ReportExportSheet(
    initial: ExportKind, current: ReportSelection?, initialBudget: BudgetPeriod,
    ledger: LedgerContent, plans: PlanningContent, hidden: Boolean, close: () -> Unit
) {
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.export_share)
    val picker = LocalExportDestination.current
    val access = LocalExportAccess.current
    val security = LocalAppSecurity.current
    val labels = remember(context, ledger.categories) { ExportLabels(context, ledger.categories) }
    val scope = rememberCoroutineScope()
    var kind by rememberSaveable { mutableStateOf(initial) }
    var format by rememberSaveable { mutableStateOf(ExportFormat.Pdf) }
    var period by rememberSaveable {
        mutableStateOf(if (initial == ExportKind.Budget) {
            if (initialBudget == BudgetPeriod.Weekly) ReportPeriod.Weekly else ReportPeriod.Monthly
        } else current?.period ?: ReportPeriod.Monthly)
    }
    var anchor by rememberSaveable { mutableLongStateOf(current?.day ?: ledger.day.toEpochDay()) }
    var end by rememberSaveable { mutableLongStateOf(ledger.day.toEpochDay()) }
    var category by rememberSaveable { mutableStateOf(current?.categoryId ?: ledger.categories.firstOrNull()?.id) }
    var notes by rememberSaveable { mutableStateOf(false) }
    var pickingDate by remember { mutableStateOf<Int?>(null) }
    var kindMenu by remember { mutableStateOf(false) }
    var categoryMenu by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }
    val query = ExportQuery(kind, period, LocalDate.ofEpochDay(anchor), LocalDate.ofEpochDay(end), category)
    val loaded = ledger.loaded && !ledger.readError
    val preview by key(query, ledger, plans, hidden) {
        produceState<ExportReport?>(null) {
            if (!hidden && loaded) {
                value = withContext(Dispatchers.Default) { prepareExport(query, ledger.day, ledger.records, plans) }
            }
        }
    }
    val report = preview?.takeIf { it.query == query }
    val ready = report != null && !hidden && !busy && picker?.waiting != true

    fun endSheet() {
        picker?.clear()
        close()
    }

    fun output(report: ExportReport, share: Boolean) {
        if (!access() || busy || hidden || report.query != query) return
        val destination = if (share) null else picker?.take()
        if (!share && destination == null) return
        busy = true
        message = null
        val selected = format
        scope.launch {
            var temp: File? = null
            var keep = false
            var completed = false
            try {
                val file = withContext(Dispatchers.IO) {
                    generateExport(context, report, labels, selected, notes) { temp = it }
                }
                if (!access()) return@launch
                if (share) {
                    context.startActivity(Intent.createChooser(exportShareIntent(context, file, selected),
                        shareTitle))
                    keep = true
                } else {
                    val chosen = checkNotNull(destination)
                    check(chosen.format == selected)
                    withContext(Dispatchers.IO) {
                        writeExportDestination(context, file, chosen.uri) {
                            withContext(Dispatchers.Main.immediate) {
                                if (!access()) throw CancellationException("Export authorization ended")
                            }
                        }
                    }
                }
                completed = true
                message = if (share) R.string.export_share_opened else R.string.export_saved
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = R.string.export_error
            } finally {
                withContext(NonCancellable + Dispatchers.IO) {
                    if (!keep) temp?.delete()
                    if (!completed) destination?.let { removeUnfinishedExport(context, it.uri) }
                }
                busy = false
            }
        }
    }

    ModalBottomSheet(onDismissRequest = { if (!busy) endSheet() },
        containerColor = MaterialTheme.colorScheme.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        properties = ModalBottomSheetProperties(securePolicy = SecureFlagPolicy.SecureOn)) {
        Column(Modifier.fillMaxWidth().pointerInput(security) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                security?.touch()
            }
        }.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionHeading(stringResource(R.string.export_title))
            if (hidden) {
                Text(stringResource(R.string.export_hidden))
                TextButton(::endSheet) { Text(stringResource(R.string.cancel_setup), color = MaterialTheme.colorScheme.onSurface) }
                return@Column
            }
            Text(stringResource(R.string.export_help))
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportFormat.entries.forEach { option ->
                    ChoiceChip(option.extension.uppercase(java.util.Locale.ROOT), option == format, {
                        if (format != option) picker?.clear()
                        format = option
                    }, enabled = !busy && picker?.waiting != true)
                }
            }
            Box {
                OutlinedButton({ kindMenu = true }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.export_report_type, stringResource(kind.label(period))),
                        color = MaterialTheme.colorScheme.onSurface)
                }
                DropdownMenu(kindMenu, { kindMenu = false }) {
                    ExportKind.entries.forEach { option ->
                        DropdownMenuItem(text = { Text(stringResource(if (option == ExportKind.Calendar)
                            R.string.export_calendar else option.label(period))) }, onClick = {
                            kindMenu = false
                            kind = option
                            if (option == ExportKind.Budget && period !in listOf(ReportPeriod.Weekly, ReportPeriod.Monthly)) {
                                period = ReportPeriod.Monthly
                            }
                            if (option == ExportKind.Custom) end = ledger.day.toEpochDay()
                        })
                    }
                }
            }
            if (kind == ExportKind.Budget || kind in listOf(ExportKind.Calendar, ExportKind.Category)) {
                val choices = if (kind == ExportKind.Budget) listOf(ReportPeriod.Weekly, ReportPeriod.Monthly)
                    else ReportPeriod.entries
                FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEach { choice ->
                        ChoiceChip(stringResource(choice.title), choice == period, { period = choice }, enabled = !busy)
                    }
                }
            }
            if (kind == ExportKind.Category) Box {
                OutlinedButton({ categoryMenu = true }, enabled = !busy && ledger.categories.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(category?.let(labels::category) ?: stringResource(R.string.export_category), color = MaterialTheme.colorScheme.onSurface)
                }
                DropdownMenu(categoryMenu, { categoryMenu = false }) {
                    ledger.categories.forEach { entry ->
                        DropdownMenuItem(text = { Text(labels.category(entry.id)) },
                            onClick = { category = entry.id; categoryMenu = false })
                    }
                }
            }
            if (kind in listOf(ExportKind.Calendar, ExportKind.Category, ExportKind.Custom)) {
                OutlinedButton({ pickingDate = 0 }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(if (kind == ExportKind.Custom) R.string.export_start_date else R.string.export_report_date,
                        labels.date(anchor)), color = MaterialTheme.colorScheme.onSurface)
                }
                if (kind == ExportKind.Custom) OutlinedButton({ pickingDate = 1 }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.export_end_date, labels.date(end)), color = MaterialTheme.colorScheme.onSurface)
                }
            }
            if (kind != ExportKind.Savings && !busy) PreferenceSwitch(stringResource(R.string.export_include_notes), notes) { notes = it }
            if (report != null) ExportPreview(report, labels, notes)
            else if (ledger.readError || (kind in listOf(ExportKind.Budget, ExportKind.Savings) && plans.readError)) {
                Text(stringResource(R.string.ledger_read_error), color = MaterialTheme.colorScheme.error)
            } else if (kind == ExportKind.Custom && end < anchor) {
                Text(stringResource(R.string.export_invalid_range), color = MaterialTheme.colorScheme.error)
            } else SpendlyLoading()

            Text(stringResource(R.string.export_warning), style = MaterialTheme.typography.bodySmall)
            if (report != null && picker?.pending != null) Text(stringResource(R.string.export_destination_ready))
            message?.let {
                Text(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = if (it == R.string.export_error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            }
            if (busy) {
                SpendlyLoading()
                Text(stringResource(R.string.export_working), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            if (report != null && picker != null) {
                SpendlyPrimaryButton(
                    stringResource(if (picker.pending != null) R.string.export_save else R.string.export_choose),
                    {
                        if (access()) {
                            if (picker.pending != null) output(report, false)
                            else try { picker.choose(format, exportFilename(report, format)) }
                            catch (_: RuntimeException) { message = R.string.export_error }
                        }
                    }, Modifier.fillMaxWidth(), enabled = ready, minHeight = 52.dp)
                OutlinedButton({ if (access()) sharing = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = ready) {
                    Text(stringResource(R.string.export_share), color = MaterialTheme.colorScheme.onSurface)
                }
            }
            TextButton(::endSheet, enabled = !busy) { Text(stringResource(R.string.cancel_setup), color = MaterialTheme.colorScheme.onSurface) }
        }
    }
    pickingDate?.let { field ->
        LedgerDatePicker(if (field == 0) anchor else end, ledger.day, { pickingDate = null }, onSelect = {
            if (field == 0) anchor = it else end = it
        })
    }
    if (sharing && report != null && !hidden) AlertDialog(onDismissRequest = { sharing = false },
        title = { Text(stringResource(R.string.export_share)) }, text = { Text(stringResource(R.string.export_warning)) },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
        confirmButton = {
            TextButton({ sharing = false; output(report, true) }) { Text(stringResource(R.string.export_confirm_share)) }
        }, dismissButton = { TextButton({ sharing = false }) { Text(stringResource(R.string.cancel_setup)) } })
}

@Composable
private fun ExportPreview(report: ExportReport, labels: ExportLabels, notes: Boolean) {
    SpendlyCard {
        SectionHeading(stringResource(R.string.export_preview))
        Text(labels.reportTitle(report), style = MaterialTheme.typography.titleMedium)
        Text(labels.range(report))
        report.totals?.let {
            Text(stringResource(R.string.penny_pair, stringResource(R.string.total_income), labels.amount(it.income)))
            Text(stringResource(R.string.penny_pair, stringResource(R.string.total_spent), labels.amount(it.expenses)))
        }
        if (report.query.kind == ExportKind.Savings) Text(stringResource(R.string.penny_pair,
            stringResource(R.string.export_allocated), labels.amount(report.goals.fold(java.math.BigInteger.ZERO) { a, b -> a + b.saved })))
        if (report.ledgerRows.isEmpty() && report.budgets.isEmpty() && report.goals.isEmpty()) {
            Text(stringResource(R.string.export_empty))
        } else {
            if (report.budgets.isNotEmpty()) {
                Text(stringResource(R.string.export_budget_count, report.budgets.size))
                report.budgets.take(3).forEach {
                    Text(stringResource(R.string.penny_pair, labels.budgetName(it), labels.amount(it.remaining)))
                }
            }
            if (report.goals.isNotEmpty()) {
                Text(stringResource(R.string.export_goal_count, report.goals.size, report.savingsRows))
                report.goals.take(3).forEach {
                    Text(stringResource(R.string.penny_pair, it.goal.name, labels.amount(it.saved)))
                }
            }
            if (report.totals != null) Text(stringResource(R.string.export_transaction_count, report.ledgerRows.size))
            report.ledgerRows.take(3).forEach {
                Text(stringResource(R.string.penny_pair, labels.kind(it), labels.amount(it.amountMinor.minor)))
                if (notes && it.note.isNotBlank()) Text(it.note, maxLines = 2)
            }
        }
    }
}
