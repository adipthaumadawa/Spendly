package com.spendly.app.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalDensity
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
import com.spendly.app.ui.screens.security.LocalAppSecurity
import com.spendly.app.ui.screens.security.SecurityScreen
import com.spendly.app.ui.screens.onboarding.AllowanceScreen
import com.spendly.app.ui.screens.onboarding.CategoryScreen
import com.spendly.app.ui.screens.onboarding.PreferencesViewModel
import com.spendly.app.ui.screens.onboarding.ReminderScreen
import com.spendly.app.ui.screens.profile.*
import com.spendly.app.data.preferences.Appearance
import com.spendly.app.ui.components.*
import com.spendly.app.domain.export.ExportKind
import com.spendly.app.ui.screens.export.ReportExportSheet
import com.spendly.app.ui.screens.entry.AddMethodScreen
import com.spendly.app.ui.screens.entry.EntryHeading
import com.spendly.app.ui.screens.entry.ReceiptScanScreen
import com.spendly.app.ui.screens.entry.VoiceExpenseScreen
import com.spendly.app.ui.screens.penny.PennyAssistantScreen
import com.spendly.app.ui.screens.entry.ExpenseTextScreen
import com.spendly.app.ui.screens.entry.TransactionForm
import com.spendly.app.ui.screens.ledger.*
import com.spendly.app.ui.screens.reports.*
import com.spendly.app.ui.screens.planning.*
import com.spendly.app.ui.screens.progress.*
import java.time.LocalDate
import com.spendly.app.ui.screens.home.HomeScreen
import com.spendly.app.ui.theme.IceTop

private enum class Tab(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int
) {
    Home(R.string.home, R.drawable.ic_home),
    Activity(R.string.activity, R.drawable.ic_activity),
    Goals(R.string.goals, R.drawable.ic_goals),
    Profile(R.string.profile, R.drawable.ic_profile)
}

private enum class Destination {
    AddMethod, TextExpense, VoiceExpense, ReceiptScan, Form, Review, Detail, Notifications, NotificationSettings, Privacy, Allowance, Categories, Reminders,
    ReportFolders, ReportCategories, Report, ReportTransactions, Budget, Savings, BudgetEditor, GoalDetail, GoalEditor, Streaks, Garden, Penny, PennySummaries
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
    var reminderOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var notificationOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var entryOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var reviewingAmount by rememberSaveable { mutableStateOf(false) }
    var reviewOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var formOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var reportParent by rememberSaveable { mutableStateOf<ReportSelection?>(null) }
    var reportFromCategories by rememberSaveable { mutableStateOf(false) }
    var reportMetric by rememberSaveable { mutableStateOf(ReportMetric.Net) }
    var streakOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var gardenOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var planningOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var goalListOrigin by rememberSaveable { mutableStateOf<Destination?>(null) }
    var budgetId by rememberSaveable { mutableStateOf<String?>(null) }
    var budgetPeriod by rememberSaveable { mutableStateOf(BudgetPeriod.Monthly) }
    var goalId by rememberSaveable { mutableStateOf<String?>(null) }
    var exportKind by rememberSaveable { mutableStateOf<ExportKind?>(null) }
    val tracking by ledger.tracking.collectAsStateWithLifecycle()
    val plans by ledger.plans.collectAsStateWithLifecycle()
    val planBusy by ledger.planBusy.collectAsStateWithLifecycle()
    val planError by ledger.planError.collectAsStateWithLifecycle()
    val tabState = rememberSaveableStateHolder()
    val content by ledger.content.collectAsStateWithLifecycle()
    val draft by ledger.draft.collectAsStateWithLifecycle()
    val receiptScan by ledger.receipts.state.collectAsStateWithLifecycle()
    val sentence by ledger.expenseText.collectAsStateWithLifecycle()
    val textIssue by ledger.textIssue.collectAsStateWithLifecycle()
    val rememberCategory by ledger.rememberCategory.collectAsStateWithLifecycle()
    val operation by ledger.operation.collectAsStateWithLifecycle()
    val search by ledger.search.collectAsStateWithLifecycle()
    val filters by ledger.filters.collectAsStateWithLifecycle()

