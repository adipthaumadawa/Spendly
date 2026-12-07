package com.spendly.app.ui.screens.planning

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.data.preferences.allowanceAmount
import com.spendly.app.data.preferences.allowanceInput
import com.spendly.app.domain.ledger.*
import com.spendly.app.ui.components.EmptyState
import com.spendly.app.ui.components.SectionHeading
import com.spendly.app.ui.components.SpendlyLoading
import com.spendly.app.ui.screens.entry.EntryHeading
import com.spendly.app.ui.screens.entry.TransactionKeypad
import com.spendly.app.ui.screens.entry.appendAmountKey
import com.spendly.app.ui.screens.ledger.*
import com.spendly.app.ui.theme.setupHeadingStyle
import java.math.BigInteger
import java.time.LocalDate
import java.util.UUID

private val Cyan = Color(0xFF5DE0E6)

internal val BudgetPeriod.label: Int
    get() = if (this == BudgetPeriod.Weekly) R.string.report_weekly else R.string.report_monthly

@Composable
internal fun budgetName(budget: Budget, categories: List<LedgerCategory>): String =
    budget.categoryId?.let { categoryLabel(it, categories) } ?: stringResource(R.string.plan_overall)

@Composable
internal fun budgetAmount(progress: BudgetProgress): String = stringResource(
    if (progress.remaining.signum() < 0) R.string.plan_over_by else R.string.plan_left,
    money(progress.remaining.abs())
)

private val BudgetStatus.label: Int
    get() = when (this) {
        BudgetStatus.OnTrack -> R.string.allowance_on_track
        BudgetStatus.NearLimit -> R.string.plan_near_limit
        BudgetStatus.OverLimit -> R.string.plan_over_limit
    }

private val BudgetStatus.tint: Color
    get() = when (this) {
        BudgetStatus.OnTrack -> Cyan
        BudgetStatus.NearLimit -> Color(0xFFF5A719)
        BudgetStatus.OverLimit -> Color(0xFFC74440)
    }

@Composable
internal fun budgetWarning(progress: BudgetProgress, categories: List<LedgerCategory>): String =
    stringResource(R.string.plan_warning, budgetName(progress.budget, categories),
        stringResource(progress.budget.period.label), stringResource(progress.status.label), budgetAmount(progress))

