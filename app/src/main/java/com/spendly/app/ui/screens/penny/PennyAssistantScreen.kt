package com.spendly.app.ui.screens.penny

import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.data.preferences.Language
import com.spendly.app.domain.ledger.*
import com.spendly.app.domain.penny.*
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.entry.EntryHeading
import com.spendly.app.ui.screens.entry.ledgerFieldColors
import com.spendly.app.ui.screens.ledger.categoryLabel
import com.spendly.app.ui.screens.ledger.money
import com.spendly.app.ui.screens.onboarding.PreferenceSwitch
import com.spendly.app.ui.screens.profile.ProfileAction

@Composable
internal fun PennyAssistantScreen(
    conversation: PennyConversationState,
    language: Language,
    categories: List<LedgerCategory>,
    privacy: Boolean,
    back: () -> Unit,
    ask: (String) -> Boolean,
    clear: () -> Unit,
    disable: () -> Unit,
    draft: (String) -> Unit,
    openBudget: (BudgetPeriod) -> Unit,
    openSavings: () -> Unit,
    summaries: () -> Unit
) {
    var input by remember(privacy) { mutableStateOf("") }
    val scroll = rememberScrollState()
    LaunchedEffect(conversation.messages, privacy) {
        if (!privacy && conversation.messages.isNotEmpty()) {
            withFrameNanos { }
            scroll.scrollTo(scroll.maxValue)
        }
    }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(scroll)
        .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EntryHeading(stringResource(R.string.penny_assistant), back, serif = true)
        val english = language == Language.English
        Image(painterResource(if (english) R.drawable.penny_welcome else R.drawable.penny_localized), null,
            if (english) Modifier.fillMaxWidth().height(150.dp)
            else Modifier.align(Alignment.Start).size(216.dp))
        SpendlyCard {
            Text(stringResource(if (privacy) R.string.penny_hidden else R.string.penny_intro),
                style = MaterialTheme.typography.titleMedium)
        }
        if (!privacy) {
            if (conversation.messages.isEmpty()) {
                for (key in listOf(R.string.penny_q_today, R.string.penny_q_budget, R.string.penny_q_week)) {
                    val question = stringResource(key)
                    Surface(onClick = { if (ask(question)) input = "" }, enabled = !conversation.busy,
                        modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                        Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(18.dp))
                            Text(question, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            for (message in conversation.messages) {
                Surface(Modifier.align(Alignment.End).widthIn(max = 330.dp), shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary) {
                    Text(message.question, Modifier.padding(14.dp))
                }
                SpendlyCard(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                    val response = message.answer
                    if (response == null) Text(stringResource(R.string.penny_processing))
                    else PennyResponse(response, categories, draft, openBudget, openSavings)
                }
            }
            OutlinedTextField(input, { if (it.length <= MAX_PENNY_QUESTION) input = it },
                Modifier.fillMaxWidth().heightIn(min = 98.dp), label = { Text(stringResource(R.string.penny_input)) },
                minLines = 2, maxLines = 4, enabled = !conversation.busy,
                shape = MaterialTheme.shapes.medium, colors = ledgerFieldColors())
            SpendlyPrimaryButton(stringResource(R.string.penny_send), { if (ask(input)) input = "" },
                Modifier.fillMaxWidth(), enabled = input.isNotBlank() && !conversation.busy, minHeight = 48.dp)
            if (conversation.messages.isNotEmpty() || input.isNotEmpty()) TextButton({
                clear()
                input = ""
            }) { Text(stringResource(R.string.penny_clear), color = MaterialTheme.colorScheme.onSurface) }
        }
        Text(stringResource(R.string.penny_local), style = MaterialTheme.typography.bodySmall)
        SpendlyCard {
            PreferenceSwitch(stringResource(R.string.penny_enabled), true) { if (!it) disable() }
            if (!privacy) ProfileAction(stringResource(R.string.penny_summaries), summaries)
        }
    }
}

@Composable
private fun PennyResponse(
    response: PennyAnswer,
    categories: List<LedgerCategory>,
    draft: (String) -> Unit,
    openBudget: (BudgetPeriod) -> Unit,
    openSavings: () -> Unit
) {
    when (response) {
        PennyAnswer.Clarify -> Text(stringResource(R.string.penny_clarify))
        PennyAnswer.Unavailable -> Text(stringResource(R.string.penny_unavailable), color = MaterialTheme.colorScheme.error)
        is PennyAnswer.NoRecords -> Text(stringResource(R.string.penny_no_records, periodLabel(response.period)))
        is PennyAnswer.Spending -> {
            val category = response.categoryId
            Text(if (category == null) stringResource(R.string.penny_total, periodLabel(response.period), money(response.total))
                else stringResource(R.string.penny_category_total, categoryLabel(category, categories),
                    periodLabel(response.period), money(response.total)))
        }
        is PennyAnswer.Breakdown -> {
            if (response.rows.isEmpty()) Text(stringResource(R.string.penny_total, periodLabel(response.period), money(0L)))
            else {
                Text(stringResource(R.string.penny_breakdown, periodLabel(response.period)))
                response.rows.take(4).forEach { row ->
                    Text(stringResource(R.string.penny_pair, categoryLabel(row.id, categories), money(row.minor)))
                }
                if (response.rows.size > 4) Text(stringResource(R.string.penny_more_categories))
            }
        }
        is PennyAnswer.MonthComparison -> {
            Text(stringResource(R.string.penny_compare_days, response.throughDay, response.priorThroughDay))
            Text(stringResource(R.string.penny_pair, periodLabel(PennyPeriod.Month), comparisonValue(response.current)))
            Text(stringResource(R.string.penny_pair, periodLabel(PennyPeriod.LastMonth), comparisonValue(response.prior)))
        }
        is PennyAnswer.Budgets -> {
            if (response.rows.isEmpty()) Text(stringResource(R.string.grow_penny_no_budget))
            else {
                if (response.rows.all { it.status == BudgetStatus.OnTrack }) {
                    Text(stringResource(R.string.grow_penny_on_track))
                }
                response.rows.take(4).forEach { row ->
                    val name = row.budget.categoryId?.let { categoryLabel(it, categories) }
                        ?: stringResource(R.string.plan_overall)
                    val period = periodLabel(if (row.budget.period == BudgetPeriod.Weekly) PennyPeriod.Week else PennyPeriod.Month)
                    val amount = money(row.remaining.abs())
                    Text(stringResource(when (row.status) {
                        BudgetStatus.OnTrack -> R.string.penny_budget_left
                        BudgetStatus.NearLimit -> R.string.penny_budget_near
                        BudgetStatus.OverLimit -> R.string.penny_budget_over
                    }, name, period, amount))
                }
                if (response.rows.any { it.status != BudgetStatus.OnTrack }) Text(stringResource(R.string.penny_budget_tip))
                ProfileAction(stringResource(R.string.report_budget)) { openBudget(response.rows.first().budget.period) }
            }
        }
        is PennyAnswer.Savings -> {
            if (response.goals.isEmpty()) Text(stringResource(R.string.grow_penny_no_goal))
            else {
                Text(stringResource(R.string.penny_saved, money(response.total)))
                response.goals.take(3).forEach { goal ->
                    Text(if (goal.complete) stringResource(R.string.grow_penny_goal_done, goal.name)
                        else stringResource(R.string.grow_penny_goal, goal.name, goal.percent.toString()))
                }
                ProfileAction(stringResource(R.string.report_savings), openSavings)
            }
        }
        is PennyAnswer.ExpenseDraft -> {
            Text(stringResource(R.string.penny_draft))
            ProfileAction(stringResource(R.string.penny_open_draft)) { draft(response.text) }
        }
    }
}

@Composable
private fun comparisonValue(total: java.math.BigInteger?): String =
    if (total == null) stringResource(R.string.penny_missing) else money(total)

@Composable
private fun periodLabel(period: PennyPeriod): String = stringResource(when (period) {
    PennyPeriod.Today -> R.string.penny_today
    PennyPeriod.Week -> R.string.penny_week
    PennyPeriod.Month -> R.string.penny_month
    PennyPeriod.LastMonth -> R.string.penny_last_month
})
