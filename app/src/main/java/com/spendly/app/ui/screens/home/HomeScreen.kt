package com.spendly.app.ui.screens.home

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
import com.spendly.app.data.preferences.Period
import com.spendly.app.domain.ledger.LedgerRecord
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
    onDetail: (LedgerRecord) -> Unit
) {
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
        BalanceCard(content)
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
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeading(stringResource(R.string.quick_add))
            if (content.loaded) QuickAddCards(content.summary.quickAdds, content.categories, onQuickAdd)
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
            content.summary.recent.forEach { record ->
                TransactionRow(record, content.categories, { onDetail(record) }, dateLabel(record.date, content.day))
            }
        }
    }
}

@Composable
private fun BalanceCard(content: LedgerContent) {
    var hidden by rememberSaveable { mutableStateOf(false) }
    val summary = content.summary
    SpendlyCard(
        Modifier.dropShadow(
            RoundedCornerShape(20.dp),
            Shadow(radius = 20.dp, color = Color(0xFF18353D).copy(alpha = 0.06f),
                offset = DpOffset(0.dp, 6.dp))
        )
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.actual_balance), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            if (summary.balance != null || summary.allowance != null) {
                IconButton(onClick = { hidden = !hidden }) {
                    Icon(painterResource(R.drawable.ic_ledger_eye),
                        stringResource(if (hidden) R.string.show_amounts else R.string.hide_amounts))
                }
            }
        }
        if (content.readError) {
            Text(stringResource(R.string.ledger_read_error), color = MaterialTheme.colorScheme.error)
        } else if (!content.loaded) {
            CircularProgressIndicator()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    when {
                        hidden -> stringResource(R.string.hidden_amount)
                        summary.balance != null -> money(summary.balance)
                        else -> stringResource(R.string.balance_empty)
                    },
                    Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge
                )
                Image(painterResource(R.drawable.allowance_flower_neutral), null, Modifier.size(72.dp))
            }
            if (!hidden) {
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
                        color = Color(0xFF5DE0E6), trackColor = Color(0xFFC0E6F8),
                        gapSize = 0.dp, drawStopIndicator = {}
                    )
                    Text(
                        stringResource(R.string.allowance_spent, money(allowance.spentMinor),
                            money(allowance.limitMinor), allowance.usedPercent.toString()),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(shape = RoundedCornerShape(30.dp), color = Color(0xFFC0E6F8)) {
                        Text(stringResource(if (allowance.remainingMinor.signum() < 0) R.string.allowance_exceeded
                            else R.string.allowance_on_track), Modifier.padding(8.dp),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