@Composable
private fun PlanningScreen(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
private fun PlanCard(onClick: (() -> Unit)? = null, raised: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val body: @Composable () -> Unit = {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
    val shape = RoundedCornerShape(20.dp)
    val modifier = Modifier.fillMaxWidth().then(
        if (raised) Modifier.shadow(5.dp, shape, ambientColor = Color(0x3318353D), spotColor = Color(0x3318353D))
        else Modifier
    )
    if (onClick == null) Surface(modifier, shape = shape, color = MaterialTheme.colorScheme.surface, content = body)
    else Surface(onClick, modifier, shape = shape, color = MaterialTheme.colorScheme.surface, content = body)
}

@Composable
private fun PlanPill(
    title: String, onClick: () -> Unit, modifier: Modifier = Modifier, selected: Boolean = false,
    primary: Boolean = false, enabled: Boolean = true, choice: Boolean = false
) {
    val color = when {
        primary -> MaterialTheme.colorScheme.primary
        selected -> Cyan
        else -> MaterialTheme.colorScheme.surface
    }
    val body: @Composable () -> Unit = {
        Box(Modifier.heightIn(min = if (primary) 52.dp else 48.dp).padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center) {
            Text(title, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
        }
    }
    if (choice) {
        Surface(modifier.selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
            contentColor = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(24.dp), color = color, content = body)
    } else {
        Surface(onClick, modifier, enabled = enabled,
            contentColor = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, shape = RoundedCornerShape(24.dp), color = color, content = body)
    }
}

@Composable
private fun PlanChoices(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { index, title ->
            PlanPill(title, { onSelect(index) }, Modifier.weight(1f), index == selected, choice = true)
        }
    }
}

internal enum class PlanningTab { Budget, Goals, Streak }

@Composable
internal fun PlanningTabs(
    selected: PlanningTab, onBudget: () -> Unit, onSavings: () -> Unit, onStreak: () -> Unit
) {
    PlanChoices(
        listOf(stringResource(R.string.report_budget), stringResource(R.string.goals),
            stringResource(R.string.grow_streak)),
        selected.ordinal
    ) {
        when (PlanningTab.entries[it]) {
            PlanningTab.Budget -> onBudget()
            PlanningTab.Goals -> onSavings()
            PlanningTab.Streak -> onStreak()
        }
    }
}

@Composable
private fun PeriodChoices(period: BudgetPeriod, onChange: (BudgetPeriod) -> Unit) {
    PlanChoices(BudgetPeriod.entries.map { stringResource(it.label) }, period.ordinal) {
        onChange(BudgetPeriod.entries[it])
    }
}

private fun BigInteger.fraction() = coerceIn(BigInteger.ZERO, 100L.minor).toInt() / 100f

@Composable
private fun ProgressBar(percent: BigInteger, color: Color = Cyan) {
    LinearProgressIndicator(
        progress = { percent.fraction() }, modifier = Modifier.fillMaxWidth().height(8.dp),
        color = color, trackColor = MaterialTheme.colorScheme.surfaceVariant, gapSize = 0.dp, drawStopIndicator = {}
    )
}

@Composable
private fun percentage(value: BigInteger): String = stringResource(R.string.plan_percent, value.toString())

@Composable
internal fun BudgetScreen(
    plans: PlanningContent,
    categories: List<LedgerCategory>,
    period: BudgetPeriod,
    onPeriod: (BudgetPeriod) -> Unit,
    onBack: () -> Unit,
    onSavings: (() -> Unit)?,
    onStreak: () -> Unit,
    onExport: () -> Unit,
    onEdit: (String?, BudgetPeriod) -> Unit
) {
    val current = plans.budgets.filter { it.budget.period == period }
    val overall = current.firstOrNull { it.budget.categoryId == null }
    PlanningScreen {
        EntryHeading(stringResource(R.string.report_budget), onBack, serif = true)
        if (onSavings != null) PlanningTabs(PlanningTab.Budget, {}, onSavings, onStreak)
        PeriodChoices(period, onPeriod)
        if (!planLoaded(plans)) return@PlanningScreen
        PlanPill(stringResource(R.string.export_action), onExport)
        if (overall == null) EmptyState(stringResource(R.string.plan_no_overall))
        else PlanCard({ onEdit(overall.budget.id, period) }, raised = true) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(budgetAmount(overall), style = MaterialTheme.typography.headlineMedium)
                    Text(stringResource(R.string.plan_of, money(overall.spent), money(overall.budget.limitMinor)))
                }
                Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(progress = { overall.percent.fraction() },
                        modifier = Modifier.fillMaxSize(), color = overall.status.tint,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant, strokeWidth = 7.dp)
                    Text(percentage(overall.percent), style = MaterialTheme.typography.labelSmall)
                }
            }
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(30.dp),
                color = overall.status.tint.copy(alpha = .24f)) {
                Text(stringResource(overall.status.label), Modifier.padding(10.dp), textAlign = TextAlign.Center)
            }
        }
        SectionHeading(stringResource(R.string.plan_categories))
        val limits = current.filter { it.budget.categoryId != null }
        if (limits.isEmpty()) EmptyState(stringResource(R.string.plan_no_categories))
        limits.forEach { progress ->
            PlanCard({ onEdit(progress.budget.id, period) }, raised = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(budgetName(progress.budget, categories), Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium)
                    Text(percentage(progress.percent))
                }
                Text(stringResource(progress.status.label))
                Text(stringResource(R.string.plan_of, money(progress.spent), money(progress.budget.limitMinor)))
                Text(budgetAmount(progress))
                ProgressBar(progress.percent, progress.status.tint)
            }
        }
        PlanPill(stringResource(R.string.plan_new_budget), { onEdit(null, period) },
            Modifier.fillMaxWidth(), primary = true)
    }
}

