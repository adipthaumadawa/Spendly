package com.spendly.app.ui.screens.ledger

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.spendly.app.R
import com.spendly.app.data.preferences.Category
import com.spendly.app.domain.ledger.*
import java.math.BigDecimal
import java.math.BigInteger
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal fun formatMinor(minor: BigInteger, locale: Locale): String {
    val amount = BigDecimal(minor, 2)
    val hasFraction = amount.stripTrailingZeros().scale() > 0
    val formatter = NumberFormat.getNumberInstance(locale) as? DecimalFormat
    formatter?.minimumFractionDigits = if (hasFraction) 2 else 0
    formatter?.maximumFractionDigits = 2
    return formatter?.format(amount) ?: (if (hasFraction) amount else amount.setScale(0)).toPlainString()
}

@Composable
internal fun money(minor: BigInteger): String =
    stringResource(R.string.allowance_value, formatMinor(minor, LocalConfiguration.current.locales[0]))

@Composable
internal fun money(minor: Long): String = money(BigInteger.valueOf(minor))

/**
 * Breaks a display-only amount after locale grouping separators, leaving the sign,
 * currency prefix, and decimal fraction attached to their original groups.
 */
internal fun groupedAmountLines(amount: String, separator: Char, fits: (String) -> Boolean): List<String> {
    val lines = mutableListOf<String>()
    var lineStart = 0
    var lastBreak = 0

    for (end in 1..amount.length) {
        val isGroupEnd = end < amount.length && amount[end - 1] == separator &&
            end > 1 && amount[end - 2].isDigit() && amount[end].isDigit()
        if (end != amount.length && !isGroupEnd) continue
        if (lastBreak > lineStart && !fits(amount.substring(lineStart, end))) {
            lines += amount.substring(lineStart, lastBreak)
            lineStart = lastBreak
        }
        lastBreak = end
    }
    lines += amount.substring(lineStart)
    return lines
}

@Composable
internal fun GroupedAmountText(
    amount: String, style: TextStyle, modifier: Modifier = Modifier, alignment: TextAlign = TextAlign.Start
) {
    val locale = LocalConfiguration.current.locales[0]
    val grouping = DecimalFormatSymbols.getInstance(locale).groupingSeparator
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val width = with(density) { maxWidth.roundToPx() }
        val fits: (String) -> Boolean = { measurer.measure(it, style, softWrap = false).size.width <= width }
        val lines = if (fits(amount)) listOf(amount) else groupedAmountLines(amount, grouping, fits)
        val layout = if (lines.all(fits)) Modifier.fillMaxWidth()
            else Modifier.horizontalScroll(rememberScrollState())
        Text(
            lines.joinToString("\n"),
            layout.semantics { text = AnnotatedString(amount) },
            style = style, textAlign = alignment, softWrap = false
        )
    }
}

@Composable
internal fun dateLabel(epochDay: Long, today: LocalDate): String {
    val date = LocalDate.ofEpochDay(epochDay)
    return when (date) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(LocalConfiguration.current.locales[0]))
    }
}

@Composable
internal fun categoryLabel(id: String?, categories: List<LedgerCategory>): String {
    categories.firstOrNull { it.id == id }?.customName?.let { return it }
    return stringResource(categoryLabelResource(id))
}

internal fun categoryLabelResource(id: String?): Int =
    when (Category.entries.firstOrNull { it.ledgerId() == id }) {
        Category.Food -> R.string.food
        Category.Transport -> R.string.transport
        Category.Shopping -> R.string.shopping
        Category.Bills -> R.string.bills
        Category.Education -> R.string.education
        Category.Health -> R.string.health
        Category.Fun -> R.string.fun_category
        Category.Other, null -> R.string.other
    }

internal val IncomeSource.label: Int
    get() = when (this) {
        IncomeSource.Salary -> R.string.salary
        IncomeSource.Allowance -> R.string.allowance
        IncomeSource.Freelance -> R.string.freelance
        IncomeSource.Other -> R.string.other
    }

internal val PaymentMethod.label: Int
    get() = if (this == PaymentMethod.Cash) R.string.payment_cash else R.string.payment_digital

internal val EntrySource.label: Int
    get() = when (this) {
        EntrySource.Keypad -> R.string.keypad
        EntrySource.Text -> R.string.text_entry
        EntrySource.Voice -> R.string.voice_entry_title
        EntrySource.QuickAdd -> R.string.quick_add
        EntrySource.Receipt -> R.string.receipt_source
    }

internal val EntryError.label: Int
    get() = when (this) {
        EntryError.Amount -> R.string.invalid_transaction_amount
        EntryError.Category -> R.string.select_transaction_category
        EntryError.IncomeSource -> R.string.select_income_source
        EntryError.Date -> R.string.invalid_transaction_date
        EntryError.Note -> R.string.note_limit
        EntryError.Storage -> R.string.ledger_write_error
        EntryError.Conflict -> R.string.ledger_conflict
    }

@Composable
internal fun recordCategory(record: LedgerRecord, categories: List<LedgerCategory>): String =
    if (record.kind == TransactionKind.Income) stringResource(record.incomeSource?.label ?: R.string.other)
    else categoryLabel(record.categoryId, categories)

@Composable
internal fun signedAmount(record: LedgerRecord): String = stringResource(
    if (record.kind == TransactionKind.Income) R.string.income_signed_amount else R.string.expense_signed_amount,
    money(record.amountMinor)
)
