package com.spendly.app.ui.screens.ledger

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spendly.app.data.ledger.LedgerDatabase
import com.spendly.app.data.ledger.LedgerRepository
import com.spendly.app.data.ledger.RoomLedgerRepository
import com.spendly.app.data.receipt.ReceiptScanner
import com.spendly.app.data.preferences.notifyBudgetWarnings
import com.spendly.app.data.preferences.Category
import com.spendly.app.data.preferences.PreferencesState
import com.spendly.app.data.preferences.allowanceInput
import com.spendly.app.domain.ledger.*
import com.spendly.app.domain.penny.PennyEngine
import com.spendly.app.ui.screens.penny.PennyConversation
import com.spendly.app.ui.screens.penny.canAskPenny
import java.time.LocalDate
import com.spendly.app.data.ledger.PlanningRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class LedgerContent(
    val day: LocalDate = LocalDate.now(),
    val records: List<LedgerRecord> = emptyList(),
    val categories: List<LedgerCategory> = emptyList(),
    val choices: List<LedgerCategory> = emptyList(),
    val summary: LedgerSummary = LedgerSummary(),
    val loaded: Boolean = false,
    val readError: Boolean = false
)

internal enum class LedgerResult { ExpenseSaved, IncomeSaved, Updated, Deleted }
internal data class LedgerOperation(
    val busy: Boolean = false,
    val error: EntryError? = null,
    val result: LedgerResult? = null,
    val warnings: List<BudgetProgress> = emptyList()
)