    LaunchedEffect(preferences) { ledger.applyPreferences(preferences) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { ledger.refreshDay(); model?.reconcileNotifications() }
    LaunchedEffect(ledger) {
        while (true) {
            delay(60_000)
            ledger.refreshDay()
        }
    }
    val security = LocalAppSecurity.current
    val reminderReady = draft == null && !operation.busy && operation.result == null && !planBusy &&
        exportKind == null && destination != Destination.BudgetEditor && destination != Destination.GoalEditor
    LaunchedEffect(addRequest, reminderReady) {
        if (addRequest != 0 && reminderReady && (security == null || security.state.value.screen == SecurityScreen.App)) {
            destination = Destination.AddMethod
            onAddHandled()
        }
    }
    val discard = {
        ledger.clearDraft()
        reviewingAmount = false
        destination = entryOrigin
    }
    val back = {
        if (!operation.busy && operation.result == null && !planBusy) {
            ledger.clearError()
            ledger.clearPlanError()
            when (destination) {
                Destination.Form -> if (reviewingAmount) {
                    reviewingAmount = false
                    destination = Destination.Review
                } else if (formOrigin != null) destination = formOrigin else discard()
                Destination.TextExpense, Destination.VoiceExpense, Destination.ReceiptScan -> discard()
                Destination.Review -> if (reviewOrigin != null) destination = reviewOrigin else discard()
                Destination.Detail -> destination = detailOrigin
                Destination.Report -> {
                    val parent = reportParent
                    if (parent != null) {
                        ledger.openReport(parent.period, parent.categoryId, LocalDate.ofEpochDay(parent.day))
                        reportParent = null
                    } else destination = if (reportFromCategories) Destination.ReportCategories else Destination.ReportFolders
                }
                Destination.ReportTransactions -> destination = Destination.Report
                Destination.ReportCategories -> destination = Destination.ReportFolders
                Destination.Reminders -> destination = reminderOrigin
                Destination.NotificationSettings -> destination = notificationOrigin
                Destination.Budget, Destination.Savings -> destination = planningOrigin
                Destination.Streaks -> destination = streakOrigin
                Destination.Garden -> destination = gardenOrigin
                Destination.PennySummaries -> destination = Destination.Penny
                Destination.BudgetEditor -> destination = Destination.Budget
                Destination.GoalDetail -> destination = goalListOrigin
                Destination.GoalEditor -> destination = if (goalId == null) goalListOrigin else Destination.GoalDetail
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
        reviewOrigin = null
        formOrigin = null
        reviewingAmount = false
        ledger.start(TransactionKind.Expense, EntrySource.QuickAdd, record)
        destination = Destination.Review
    }
    val begin: (TransactionKind, EntrySource) -> Unit = { kind, source ->
        entryOrigin = destination
        reviewOrigin = null
        formOrigin = null
        reviewingAmount = false
        ledger.start(kind, source)
        destination = when (source) {
            EntrySource.Text -> Destination.TextExpense
            EntrySource.Voice -> Destination.VoiceExpense
            EntrySource.Receipt -> Destination.ReceiptScan
            else -> Destination.Form
        }
    }

    BackHandler(enabled = destination != null || tab != Tab.Home, onBack = back)
    val gradientTop = when (destination) {
        Destination.Detail, Destination.Report, Destination.ReportFolders, Destination.ReportCategories,
        Destination.ReportTransactions -> Color(0xFFF5FDFD)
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
            ReminderScreen(preferences, false, back) { enabled, hour, minute ->
                model.reminder(enabled, hour, false, minute) { if (destination == Destination.Reminders) destination = reminderOrigin }
            }
            return
        }
        else -> Unit
    }

    val openGoal: (String?) -> Unit = { id ->
        ledger.clearPlanError()
        goalListOrigin = destination
        goalId = id
        destination = if (id == null) Destination.GoalEditor else Destination.GoalDetail
    }
    val showBudget: (BudgetPeriod) -> Unit = { period ->
        planningOrigin = destination
        budgetPeriod = period
        destination = Destination.Budget
    }
    val openBudget = { showBudget(BudgetPeriod.Monthly) }
    val openSavings = {
        planningOrigin = destination
        destination = Destination.Savings
    }

    val openStreaks = {
        streakOrigin = destination
        destination = Destination.Streaks
    }
    val selectGoalsStreaks = {
        tab = Tab.Goals
        streakOrigin = null
        destination = Destination.Streaks
    }
    val openGarden = {
        gardenOrigin = destination
        destination = Destination.Garden
    }

    SpendlyScaffold(
        bottomBar = {
            if (destination == null || (destination == Destination.Budget && planningOrigin == null) ||
                (destination == Destination.Streaks && tab == Tab.Goals && streakOrigin == null)) {
                SpendlyNavigation(tab, { tab = it; destination = null }, { destination = Destination.AddMethod })
            }
        },
        gradientTop = gradientTop
    ) {
        when (destination) {
            Destination.AddMethod -> AddMethodScreen(
                content.summary.quickAdds, content.categories, back,
                { begin(TransactionKind.Expense, EntrySource.Keypad) },
                { begin(TransactionKind.Expense, EntrySource.Text) },
                { begin(TransactionKind.Expense, EntrySource.Receipt) },
                { begin(TransactionKind.Expense, EntrySource.Voice) }, quickAdd
            )
            Destination.TextExpense -> ExpenseTextScreen(sentence, textIssue, ledger::changeExpenseText, back,
                {
                    if (ledger.reviewExpenseText()) {
                        reviewOrigin = Destination.TextExpense
                        destination = Destination.Review
                    }
                },
                {
                    ledger.change { it.copy(amount = "", note = "", categoryId = null) }
                    formOrigin = Destination.TextExpense
                    destination = Destination.Form
                }
            )
            Destination.VoiceExpense -> VoiceExpenseScreen(preferences.language, sentence, textIssue,
                ledger::changeExpenseText, back,
                review = {
                    if (ledger.reviewExpenseText()) {
                        reviewOrigin = Destination.VoiceExpense
                        destination = Destination.Review
                    }
                },
                textInstead = {
                    val transcription = sentence
                    ledger.start(TransactionKind.Expense, EntrySource.Text)
                    ledger.changeExpenseText(transcription)
                    destination = Destination.TextExpense
                }
            )
            Destination.ReceiptScan -> ReceiptScanScreen(ledger.receipts, content.day, back,
                review = {
                    if (ledger.prepareReceiptReview(manual = false)) {
                        reviewOrigin = Destination.ReceiptScan
                        destination = Destination.Review
                    }
                },
                manual = {
                    if (ledger.prepareReceiptReview(manual = true)) {
                        formOrigin = Destination.ReceiptScan
                        destination = Destination.Form
                    }
                }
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
                        { reviewingAmount = true; destination = Destination.Form }, discard,
                        preferences.learnedCategories.takeIf { preferences.categoryLearning }.orEmpty(),
                        preferences.categoryLearning && model != null, rememberCategory, ledger::setRememberCategory,
                        receiptScan.recognizedText.takeIf {
                            current.source == EntrySource.Receipt && current.note == receiptScan.result?.merchant.orEmpty()
                        }
                    ) {
                        if (review || current.kind == TransactionKind.Income) {
                            ledger.save { description, category -> model?.rememberCategory(description, category) }
                        } else if (ledger.readyForReview(requireDetails = !reviewingAmount)) {
                            if (!reviewingAmount) reviewOrigin = Destination.Form
                            reviewingAmount = false
                            destination = Destination.Review
                        }
                    }
                }
            }
            Destination.Detail -> DetailScreen(
                content.records.firstOrNull { it.id == detailId }, content, operation, back,
                { record ->
                    entryOrigin = Destination.Detail
                    reviewOrigin = null
                    formOrigin = null
                    reviewingAmount = false
                    ledger.edit(record)
                    destination = Destination.Form
                }, ledger::delete
            )
            Destination.ReportFolders -> {
                val list by ledger.reportFolderList.collectAsStateWithLifecycle()
                ReportFoldersScreen(content, plans, list, ledger::showReportFolderList, back, { period, date ->
                    reportParent = null
                    reportFromCategories = false
                    ledger.openReport(period, anchor = date)
                    destination = Destination.Report
                }) { folder ->
                    when (folder) {
                        ReportFolder.Budget -> openBudget()
                        ReportFolder.Savings -> openSavings()
                        ReportFolder.Category -> destination = Destination.ReportCategories
                        else -> Unit
                    }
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
                    }, onExport = {
                        exportKind = if (report?.selection?.categoryId != null) ExportKind.Category else ExportKind.Calendar
                    }
                )
            }
            Destination.ReportTransactions -> {
                val calculated by ledger.report.collectAsStateWithLifecycle()
                val selection by ledger.reportSelection.collectAsStateWithLifecycle()
                ReportTransactionsScreen(content, calculated?.takeIf { it.selection == selection }, reportMetric, back, openDetail)
            }
            Destination.Budget -> BudgetScreen(
                plans, content.categories, budgetPeriod, { budgetPeriod = it }, back,
                onSavings = if (planningOrigin == null && tab == Tab.Goals) ({ destination = null }) else null,
                onStreak = selectGoalsStreaks,
                onExport = { exportKind = ExportKind.Budget }
            ) { id, period ->
                budgetId = id
                budgetPeriod = period
                ledger.clearPlanError()
                destination = Destination.BudgetEditor
            }
            Destination.BudgetEditor -> {
                val budget = plans.budgets.firstOrNull { it.budget.id == budgetId }?.budget
                if (budgetId == null || budget != null) BudgetEditor(
                    budget, budgetPeriod, content.categories, planBusy, planError, back,
                    { ledger.saveBudget(it, budget != null) { destination = Destination.Budget } },
                    { ledger.deleteBudget(it) { destination = Destination.Budget } }
                ) else PlanningUnavailable(plans, back)
            }
            Destination.Savings -> SavingsScreen(plans, content, back, null, selectGoalsStreaks, { openGoal(null) }, openGoal) {
                exportKind = ExportKind.Savings
            }
            Destination.GoalDetail -> {
                val progress = plans.goals.firstOrNull { it.goal.id == goalId }
                GoalDetailScreen(progress, plans, content.day, planBusy, planError, back,
                    { ledger.clearPlanError(); destination = Destination.GoalEditor },
                    { goalId?.let { ledger.deleteGoal(it) { destination = goalListOrigin } } },
                    { id, amount, withdraw, done ->
                        goalId?.let { ledger.moveSavings(id, it, amount, withdraw, done) }
                    }
                )
            }
            Destination.GoalEditor -> {
                val goal = plans.goals.firstOrNull { it.goal.id == goalId }?.goal
                if (goalId == null || goal != null) GoalEditor(goal, content.day, planBusy, planError, back) {
                    ledger.saveGoal(it, goal != null) {
                        goalId = it.id
                        destination = Destination.GoalDetail
                    }
                } else PlanningUnavailable(plans, back)
            }
            Destination.Streaks -> StreaksScreen(tracking, content.day, content.loaded && plans.loaded,
                content.readError || plans.readError, model != null, back,
                { tab = Tab.Goals; destination = null; openBudget() },
                { tab = Tab.Goals; destination = null }, openGarden,
                { model?.noSpend(content.day, it) })
            Destination.Garden -> GardenScreen(tracking, content.day, content.loaded && plans.loaded,
                content.readError || plans.readError, back, openBudget)
            Destination.Penny, Destination.PennySummaries -> {
                val hidden = Appearance.HideAmounts in preferences.appearance
                if (destination == Destination.Penny && preferences.pennyAssistantEnabled) {
                    val conversation by ledger.pennyConversation.state.collectAsStateWithLifecycle()
                    PennyAssistantScreen(conversation, preferences.language, content.categories, hidden, back,
                        ledger::askPenny, ledger.pennyConversation::clear,
                        {
                            ledger.pennyConversation.clear()
                            model?.pennyAssistant(false)
                        },
                        draft = { phrase ->
                            if (!hidden) {
                                begin(TransactionKind.Expense, EntrySource.Text)
                                ledger.changeExpenseText(phrase)
                            }
                        },
                        openBudget = showBudget, openSavings = openSavings,
                        summaries = { destination = Destination.PennySummaries })
                } else PennyScreen(tracking, plans, content.categories,
                    content.loaded && plans.loaded, content.readError || plans.readError,
                    back, showBudget, openSavings, openStreaks, preferences.progress.showPenny,
                    { model?.showPenny(it) }, hidden,
                    if (!preferences.pennyAssistantEnabled && model != null) {
                        { model.pennyAssistant(true) }
                    } else null)
            }
            Destination.Notifications -> NotificationInbox(preferences, content.day, back,
                { notificationOrigin = Destination.Notifications; destination = Destination.NotificationSettings },
                { model?.markNoticesRead() }, { destination = Destination.AddMethod }, openBudget)
            Destination.NotificationSettings -> NotificationSettings(preferences, back,
                { model?.notifications(it) }, { model?.budgetAlerts(it) },
                { model?.reminder(it, preferences.reminderHour, false, preferences.reminderMinute) },
                { reminderOrigin = Destination.NotificationSettings; destination = Destination.Reminders },
                { model?.reconcileNotifications() })
            Destination.Privacy -> PrivacyScreen(preferences, content.categories, back,
                { model?.appearance(Appearance.HideAmounts, it) }, { model?.categoryLearning(it) },
                { model?.forgetCategory(it) }, { model?.forgetAllCategories() },
                { enabled ->
                    if (!enabled) ledger.pennyConversation.clear()
                    model?.pennyAssistant(enabled)
                }, ledger.pennyConversation::clear)
            Destination.Allowance, Destination.Categories, Destination.Reminders -> Unit
            null -> tabState.SaveableStateProvider(tab.name) {
                when (tab) {
                    Tab.Home -> HomeScreen(
                        onAddExpense = { destination = Destination.AddMethod },
                        onAddIncome = { begin(TransactionKind.Income, EntrySource.Keypad) },
                        onRecent = { tab = Tab.Activity },
                        onNotifications = { destination = Destination.Notifications },
                        content = content, onQuickAdd = quickAdd, onDetail = openDetail,
                        plans = plans, onBudget = showBudget, onSavings = openSavings,
                        simple = Appearance.Simple in preferences.appearance,
                        hideAmounts = Appearance.HideAmounts in preferences.appearance,
                        onHideAmounts = { model?.appearance(Appearance.HideAmounts, it) },
                        onKeypad = { begin(TransactionKind.Expense, EntrySource.Keypad) },
                        onWrite = { begin(TransactionKind.Expense, EntrySource.Text) },
                        onVoice = { begin(TransactionKind.Expense, EntrySource.Voice) },
                        onScan = { begin(TransactionKind.Expense, EntrySource.Receipt) },
                        tracking = tracking.takeIf { preferences.progress.showOnHome },
                        showPenny = preferences.progress.showPenny,
                        onStreaks = openStreaks, onGarden = openGarden,
                        onPenny = { destination = Destination.Penny }
                    )
                    Tab.Activity -> ActivityScreen(
                        content, search, filters, ledger::searchFor, ledger::setFilters,
                        { destination = Destination.ReportFolders }, openDetail
                    )
                    Tab.Profile -> ProfileScreen(
                        preferences, { model?.language(it, false) }, { model?.textSize(it) },
                        { destination = Destination.Allowance }, { destination = Destination.Categories },
                        { reminderOrigin = null; destination = Destination.Reminders },
                        { notificationOrigin = null; destination = Destination.NotificationSettings },
                        { destination = Destination.Privacy }, { option, enabled -> model?.appearance(option, enabled) },
                        openStreaks, { destination = Destination.Penny },
                        { model?.showProgress(it) }, { model?.showPenny(it) }, { enabled ->
                            if (!enabled) ledger.pennyConversation.clear()
                            model?.pennyAssistant(enabled)
                        }
                    )
                    Tab.Goals -> SavingsScreen(plans, content, null, openBudget, selectGoalsStreaks, { openGoal(null) }, openGoal) {
                        exportKind = ExportKind.Savings
                    }
                }
            }
        }
    }
    exportKind?.let { seed ->
        val selection by ledger.reportSelection.collectAsStateWithLifecycle()
        ReportExportSheet(seed, selection.takeIf { seed in setOf(ExportKind.Calendar, ExportKind.Category) },
            budgetPeriod, content, plans, Appearance.HideAmounts in preferences.appearance) { exportKind = null }
    }
    operation.result?.let { result ->
        val done = {
            destination = when (result) {
                LedgerResult.Updated -> Destination.Detail
                LedgerResult.Deleted -> detailOrigin
                else -> null
            }
            if (result == LedgerResult.ExpenseSaved || result == LedgerResult.IncomeSaved) tab = Tab.Home
            ledger.clearDraft()
            reviewingAmount = false
        }
        if (operation.warnings.isEmpty()) LedgerConfirmation(result, done)
        else AlertDialog(
            onDismissRequest = done,
            title = { Text(stringResource(if (result == LedgerResult.Updated) R.string.transaction_updated else R.string.expense_saved)) },
            text = {
                Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    operation.warnings.forEach { Text(budgetWarning(it, content.categories)) }
                }
            },
            confirmButton = { TextButton(done) { Text(stringResource(R.string.confirm_action)) } }
        )
    }
}