@Composable
internal fun SavingsScreen(
    plans: PlanningContent,
    ledger: LedgerContent,
    onBack: (() -> Unit)?,
    onBudget: (() -> Unit)?,
    onStreak: () -> Unit,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
    onExport: () -> Unit
) {
    var completed by rememberSaveable { mutableStateOf(false) }
    PlanningScreen {
        if (onBack != null) EntryHeading(stringResource(R.string.report_savings), onBack, serif = true)
        else Text(stringResource(R.string.plan_savings_goals), Modifier.padding(top = 12.dp, bottom = 6.dp),
            style = setupHeadingStyle())
        if (onBudget != null) PlanningTabs(PlanningTab.Goals, onBudget, {}, onStreak)
        if (!planLoaded(plans)) return@PlanningScreen
        PlanPill(stringResource(R.string.export_action), onExport)
        val target = plans.goals.fold(BigInteger.ZERO) { total, goal -> total + goal.goal.targetMinor.minor }
        PlanCard {
            Text(stringResource(R.string.plan_saved))
            Text(money(plans.allocated), style = MaterialTheme.typography.headlineMedium)
            if (target.signum() > 0) Text(stringResource(R.string.plan_total_target, money(target)))
            ProgressBar(progressPercent(plans.allocated, target))
            Text(stringResource(R.string.plan_unallocated, money((ledger.summary.balance ?: BigInteger.ZERO) - plans.allocated)))
        }
        PlanChoices(listOf(stringResource(R.string.plan_active), stringResource(R.string.plan_completed)),
            if (completed) 1 else 0) { completed = it == 1 }
        PlanPill(stringResource(R.string.plan_new_goal), onNew, Modifier.fillMaxWidth(), primary = true)
        val visible = plans.goals.filter { it.complete == completed }
        if (visible.isEmpty()) EmptyState(stringResource(if (completed) R.string.plan_no_completed else R.string.goals_empty))
        visible.forEach { progress ->
            PlanCard({ onOpen(progress.goal.id) }) {
                Text(progress.goal.name, style = MaterialTheme.typography.titleMedium)
                GoalAmounts(progress, ledger.day)
            }
        }
        Text(stringResource(R.string.plan_local_savings), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun GoalAmounts(progress: GoalProgress, today: LocalDate) {
    Text(stringResource(R.string.plan_of, money(progress.saved), money(progress.goal.targetMinor)))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(progress.goal.deadline?.let { stringResource(R.string.plan_target_date_value, dateLabel(it, today)) }
            ?: stringResource(R.string.plan_no_date), Modifier.weight(1f))
        Text(percentage(progress.percent))
    }
    ProgressBar(progress.percent)
}

@Composable
private fun planLoaded(plans: PlanningContent): Boolean {
    if (plans.readError) EmptyState(stringResource(R.string.ledger_read_error))
    else if (!plans.loaded) SpendlyLoading()
    return plans.loaded && !plans.readError
}

@Composable
private fun PlanErrorText(error: PlanError?) {
    if (error == null) return
    Text(stringResource(when (error) {
        PlanError.Amount -> R.string.invalid_transaction_amount
        PlanError.Threshold -> R.string.plan_invalid_threshold
        PlanError.DuplicateBudget -> R.string.plan_duplicate_budget
        PlanError.Name -> R.string.plan_invalid_name
        PlanError.Date -> R.string.plan_invalid_date
        PlanError.InsufficientFunds -> R.string.plan_insufficient_funds
        PlanError.InsufficientSavings -> R.string.plan_insufficient_savings
        PlanError.Conflict -> R.string.plan_conflict
        PlanError.Storage -> R.string.ledger_write_error
    }), color = MaterialTheme.colorScheme.error)
}

@Composable
private fun AmountField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean) {
    OutlinedTextField(value, { if (it.length <= 24) onChange(it) }, modifier = Modifier.fillMaxWidth(),
        label = { Text(label) }, enabled = enabled, singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface))
}