internal class LedgerViewModel(
    application: Application,
    private val savedState: SavedStateHandle,
    private val repository: LedgerRepository,
    private val budgetNotifications: suspend (List<BudgetProgress>, LocalDate) -> Unit = { _, _ -> }
) : AndroidViewModel(application) {
    constructor(application: Application, savedState: SavedStateHandle) :
        this(application, savedState, RoomLedgerRepository(LedgerDatabase.get(application)),
            { warnings, today -> notifyBudgetWarnings(application, warnings, today) })

    private val preferences = MutableStateFlow(PreferencesState())
    private val day = MutableStateFlow(LocalDate.now())
    private val loadError = MutableStateFlow(false)
    private val _operation = MutableStateFlow(LedgerOperation())
    val operation = _operation.asStateFlow()
    val search = savedState.getStateFlow("activity_search", "")
    val filters = savedState.getStateFlow("activity_filters", ActivityFilters())
    val reportTable = savedState.getStateFlow("report_show_table", false)
    val reportFolderList = savedState.getStateFlow("report_folder_list", false)
    val reportSelection = savedState.getStateFlow<ReportSelection?>("report_selection", null)

    fun searchFor(value: String) { savedState["activity_search"] = value }
    fun setFilters(value: ActivityFilters) { savedState["activity_filters"] = value }
    fun showReportTable(value: Boolean) { savedState["report_show_table"] = value }
    fun showReportFolderList(value: Boolean) { savedState["report_folder_list"] = value }

    fun openReport(period: ReportPeriod, categoryId: String? = null, anchor: LocalDate = day.value) {
        savedState["report_selection"] = ReportSelection(period, anchor.toEpochDay(), categoryId)
    }

    fun changeReportDay(anchor: LocalDate) {
        val current = reportSelection.value ?: return
        openReport(current.period, current.categoryId, minOf(anchor, day.value))
    }

    fun moveReport(offset: Long) {
        val current = reportSelection.value ?: return
        val start = current.period.start(LocalDate.ofEpochDay(current.day))
        changeReportDay(current.period.shifted(start, offset))
    }

    val receipts = ReceiptScanner(application, savedState, viewModelScope)

    val draft = savedState.getStateFlow<EntryDraft?>("entry_draft", null)

    val expenseText = savedState.getStateFlow("expense_sentence", "")
    val rememberCategory = savedState.getStateFlow("remember_expense_category", false)
    private val _textIssue = MutableStateFlow<ExpenseTextIssue?>(null)
    val textIssue = _textIssue.asStateFlow()

    fun changeExpenseText(value: String) {
        if (value.length <= MAX_EXPENSE_TEXT) {
            savedState["expense_sentence"] = value
            _textIssue.value = null
        }
    }

    fun setRememberCategory(remember: Boolean) {
        if (!operation.value.busy) savedState["remember_expense_category"] = remember
    }

    fun reviewExpenseText(): Boolean {
        val current = draft.value ?: return false
        if (operation.value.busy || current.source !in setOf(EntrySource.Text, EntrySource.Voice) || current.kind != TransactionKind.Expense) return false
        return when (val result = parseExpenseText(expenseText.value)) {
            is ExpenseTextResult.Clarify -> {
                _textIssue.value = result.issue
                false
            }
            is ExpenseTextResult.Parsed -> {
                change { it.copy(amount = allowanceInput(result.amountMinor), note = result.description, categoryId = null) }
                _textIssue.value = null
                true
            }
        }
    }

    val content = combine(
        combine(repository.records, repository.categories, preferences, day) { records, categories, prefs, current ->
            val choices = requestedCategories(prefs)
            LedgerContent(current, records, (categories + choices).distinctBy { it.id },
                choices, ledgerSummary(records, prefs.allowance, current), loaded = true)
        }.flowOn(Dispatchers.Default).retryWhen { error, _ ->
            if (error !is Exception || error is CancellationException) return@retryWhen false
            loadError.value = true
            delay(1500)
            true
        }.onEach { loadError.value = false }
            .stateIn(viewModelScope, SharingStarted.Eagerly, LedgerContent()),
        loadError
    ) { state, failed -> state.copy(readError = failed) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, LedgerContent())

    private val planning = (repository as? RoomLedgerRepository)?.planning
    private val planningError = MutableStateFlow(false)
    private val planRows = combine(
        planning?.budgets ?: flowOf(emptyList()),
        planning?.goals ?: flowOf(emptyList()),
        planning?.gardenBudgetDays ?: flowOf(emptyList())
    ) { budgets, goals, garden -> Triple(budgets, goals, garden) }
        .retryWhen { error, _ ->
            if (error !is Exception || error is CancellationException) return@retryWhen false
            planningError.value = true
            delay(1500)
            true
        }.onEach { planningError.value = false }

    val plans = combine(content, planRows, planningError) { ledger, (budgets, goals, garden), failed ->
        PlanningContent(
            budgets.map { budgetProgress(it, ledger.records, ledger.day) },
            goals,
            ledger.loaded,
            failed || ledger.readError,
            garden
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, PlanningContent())

    val tracking = combine(content, plans, preferences) { ledger, planning, prefs ->
        trackingProgress(ledger.records, planning, prefs.progress.noSpendDays, ledger.day)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000),
        trackingProgress(emptyList(), PlanningContent(), emptySet(), day.value))

    private val _planBusy = MutableStateFlow(false)
    val planBusy = _planBusy.asStateFlow()
    private val _planError = MutableStateFlow<PlanError?>(null)
    val planError = _planError.asStateFlow()

    fun clearPlanError() { if (!_planBusy.value) _planError.value = null }

    fun saveBudget(budget: Budget, editing: Boolean, done: () -> Unit) =
        changePlan(done) { saveBudget(budget, editing) }
    fun deleteBudget(id: String, done: () -> Unit) = changePlan(done) { deleteBudget(id) }
    fun saveGoal(goal: SavingsGoal, editing: Boolean, done: () -> Unit) =
        changePlan(done) { saveGoal(goal, editing, day.value) }
    fun deleteGoal(id: String, done: () -> Unit) = changePlan(done) { deleteGoal(id) }
    fun moveSavings(id: String, goalId: String, amount: Long, withdraw: Boolean, done: () -> Unit) =
        changePlan(done) { moveSavings(id, goalId, amount, withdraw, day.value) }

    private fun changePlan(done: () -> Unit, write: suspend PlanningRepository.() -> PlanError?) {
        if (_planBusy.value) return
        _planBusy.value = true
        _planError.value = null
        refreshDay()
        viewModelScope.launch {
            try {
                val error = planning?.let { write(it) }
                if (planning == null) _planError.value = PlanError.Storage
                else if (error == null) done()
                else _planError.value = error
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _planError.value = PlanError.Storage
            } finally {
                _planBusy.value = false
            }
        }
    }

    val report = combine(content, reportSelection) { data, selection ->
        selection?.takeIf { data.loaded }?.let { financialReport(data.records, it, data.day) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            preferences.map(::requestedCategories).distinctUntilChanged().collectLatest { choices ->
                try {
                    repository.ensureCategories(choices)
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    // Saving an expense also inserts its category atomically with the transaction.
                }
            }
        }
    }

    private val pennyEngine = PennyEngine()
    val pennyConversation = PennyConversation(viewModelScope)

    fun askPenny(question: String): Boolean = pennyConversation.ask(question, preferences.value.canAskPenny) { prompt ->
        val ledger = content.value
        val planning = plans.value
        val today = LocalDate.now()
        withContext(Dispatchers.Default) {
            pennyEngine.answer(prompt, today, ledger.records, planning, ledger.loaded && !ledger.readError)
        }
    }

    fun applyPreferences(value: PreferencesState) {
        preferences.value = value
        if (!value.canAskPenny) pennyConversation.clear()
    }
    fun refreshDay() { day.value = LocalDate.now() }

    fun start(kind: TransactionKind, source: EntrySource = EntrySource.Keypad, template: LedgerRecord? = null) {
        if (operation.value.busy) return
        refreshDay()
        receipts.clear()
        changeExpenseText("")
        setRememberCategory(false)
        savedState["entry_draft"] = EntryDraft(
            kind = kind,
            source = source,
            date = day.value.toEpochDay(),
            amount = template?.let { allowanceInput(it.amountMinor) }.orEmpty(),
            categoryId = template?.categoryId,
            note = template?.note.orEmpty(),
            payment = template?.payment
        )
        _operation.value = LedgerOperation()
    }

    fun edit(record: LedgerRecord) {
        if (operation.value.busy) return
        receipts.clear()
        changeExpenseText("")
        setRememberCategory(false)
        savedState["entry_draft"] = EntryDraft(
            id = record.id, kind = record.kind, source = record.source, date = record.date,
            amount = allowanceInput(record.amountMinor), categoryId = record.categoryId,
            incomeSource = record.incomeSource, note = record.note, payment = record.payment,
            originalUpdatedAt = record.updatedAt
        )
        _operation.value = LedgerOperation()
    }

    fun change(update: (EntryDraft) -> EntryDraft) {
        if (operation.value.busy) return
        val current = draft.value ?: return
        val changed = update(current)
        if (changed.note != current.note || changed.categoryId != current.categoryId) setRememberCategory(false)
        savedState["entry_draft"] = changed
        _operation.value = LedgerOperation()
    }

    fun prepareReceiptReview(manual: Boolean): Boolean {
        if (draft.value?.source != EntrySource.Receipt || operation.value.busy) return false
        val scan = receipts.state.value
        val amount = if (manual) null else scan.chosenTotal ?: return false
        change {
            it.copy(
                amount = amount?.let(::allowanceInput).orEmpty(),
                note = scan.result?.merchant.orEmpty(),
                date = scan.result?.date?.toEpochDay() ?: UNKNOWN_RECEIPT_DATE,
                categoryId = null
            )
        }
        return true
    }

    override fun onCleared() {
        receipts.clear()
    }

    fun clearDraft() {
        if (operation.value.busy) return
        savedState["entry_draft"] = null
        receipts.clear()
        changeExpenseText("")
        setRememberCategory(false)
        _operation.value = LedgerOperation()
    }

    fun clearError() {
        if (!_operation.value.busy) _operation.value = _operation.value.copy(error = null)
    }

    fun readyForReview(requireDetails: Boolean = true): Boolean {
        val current = draft.value ?: return false
        refreshDay()
        val error = current.validate(day.value.toEpochDay(), content.value.categories.map { it.id }.toSet())
            .takeUnless { !requireDetails && it in setOf(EntryError.Category, EntryError.Date) }
        _operation.value = LedgerOperation(error = error)
        return error == null
    }

    fun save(learnCategory: suspend (String, String) -> Unit = { _, _ -> }) {
        if (_operation.value.busy || _operation.value.result != null) return
        val current = draft.value ?: return
        if (!readyForReview()) return
        _operation.value = LedgerOperation(busy = true)
        val category = content.value.categories.firstOrNull { it.id == current.categoryId }
        val shouldLearn = rememberCategory.value && preferences.value.categoryLearning
        viewModelScope.launch {
            try {
                val error = repository.save(current, category, day.value)
                val result = when {
                    error != null -> null
                    current.originalUpdatedAt != null -> LedgerResult.Updated
                    current.kind == TransactionKind.Income -> LedgerResult.IncomeSaved
                    else -> LedgerResult.ExpenseSaved
                }
                val warnings = if (result != null && current.kind == TransactionKind.Expense) {
                    try {
                        planning?.warnings(current.id, day.value).orEmpty()
                    } catch (warningError: Exception) {
                        if (warningError is CancellationException) throw warningError
                        emptyList()
                    }
                } else emptyList()
                if (result != null && shouldLearn && current.kind == TransactionKind.Expense &&
                    category != null && current.note.isNotBlank()
                ) learnCategory(current.note, category.id)
                _operation.value = LedgerOperation(error = error, result = result, warnings = warnings)
                if (warnings.isNotEmpty()) {
                    val today = day.value
                    viewModelScope.launch {
                        try {
                            budgetNotifications(warnings, today)
                        } catch (_: java.io.IOException) {
                            // A notification-storage failure cannot change the ledger result.
                        }
                    }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _operation.value = LedgerOperation(error = EntryError.Storage)
            }
        }
    }

    fun delete(record: LedgerRecord) {
        if (_operation.value.busy || _operation.value.result != null) return
        _operation.value = LedgerOperation(busy = true)
        viewModelScope.launch {
            try {
                val deleted = repository.delete(record)
                _operation.value = if (deleted) LedgerOperation(result = LedgerResult.Deleted)
                else LedgerOperation(error = EntryError.Conflict)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _operation.value = LedgerOperation(error = EntryError.Storage)
            }
        }
    }
}

private fun requestedCategories(preferences: PreferencesState): List<LedgerCategory> =
    Category.entries.sortedByDescending { it in preferences.categories }.map { LedgerCategory(it.ledgerId()) } +
        preferences.customCategories.sorted().map(::customLedgerCategory)
