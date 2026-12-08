package com.spendly.app.ui.screens.entry

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.domain.ledger.ExpenseTextIssue
import com.spendly.app.ui.components.SpendlyPrimaryButton
import com.spendly.app.ui.components.SpendlyScreen
import com.spendly.app.ui.theme.LocalHighContrast

@Composable
internal fun ExpenseTextScreen(
    text: String, issue: ExpenseTextIssue?, onText: (String) -> Unit,
    onBack: () -> Unit, onReview: () -> Unit, onManual: () -> Unit
) {
    val focus = LocalFocusManager.current
    val review = {
        focus.clearFocus()
        onReview()
    }
    SpendlyScreen {
        EntryHeading(stringResource(R.string.new_expense), onBack)
        Text(stringResource(R.string.expense_sentence_intro))
        val colors = MaterialTheme.colorScheme
        OutlinedTextField(
            text, onText, Modifier.fillMaxWidth().heightIn(min = 150.dp),
            label = { Text(stringResource(R.string.expense_sentence_label)) },
            placeholder = { Text(stringResource(R.string.expense_example_hint)) },
            minLines = 3, maxLines = 5, shape = RoundedCornerShape(20.dp),
            isError = issue != null,
            textStyle = MaterialTheme.typography.bodyLarge,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { review() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                errorContainerColor = colors.surface,
                unfocusedBorderColor = if (LocalHighContrast.current) colors.outline else Color.Transparent,
                focusedBorderColor = colors.onSurface,
                focusedLabelColor = colors.onSurface,
                cursorColor = colors.onSurface
            )
        )
        ExpenseClarification(issue)
        for (example in listOf(R.string.expense_example_local, R.string.expense_example_singlish, R.string.expense_example_tanglish)) {
            val phrase = stringResource(example)
            Surface({ onText(phrase) }, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                Box(Modifier.heightIn(min = 52.dp).padding(14.dp), contentAlignment = Alignment.Center) {
                    Text(phrase, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        SpendlyPrimaryButton(stringResource(R.string.continue_entry), review, Modifier.fillMaxWidth(), minHeight = 52.dp)
        TextButton(onManual, Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.expense_manual_entry), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
internal fun ExpenseClarification(issue: ExpenseTextIssue?) {
    if (issue != null) {
        Text(stringResource(when (issue) {
            ExpenseTextIssue.MissingAmount -> R.string.expense_text_missing_amount
            ExpenseTextIssue.MultipleAmounts -> R.string.expense_text_multiple
            ExpenseTextIssue.InvalidAmount -> R.string.expense_text_invalid
            ExpenseTextIssue.MissingDescription -> R.string.expense_text_missing_description
            ExpenseTextIssue.Currency -> R.string.expense_text_currency
            ExpenseTextIssue.Unclear -> R.string.expense_text_clarify
        }), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
    }
}
