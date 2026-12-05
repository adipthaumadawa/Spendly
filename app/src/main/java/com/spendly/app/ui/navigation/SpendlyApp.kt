package com.spendly.app.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendly.app.domain.ledger.*
import kotlinx.coroutines.delay
import com.spendly.app.R
import com.spendly.app.data.preferences.PreferencesState
import com.spendly.app.ui.screens.onboarding.AllowanceScreen
import com.spendly.app.ui.screens.onboarding.CategoryScreen
import com.spendly.app.ui.screens.onboarding.PreferencesViewModel
import com.spendly.app.ui.screens.onboarding.ReminderScreen
import com.spendly.app.ui.screens.profile.ProfileScreen
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.entry.AddMethodScreen
import com.spendly.app.ui.screens.entry.EntryHeading
import com.spendly.app.ui.screens.entry.TransactionForm
import com.spendly.app.ui.screens.ledger.*
import com.spendly.app.ui.screens.reports.*
import java.time.LocalDate
import com.spendly.app.ui.screens.home.HomeScreen
import com.spendly.app.ui.theme.IceTop

private enum class Tab(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    @param:StringRes val empty: Int
) {
    Home(R.string.home, R.drawable.ic_home, R.string.recent_empty),
    Activity(R.string.activity, R.drawable.ic_activity, R.string.recent_empty),
    Goals(R.string.goals, R.drawable.ic_goals, R.string.goals_empty),
    Profile(R.string.profile, R.drawable.ic_profile, R.string.recent_empty)
}

private enum class Destination {
    AddMethod, Form, Review, Detail, Notifications, Allowance, Categories, Reminders,
    ReportFolders, ReportCategories, Report, ReportTransactions, ReportDeferred
}

