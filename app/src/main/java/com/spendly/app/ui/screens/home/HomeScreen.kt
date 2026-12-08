package com.spendly.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.ui.components.*
import com.spendly.app.ui.theme.LocalHighContrast
import com.spendly.app.data.preferences.Period
import com.spendly.app.domain.ledger.*
import com.spendly.app.ui.screens.planning.*
import com.spendly.app.ui.screens.progress.GardenPlant
import com.spendly.app.ui.screens.progress.StreakArtwork
import com.spendly.app.ui.screens.ledger.*
import java.math.BigInteger

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomeScreen(
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onRecent: () -> Unit,
    onNotifications: () -> Unit,
    content: LedgerContent,
    onQuickAdd: (LedgerRecord) -> Unit,
    onDetail: (LedgerRecord) -> Unit,
    plans: PlanningContent,
    onBudget: (BudgetPeriod) -> Unit,
    onSavings: () -> Unit,
    simple: Boolean,
    hideAmounts: Boolean,
    onHideAmounts: (Boolean) -> Unit,
    onKeypad: () -> Unit,
    onWrite: () -> Unit,
    onVoice: () -> Unit,
    onScan: () -> Unit,
    tracking: TrackingProgress?,
    showPenny: Boolean,
    onStreaks: () -> Unit,
    onGarden: () -> Unit,
    onPenny: () -> Unit
) {
    var localHidden by rememberSaveable(hideAmounts) { mutableStateOf(hideAmounts) }
    val hidden = localHidden
    SpendlyScreen {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.greeting), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.app_name),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium
                )
            }
            Surface(
                onClick = onNotifications,
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_bell), stringResource(R.string.notifications))
                }
            }
        }
        BalanceCard(content, plans, hidden, simple, onPenny.takeIf { showPenny && !simple }) {
            localHidden = !hidden
            onHideAmounts(!hidden)
        }
        if (simple) {
            SpendlyPrimaryButton(stringResource(R.string.notice_type_amount), onKeypad, Modifier.fillMaxWidth(), minHeight = 52.dp)
            SpendlyPrimaryButton(stringResource(R.string.notice_speak), onVoice, Modifier.fillMaxWidth(), minHeight = 52.dp)
            SpendlyPrimaryButton(stringResource(R.string.notice_write_expense), onWrite, Modifier.fillMaxWidth(), minHeight = 52.dp)
            SpendlyPrimaryButton(stringResource(R.string.scan), onScan, Modifier.fillMaxWidth(), minHeight = 52.dp)
            Button(
                onClick = onAddIncome,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = if (LocalHighContrast.current) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                contentPadding = PaddingValues(12.dp)
            ) {
                Text(stringResource(R.string.add_income), style = MaterialTheme.typography.labelLarge)
            }
            TextButton(onRecent, contentPadding = PaddingValues(vertical = 10.dp)) {
                Text(stringResource(R.string.notice_see_activity), color = MaterialTheme.colorScheme.onSurface)
            }
            return@SpendlyScreen
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 2
        ) {
            SpendlyPrimaryButton(
                stringResource(R.string.add_expense), onAddExpense,
                Modifier.widthIn(min = 128.dp).weight(1f)
            )
            SpendlyPrimaryButton(
                stringResource(R.string.add_income), onAddIncome,
                Modifier.widthIn(min = 128.dp).weight(1f)
            )
        }
        if (!hidden) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeading(stringResource(R.string.quick_add))
            if (content.loaded) QuickAddCards(content.summary.quickAdds, content.categories, onQuickAdd)
        }
        if (content.loaded && plans.loaded && !content.readError && !plans.readError) {
            val goal = if (hidden) null else plans.goals.firstOrNull { !it.complete } ?: plans.goals.firstOrNull()
            if (tracking != null || goal != null) HomeProgressCards(tracking, goal, plans, onStreaks, onSavings)
            if (!hidden && tracking != null) {
                val month = tracking.month(java.time.YearMonth.from(content.day))
                Surface(onGarden, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.grow_garden), style = MaterialTheme.typography.titleMedium)
                        Text(if (tracking.hasOverallBudget) stringResource(R.string.grow_garden_home, month.onPlan)
                            else stringResource(R.string.grow_needs_budget), style = MaterialTheme.typography.bodyMedium)
                        GardenPlant(month.stage, Modifier.align(Alignment.CenterHorizontally).size(54.dp))
                    }
                }
            }
            if (!hidden) HomeBudgetCard(content, plans, onBudget)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeading(stringResource(R.string.recent))
                TextButton(onClick = onRecent) {
                    Text(
                        stringResource(R.string.see_all),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            if (content.loaded && content.summary.recent.isEmpty()) EmptyState(stringResource(R.string.recent_empty))
            if (!hidden) content.summary.recent.forEach { record ->
                TransactionRow(record, content.categories, { onDetail(record) }, dateLabel(record.date, content.day))
            }
        }
    }
}