@Composable
internal fun BudgetEditor(
    existing: Budget?, initialPeriod: BudgetPeriod, categories: List<LedgerCategory>,
    busy: Boolean, error: PlanError?, onBack: () -> Unit,
    onSave: (Budget) -> Unit, onDelete: (String) -> Unit
) {
    val id = rememberSaveable { existing?.id ?: UUID.randomUUID().toString() }
    var period by rememberSaveable { mutableStateOf(existing?.period ?: initialPeriod) }
    var category by rememberSaveable { mutableStateOf(existing?.categoryId) }
    var amount by rememberSaveable { mutableStateOf(existing?.let { allowanceInput(it.limitMinor) }.orEmpty()) }
    var threshold by rememberSaveable { mutableStateOf((existing?.warningPercent ?: 80).toString()) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var validation by rememberSaveable { mutableStateOf<PlanError?>(null) }
    PlanningScreen {
        EntryHeading(stringResource(if (existing == null) R.string.plan_new_budget else R.string.plan_edit_budget), onBack, serif = true)
        PeriodChoices(period) { if (!busy) period = it }
        PlanPill(category?.let { categoryLabel(it, categories) } ?: stringResource(R.string.plan_overall),
            { choosing = true }, Modifier.fillMaxWidth(), enabled = !busy)
        PlanCard {
            AmountField(amount, { amount = it; validation = null }, stringResource(R.string.plan_limit), !busy)
        }
        TransactionKeypad(!busy, { amount = appendAmountKey(amount, it); validation = null }, keyHeight = 48.dp) {
            amount = amount.dropLast(1)
            validation = null
        }
        OutlinedTextField(threshold, { if (it.length <= 3) threshold = it; validation = null },
            modifier = Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.plan_threshold)) },
            enabled = !busy, singleLine = true, shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        PlanErrorText(validation ?: error)
        PlanPill(stringResource(R.string.plan_save_budget), {
            val limit = allowanceAmount(amount)
            val percent = threshold.toIntOrNull()
            when {
                limit == null -> validation = PlanError.Amount
                percent == null || percent !in 1..100 -> validation = PlanError.Threshold
                else -> onSave(Budget(id, period, category, limit, percent))
            }
        }, Modifier.fillMaxWidth(), primary = true, enabled = !busy)
        if (existing != null) PlanPill(stringResource(R.string.plan_delete_budget), { deleting = true },
            Modifier.fillMaxWidth(), enabled = !busy)
    }
    if (choosing) AlertDialog(
        onDismissRequest = { choosing = false },
        title = { Text(stringResource(R.string.transaction_category)) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                TextButton({ category = null; choosing = false }) { Text(stringResource(R.string.plan_overall)) }
                categories.forEach { choice ->
                    TextButton({ category = choice.id; choosing = false }) { Text(categoryLabel(choice.id, categories)) }
                }
            }
        },
        confirmButton = { TextButton({ choosing = false }) { Text(stringResource(R.string.cancel_setup)) } }
    )
    if (deleting && existing != null) DeletePlan(R.string.plan_delete_budget, R.string.plan_delete_budget_body,
        { deleting = false }, { deleting = false; onDelete(existing.id) })
}

@Composable
internal fun GoalEditor(
    existing: SavingsGoal?, today: LocalDate, busy: Boolean, error: PlanError?, onBack: () -> Unit,
    onSave: (SavingsGoal) -> Unit
) {
    val id = rememberSaveable { existing?.id ?: UUID.randomUUID().toString() }
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var amount by rememberSaveable { mutableStateOf(existing?.let { allowanceInput(it.targetMinor) }.orEmpty()) }
    var deadline by rememberSaveable { mutableStateOf(existing?.deadline) }
    var chooseDate by rememberSaveable { mutableStateOf(false) }
    var validation by rememberSaveable { mutableStateOf<PlanError?>(null) }
    PlanningScreen {
        EntryHeading(stringResource(if (existing == null) R.string.plan_new_goal else R.string.plan_edit_goal), onBack, serif = true)
        OutlinedTextField(name, { if (it.length <= 80) name = it; validation = null }, modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.plan_name)) }, enabled = !busy, singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface))
        AmountField(amount, { amount = it; validation = null }, stringResource(R.string.plan_target_amount), !busy)
        SectionHeading(stringResource(R.string.plan_target_date))
        val presets = listOf(3L, 6L, 12L)
        PlanChoices(presets.map { pluralStringResource(R.plurals.plan_months, it.toInt(), it) },
            presets.indexOfFirst { today.plusMonths(it).toEpochDay() == deadline }) {
            if (!busy) deadline = today.plusMonths(presets[it]).toEpochDay()
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlanPill(deadline?.let { dateLabel(it, today) } ?: stringResource(R.string.plan_choose_date),
                { chooseDate = true }, Modifier.weight(1f), deadline != null, enabled = !busy)
            PlanPill(stringResource(R.string.plan_no_date), { deadline = null }, Modifier.weight(1f),
                deadline == null, enabled = !busy)
        }
        PlanErrorText(validation ?: error)
        PlanPill(stringResource(R.string.plan_save_goal), {
            val target = allowanceAmount(amount)
            when {
                name.isBlank() -> validation = PlanError.Name
                target == null -> validation = PlanError.Amount
                else -> onSave(SavingsGoal(id, name.trim(), target, deadline))
            }
        }, Modifier.fillMaxWidth(), primary = true, enabled = !busy)
    }
    if (chooseDate) LedgerDatePicker(deadline ?: today.toEpochDay(), today.plusYears(100),
        { chooseDate = false }, { deadline = it }, earliest = today)
}