@Composable
private fun PlanningUnavailable(plans: PlanningContent, back: () -> Unit) {
    SpendlyScreen {
        EntryHeading(stringResource(R.string.goals), back, serif = true)
        if (plans.loaded || plans.readError) EmptyState(stringResource(
            if (plans.readError) R.string.ledger_read_error else R.string.plan_conflict
        )) else SpendlyLoading()
    }
}

@Composable
private fun SpendlyNavigation(selected: Tab, onSelect: (Tab) -> Unit, onAdd: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        val navigationInsets = WindowInsets.safeDrawing
            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            .union(WindowInsets(bottom = 36.dp))
        Column(
            modifier = Modifier.fillMaxWidth()
                .windowInsetsPadding(navigationInsets)
                .padding(start = 12.dp, top = 12.dp, end = 12.dp)
                .selectableGroup()
        ) {
            val wrap = LocalDensity.current.fontScale >= 1.65f
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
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
                if (!wrap) {
                    TabItem(Tab.Goals, selected, onSelect, Modifier.weight(1f))
                    TabItem(Tab.Profile, selected, onSelect, Modifier.weight(1f))
                }
            }
            if (wrap) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TabItem(Tab.Goals, selected, onSelect, Modifier.weight(1f))
                TabItem(Tab.Profile, selected, onSelect, Modifier.weight(1f))
            }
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

