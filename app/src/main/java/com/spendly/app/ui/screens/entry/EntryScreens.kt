package com.spendly.app.ui.screens.entry

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.ui.components.*
import com.spendly.app.domain.ledger.LedgerCategory
import com.spendly.app.domain.ledger.LedgerRecord
import com.spendly.app.ui.screens.ledger.QuickAddCards

@Composable
internal fun AddMethodScreen(
    suggestions: List<LedgerRecord>,
    categories: List<LedgerCategory>,
    onBack: () -> Unit,
    onKeypad: () -> Unit,
    onText: () -> Unit,
    onScan: () -> Unit,
    onVoice: () -> Unit,
    onQuickAdd: (LedgerRecord) -> Unit
) {
    SpendlyScreen {
        EntryHeading(stringResource(R.string.add_expense_heading), onBack)
        MethodCard(R.drawable.ic_keypad, stringResource(R.string.keypad), stringResource(R.string.keypad_detail), onKeypad)
        MethodCard(R.drawable.ic_type, stringResource(R.string.text_entry), stringResource(R.string.text_entry_detail), onText)
        MethodCard(R.drawable.ic_scan, stringResource(R.string.scan), stringResource(R.string.receipt_scan_method_detail), onScan)
        MethodCard(R.drawable.ic_voice, stringResource(R.string.voice), stringResource(R.string.voice_method_detail), onVoice)
        SectionHeading(stringResource(R.string.suggestions))
        QuickAddCards(suggestions, categories, onQuickAdd, pill = false)
    }
}

@Composable
private fun MethodCard(
    @DrawableRes icon: Int,
    title: String,
    description: String,
    onClick: (() -> Unit)? = null
) {
    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(icon), null, Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodySmall)
                if (onClick == null) {
                    Text(stringResource(R.string.unavailable), style = MaterialTheme.typography.labelSmall)
                }
            }
            if (onClick != null) {
                Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(20.dp))
            }
        }
    }
}

@Composable
internal fun EntryHeading(title: String, onBack: () -> Unit, serif: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)),
            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
        }
        Text(title, Modifier.weight(1f).semantics { heading() }, style = if (serif && androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "en")
            com.spendly.app.ui.theme.ActivityHeading else MaterialTheme.typography.headlineSmall)
    }
}