@Composable
internal fun GoalDetailScreen(
    progress: GoalProgress?, plans: PlanningContent, today: LocalDate, busy: Boolean, error: PlanError?,
    onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit,
    onTransfer: (String, Long, Boolean, () -> Unit) -> Unit
) {
    var withdrawing by rememberSaveable { mutableStateOf(false) }
    var amount by rememberSaveable { mutableStateOf("") }
    var transferId by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var validation by rememberSaveable { mutableStateOf<PlanError?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    PlanningScreen {
        EntryHeading(progress?.goal?.name ?: stringResource(R.string.report_savings), onBack, serif = true)
        if (!planLoaded(plans)) return@PlanningScreen
        if (progress == null) {
            EmptyState(stringResource(R.string.plan_conflict))
            return@PlanningScreen
        }
        PlanCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (progress.complete) Text(stringResource(R.string.plan_goal_complete),
                    style = MaterialTheme.typography.titleMedium)
                Text(percentage(progress.percent), style = MaterialTheme.typography.headlineMedium)
            }
            GoalAmounts(progress, today)
        }
        PlanCard {
            PlanChoices(listOf(stringResource(R.string.plan_add_savings), stringResource(R.string.plan_withdraw)),
                if (withdrawing) 1 else 0) { index ->
                if (!busy) {
                    withdrawing = index == 1
                    validation = null
                    transferId = UUID.randomUUID().toString()
                }
            }
            AmountField(amount, { amount = it; validation = null; transferId = UUID.randomUUID().toString() },
                stringResource(R.string.plan_transfer_amount), !busy)
            PlanErrorText(validation ?: error)
            PlanPill(stringResource(if (withdrawing) R.string.plan_confirm_withdraw else R.string.plan_confirm_add), {
                val minor = allowanceAmount(amount)
                if (minor == null) validation = PlanError.Amount
                else onTransfer(transferId, minor, withdrawing) {
                    amount = ""
                    transferId = UUID.randomUUID().toString()
                }
            }, Modifier.fillMaxWidth(), primary = true, enabled = !busy)
        }
        PlanCard {
            SectionHeading(stringResource(R.string.plan_history))
            if (progress.history.isEmpty()) Text(stringResource(R.string.plan_no_history))
            progress.history.forEach { transfer ->
                Text(stringResource(if (transfer.amountMinor > 0) R.string.plan_added else R.string.plan_withdrawn,
                    money(transfer.amountMinor.minor.abs()), dateLabel(transfer.date, today)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlanPill(stringResource(R.string.plan_edit_goal), onEdit, Modifier.weight(1f), enabled = !busy)
            PlanPill(stringResource(R.string.plan_delete_goal), { deleting = true }, Modifier.weight(1f), enabled = !busy)
        }
    }
    if (deleting) DeletePlan(R.string.plan_delete_goal, R.string.plan_delete_goal_body,
        { deleting = false }, { deleting = false; onDelete() })
}

@Composable
private fun DeletePlan(title: Int, body: Int, dismiss: () -> Unit, confirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(body)) },
        confirmButton = { TextButton(confirm) { Text(stringResource(title)) } },
        dismissButton = { TextButton(dismiss) { Text(stringResource(R.string.cancel_setup)) } }
    )
}