@Composable
internal fun SpendlyApp(
    ledger: LedgerViewModel,
    preferences: PreferencesState = PreferencesState(),
    model: PreferencesViewModel? = null,
    addRequest: Int = 0,
    onAddHandled: () -> Unit = {}
) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var destination by rememberSaveable { mutableStateOf<Destination?>(null) }
    var entryOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var reviewingAmount by rememberSaveable { mutableStateOf(false) }
    var reviewViaForm by rememberSaveable { mutableStateOf(false) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var reportParent by rememberSaveable { mutableStateOf<ReportSelection?>(null) }
    var reportFromCategories by rememberSaveable { mutableStateOf(false) }
    var reportMetric by rememberSaveable { mutableStateOf(ReportMetric.Net) }
    var deferredFolder by rememberSaveable { mutableStateOf(ReportFolder.Budget) }
    val tabState = rememberSaveableStateHolder()
    val content by ledger.content.collectAsStateWithLifecycle()
    val draft by ledger.draft.collectAsStateWithLifecycle()
    val operation by ledger.operation.collectAsStateWithLifecycle()
    val search by ledger.search.collectAsStateWithLifecycle()
    val filters by ledger.filters.collectAsStateWithLifecycle()

    LaunchedEffect(preferences) { ledger.applyPreferences(preferences) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { ledger.refreshDay() }
    LaunchedEffect(ledger) {
        while (true) {
            delay(60_000)
            ledger.refreshDay()
        }
    }
    LaunchedEffect(addRequest) {
        if (addRequest != 0 && !operation.busy && operation.result == null && draft == null) {
            destination = Destination.AddMethod
            onAddHandled()
        } else if (addRequest != 0) onAddHandled()
    }
    val discard = {
        ledger.clearDraft()
        reviewingAmount = false
        destination = entryOrigin
    }
    val back = {
        if (!operation.busy && operation.result == null) {
            ledger.clearError()
            when (destination) {
                Destination.Form -> if (reviewingAmount) {
                    reviewingAmount = false
                    destination = Destination.Review
                } else discard()
                Destination.Review -> if (reviewViaForm) destination = Destination.Form else discard()
                Destination.Detail -> destination = detailOrigin
                Destination.Report -> {
                    val parent = reportParent
                    if (parent != null) {
                        ledger.openReport(parent.period, parent.categoryId, LocalDate.ofEpochDay(parent.day))
                        reportParent = null
                    } else destination = if (reportFromCategories) Destination.ReportCategories else Destination.ReportFolders
                }
                Destination.ReportTransactions -> destination = Destination.Report
                Destination.ReportCategories, Destination.ReportDeferred -> destination = Destination.ReportFolders
                null -> tab = Tab.Home
                else -> destination = null
            }
        }
    }
    val openDetail: (LedgerRecord) -> Unit = { record ->
        ledger.clearError()
        detailId = record.id
        detailOrigin = destination
        destination = Destination.Detail
    }
    val quickAdd: (LedgerRecord) -> Unit = { record ->
        entryOrigin = destination
        reviewViaForm = false
        reviewingAmount = false
        ledger.start(TransactionKind.Expense, EntrySource.QuickAdd, record)
        destination = Destination.Review
    }
    val begin: (TransactionKind, EntrySource) -> Unit = { kind, source ->
        entryOrigin = destination
        reviewViaForm = false
        reviewingAmount = false
        ledger.start(kind, source)
        destination = Destination.Form
    }

    BackHandler(enabled = destination != null || tab != Tab.Home, onBack = back)
    val gradientTop = when (destination) {
        Destination.Detail, Destination.Report, Destination.ReportFolders, Destination.ReportCategories,
        Destination.ReportDeferred, Destination.ReportTransactions -> Color(0xFFF5FDFD)
        null -> if (tab == Tab.Activity || tab == Tab.Profile) Color(0xFFF5FDFD) else IceTop
        else -> IceTop
    }

    when (destination) {
        Destination.Allowance -> if (model != null) {
            AllowanceScreen(preferences.allowance, false, back) {
                model.allowance(it, false) { if (destination == Destination.Allowance) destination = null }
            }
            return
        }
        Destination.Categories -> if (model != null) {
            CategoryScreen(preferences, false, back) { selected, names ->
                model.categories(selected, names, false) { if (destination == Destination.Categories) destination = null }
            }
            return
        }
        Destination.Reminders -> if (model != null) {
            ReminderScreen(preferences, false, back) { enabled, hour ->
                model.reminder(enabled, hour, false) { if (destination == Destination.Reminders) destination = null }
            }
            return
        }
        else -> Unit
    }

    SpendlyScaffold(
        bottomBar = {
            if (destination == null) {
                SpendlyNavigation(tab, { tab = it }, { destination = Destination.AddMethod })
            }
        },
        gradientTop = gradientTop
    ) {
        when (destination) {
            Destination.AddMethod -> AddMethodScreen(
                content.summary.quickAdds, content.categories, back,
                { begin(TransactionKind.Expense, EntrySource.Keypad) },
                { begin(TransactionKind.Expense, EntrySource.Text) }, quickAdd
            )
            Destination.Form, Destination.Review -> {
                val current = draft
                if (current == null) {
                    SpendlyScreen {
                        EntryHeading(stringResource(R.string.edit_transaction), back)
                        EmptyState(stringResource(R.string.transaction_missing))
                    }
                } else key(destination) {
                    val review = destination == Destination.Review
                    TransactionForm(
                        current, content, operation, review, ledger::change, back,
                        { reviewingAmount = true; destination = Destination.Form }, discard
                    ) {
                        if (review || current.kind == TransactionKind.Income) ledger.save()
                        else if (ledger.readyForReview()) {
                            reviewingAmount = false
                            reviewViaForm = true
                            destination = Destination.Review
                        }
                    }
                }
            }
            Destination.Detail -> DetailScreen(
                content.records.firstOrNull { it.id == detailId }, content, operation, back,
                { record ->
                    entryOrigin = Destination.Detail
                    reviewViaForm = false
                    reviewingAmount = false
                    ledger.edit(record)
                    destination = Destination.Form
                }, ledger::delete
            )
            Destination.ReportFolders -> {
                val list by ledger.reportFolderList.collectAsStateWithLifecycle()
                ReportFoldersScreen(content, list, ledger::showReportFolderList, back, { period, date ->
                    reportParent = null
                    reportFromCategories = false
                    ledger.openReport(period, anchor = date)
                    destination = Destination.Report
                }) { folder ->
                    deferredFolder = folder
                    destination = if (folder == ReportFolder.Category) Destination.ReportCategories else Destination.ReportDeferred
                }
            }
            Destination.ReportCategories -> CategoryReportsScreen(content, back) { category ->
                reportParent = null
                reportFromCategories = true
                ledger.openReport(ReportPeriod.Monthly, category)
                destination = Destination.Report
            }
            Destination.Report -> {
                val calculated by ledger.report.collectAsStateWithLifecycle()
                val selection by ledger.reportSelection.collectAsStateWithLifecycle()
                val report = calculated?.takeIf { it.selection == selection }
                val table by ledger.reportTable.collectAsStateWithLifecycle()
                FinancialReportScreen(
                    content, report, table, ledger::showReportTable, back, ledger::moveReport, ledger::changeReportDay,
                    { next ->
                        report?.selection?.let {
                            ledger.openReport(next, it.categoryId, LocalDate.ofEpochDay(it.day))
                        }
                    }, { category ->
                        report?.selection?.let {
                            reportParent = it
                            ledger.openReport(it.period, category, LocalDate.ofEpochDay(it.day))
                        }
                    }, { metric ->
                        reportMetric = metric
                        destination = Destination.ReportTransactions
                    }
                )
            }
            Destination.ReportTransactions -> {
                val calculated by ledger.report.collectAsStateWithLifecycle()
                val selection by ledger.reportSelection.collectAsStateWithLifecycle()
                ReportTransactionsScreen(content, calculated?.takeIf { it.selection == selection }, reportMetric, back, openDetail)
            }
            Destination.ReportDeferred -> DeferredReportScreen(deferredFolder, back)
            Destination.Notifications -> SpendlyScreen {
                EntryHeading(stringResource(R.string.notifications), back)
                EmptyState(stringResource(R.string.notifications_empty))
            }
            Destination.Allowance, Destination.Categories, Destination.Reminders -> Unit
            null -> tabState.SaveableStateProvider(tab.name) {
                when (tab) {
                    Tab.Home -> HomeScreen(
                        onAddExpense = { destination = Destination.AddMethod },
                        onAddIncome = { begin(TransactionKind.Income, EntrySource.Keypad) },
                        onRecent = { tab = Tab.Activity },
                        onNotifications = { destination = Destination.Notifications },
                        content = content, onQuickAdd = quickAdd, onDetail = openDetail
                    )
                    Tab.Activity -> ActivityScreen(
                        content, search, filters, ledger::searchFor, ledger::setFilters,
                        { destination = Destination.ReportFolders }, openDetail
                    )
                    Tab.Profile -> ProfileScreen(
                        preferences, { model?.language(it, false) }, { model?.textSize(it) },
                        { destination = Destination.Allowance }, { destination = Destination.Categories },
                        { destination = Destination.Reminders }, { destination = Destination.Notifications }
                    )
                    Tab.Goals -> SpendlyScreen(horizontalPadding = 20.dp) {
                        Text(stringResource(tab.label), Modifier.padding(top = 12.dp),
                            style = MaterialTheme.typography.headlineSmall)
                        EmptyState(stringResource(tab.empty))
                    }
                }
            }
        }
    }
    operation.result?.let { result ->
        LedgerConfirmation(result) {
            destination = when (result) {
                LedgerResult.Updated -> Destination.Detail
                LedgerResult.Deleted -> detailOrigin
                else -> null
            }
            if (result == LedgerResult.ExpenseSaved || result == LedgerResult.IncomeSaved) tab = Tab.Home
            ledger.clearDraft()
            reviewingAmount = false
        }
    }
}

@Composable
private fun SpendlyNavigation(selected: Tab, onSelect: (Tab) -> Unit, onAdd: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        val navigationInsets = WindowInsets.safeDrawing
            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            .union(WindowInsets(bottom = 36.dp))
        Row(
            modifier = Modifier.fillMaxWidth()
                .windowInsetsPadding(navigationInsets)
                .padding(start = 12.dp, top = 12.dp, end = 12.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TabItem(Tab.Home, selected, onSelect, Modifier.weight(1f))
            TabItem(Tab.Activity, selected, onSelect, Modifier.weight(1f))
            Surface(
                onClick = onAdd,
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_add), stringResource(R.string.add), Modifier.size(24.dp))
                }
            }
            TabItem(Tab.Goals, selected, onSelect, Modifier.weight(1f))
            TabItem(Tab.Profile, selected, onSelect, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TabItem(tab: Tab, selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.heightIn(min = 48.dp)
            .selectable(selected == tab, role = Role.Tab, onClick = { onSelect(tab) })
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        Icon(painterResource(tab.icon), contentDescription = null, modifier = Modifier.size(24.dp))
        Text(stringResource(tab.label), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
    }
}