@Composable
private fun BalanceCard(
    content: LedgerContent, plans: PlanningContent, hidden: Boolean, simple: Boolean,
    onPenny: (() -> Unit)?, toggleHidden: () -> Unit
) {
    val summary = content.summary
    val todaySpent = remember(content.records, content.day) {
        content.records.asSequence().filter {
            it.kind == TransactionKind.Expense && it.date == content.day.toEpochDay()
        }.fold(BigInteger.ZERO) { total, record -> total + record.amountMinor.minor }
    }
    SpendlyCard(
        Modifier.dropShadow(
            RoundedCornerShape(20.dp),
            Shadow(radius = 20.dp, color = Color(0xFF18353D).copy(alpha = 0.06f),
                offset = DpOffset(0.dp, 6.dp))
        )
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(if (simple) R.string.notice_spent_today else R.string.actual_balance), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            if (summary.balance != null || summary.allowance != null || plans.budgets.isNotEmpty() || plans.goals.isNotEmpty()) {
                IconButton(onClick = toggleHidden) {
                    Icon(painterResource(R.drawable.ic_ledger_eye),
                        stringResource(if (hidden) R.string.show_amounts else R.string.hide_amounts))
                }
            }
        }
        if (content.readError) {
            Text(stringResource(R.string.ledger_read_error), color = MaterialTheme.colorScheme.error)
        } else if (!content.loaded) {
            SpendlyLoading()
        } else {
            val amount = when {
                hidden -> stringResource(R.string.hidden_amount)
                simple -> money(todaySpent)
                summary.balance != null -> money(summary.balance)
                else -> stringResource(R.string.balance_empty)
            }
            val typography = MaterialTheme.typography
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wide = (simple || hidden || summary.balance != null) &&
                    !textFitsWidth(amount, typography.headlineLarge, maxWidth - if (simple) 0.dp else 84.dp)
                if (wide) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupedAmountText(amount, typography.headlineLarge, Modifier.fillMaxWidth())
                        if (!simple) Image(painterResource(R.drawable.allowance_flower_neutral), null,
                            Modifier.align(Alignment.End).size(72.dp))
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(amount, Modifier.weight(1f), style = typography.headlineLarge)
                        if (!simple) Image(painterResource(R.drawable.allowance_flower_neutral), null, Modifier.size(72.dp))
                    }
                }
            }
            if (!hidden) {
                if (!simple && plans.loaded && !plans.readError) {
                    summary.balance?.let {
                        val funds = money(it - plans.allocated)
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val caption = stringResource(R.string.plan_unallocated, funds)
                            val style = typography.labelMedium
                            if (textFitsWidth(caption, style, maxWidth)) Text(caption, style = style)
                            else Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(stringResource(R.string.plan_unallocated_label), style = style)
                                GroupedAmountText(funds, style, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                val allowance = summary.allowance
                if (allowance == null) Text(stringResource(R.string.allowance_not_set), style = MaterialTheme.typography.bodySmall)
                else {
                    val period = stringResource(when (allowance.period) {
                        Period.Monthly -> R.string.per_month
                        Period.Weekly -> R.string.per_week
                        Period.Custom -> R.string.custom_period
                    })
                    Text(stringResource(R.string.allowance_remaining, period, money(allowance.remainingMinor)),
                        style = MaterialTheme.typography.labelMedium)
                    val displayPercent = allowance.usedPercent.min(BigInteger.valueOf(100)).toInt()
                    LinearProgressIndicator(
                        progress = { displayPercent / 100f },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = Color(0xFF5DE0E6), trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        gapSize = 0.dp, drawStopIndicator = {}
                    )
                    Text(
                        stringResource(R.string.allowance_spent, money(allowance.spentMinor),
                            money(allowance.limitMinor), allowance.usedPercent.toString()),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(shape = RoundedCornerShape(30.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(stringResource(if (allowance.remainingMinor.signum() < 0) R.string.allowance_exceeded
                            else R.string.allowance_on_track), Modifier.padding(8.dp),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (onPenny != null) {
            Surface(onPenny, Modifier.align(Alignment.End).size(width = 62.dp, height = 60.dp),
                shape = MaterialTheme.shapes.medium) {
                Image(painterResource(R.drawable.penny_welcome), stringResource(R.string.grow_penny),
                    Modifier.padding(4.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeProgressCards(
    tracking: TrackingProgress?, goal: GoalProgress?, plans: PlanningContent,
    onStreaks: () -> Unit, onSavings: () -> Unit
) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        maxItemsInEachRow = if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.35f) 1 else 2) {
        if (tracking != null) {
            Surface(onStreaks, Modifier.weight(1f).heightIn(min = 126.dp), shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StreakArtwork(tracking.streak.current, Modifier.size(28.dp))
                    Text(stringResource(R.string.grow_home_streak, tracking.streak.current),
                        style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.grow_streaks_badges), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (goal != null) {
            Surface(onSavings, Modifier.weight(1f).heightIn(min = 126.dp), shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.plan_goal_percent, goal.goal.name, goal.percent.toString()),
                        style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.plan_home_savings, money(plans.allocated),
                        plans.goals.count { !it.complete }, plans.goals.count { it.complete }),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun HomeBudgetCard(content: LedgerContent, plans: PlanningContent, onBudget: (BudgetPeriod) -> Unit) {
    if (plans.budgets.isEmpty()) return
    val overall = plans.budgets.filter { it.budget.categoryId == null }
    val alerts = plans.budgets.filter { it.status != BudgetStatus.OnTrack }.sortedByDescending { it.status }
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            overall.filter { it.status == BudgetStatus.OnTrack }.forEach { progress ->
                Text(stringResource(R.string.plan_home_budget, stringResource(progress.budget.period.label),
                    budgetAmount(progress)), style = MaterialTheme.typography.bodySmall)
            }
            alerts.take(3).forEach { progress ->
                Surface(onClick = { onBudget(progress.budget.period) }, shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface) {
                    Text(budgetWarning(progress, content.categories), Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            TextButton({
                onBudget(overall.firstOrNull()?.budget?.period ?: plans.budgets.first().budget.period)
            }) { Text(stringResource(R.string.report_budget)) }
        }
    }
}
