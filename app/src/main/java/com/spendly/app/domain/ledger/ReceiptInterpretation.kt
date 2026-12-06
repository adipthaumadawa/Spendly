package com.spendly.app.domain.ledger

import java.time.DateTimeException
import java.time.LocalDate

internal enum class ReceiptTotalIssue { Missing, Invalid, Ambiguous, Currency }

internal data class ReceiptInterpretation(
    val totals: List<Long>,
    val totalIssue: ReceiptTotalIssue?,
    val merchant: String?,
    val date: LocalDate?
)

internal const val UNKNOWN_RECEIPT_DATE = Long.MIN_VALUE

private val totalLabel = Regex(
    """^(?:grand total|final total|invoice total|receipt total|net total|total (?:due|payable|amount)|amount (?:due|payable)|balance due|net (?:amount|payable)|total)\b""",
    RegexOption.IGNORE_CASE
)
private val qualifier = Regex(
    """^(?:before|excl\w*|after discount|sub\s*total|vat|tax|gst|discount|saving[s]?|change|rounding|cash|card|paid|tendered|payment|items?|qty|quantity|points|units|deposit|refund|weight|pieces|includes?|includ\w*|levy|tip|service)\b""",
    RegexOption.IGNORE_CASE
)
private val localCurrency = bounded("""(?:lkr|slr|rs\.?|rupees?|රුපියල්|රු\.?|ரூபாய்|ரூ\.?)(?:\.)?""")
private val foreignCurrency = bounded("""(?:usd|eur|inr|gbp|aud|cad|sgd|aed|jpy|cny|hkd|sar|dollars?|euros?|pounds?)""")
private val dateToken = Regex("""(?<!\d)(\d{1,4})[-/.](\d{1,2})[-/.](\d{2,4})(?!\d)""")
private val dateLabel = Regex("""^(?:(?:sale|invoice|receipt|transaction)\s+)?date\b""", RegexOption.IGNORE_CASE)
private val nonMerchantHeader = Regex(
    """^(?:tax\s+)?(?:invoice|receipt|original|duplicate|welcome|thank you|date|time|cashier|ref|vat|tel|phone|bill|address|order|branch|cash sale|pos)\b""",
    RegexOption.IGNORE_CASE
)

internal fun interpretReceipt(text: String, today: LocalDate): ReceiptInterpretation {
    val lines = text.lineSequence().map { line ->
        line.trim().replace(Regex("""[\t\p{Z}]+"""), " ")
    }.filter(String::isNotEmpty).take(400).toList()
    val merchant = lines.take(5).takeWhile { !dateLabel.containsMatchIn(it) && dateToken.find(it)?.range?.first != 0 }
        .firstOrNull { line ->
            line.length in 3..100 && line.count(Char::isLetter) >= 3 &&
                line.none(Char::isDigit) && !nonMerchantHeader.containsMatchIn(line) &&
                !totalLabel.containsMatchIn(line)
        }
    val dates = lines.filter { dateLabel.containsMatchIn(it) || dateToken.find(it)?.range?.first == 0 }
        .flatMap { line -> dateToken.findAll(line).map { receiptDate(it, today) }.toList() }.distinct()
    val date = dates.singleOrNull()
    if (lines.any { line ->
        line.any { Character.getType(it) == Character.CURRENCY_SYMBOL.toInt() && it != '₨' } ||
            foreignCurrency.containsMatchIn(line)
    }) return ReceiptInterpretation(emptyList(), ReceiptTotalIssue.Currency, merchant, date)

    val candidates = linkedSetOf<Long>()
    var invalid = false
    lines.forEachIndexed { index, line ->
        val label = totalLabel.find(line) ?: return@forEachIndexed
        val tail = line.substring(label.range.last + 1).trimStart(' ', ':', '=')
        if (qualifier.containsMatchIn(tail)) return@forEachIndexed
        val value = tail.ifBlank { lines.getOrNull(index + 1).orEmpty() }
        val numbers = receiptAmounts(value)
        if (numbers.isEmpty()) invalid = true
        else candidates.addAll(numbers)
    }
    val issue = when {
        candidates.size > 1 || (invalid && candidates.isNotEmpty()) -> ReceiptTotalIssue.Ambiguous
        invalid -> ReceiptTotalIssue.Invalid
        candidates.isEmpty() -> ReceiptTotalIssue.Missing
        else -> null
    }
    return ReceiptInterpretation(candidates.toList(), issue, merchant, date)
}

private fun receiptAmounts(value: String): List<Long> {
    val cleaned = localCurrency.replace(value.replace('₨', ' '), " ").trim()
    // The common printed "/-" suffix denotes a whole rupee amount.
    val tokens = cleaned.split(' ').filter(String::isNotEmpty)
    return tokens.map { token ->
        val input = if (token.endsWith("/-") && '.' !in token) token.removeSuffix("/-") else token
        val ascii = input.map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
        parseLkrNumber(ascii) ?: return emptyList()
    }
}

private fun receiptDate(match: MatchResult, today: LocalDate): LocalDate? {
    val (_, first, second, third) = match.groupValues
    val date = try {
        when {
            first.length == 4 -> LocalDate.of(first.toInt(), second.toInt(), third.toInt())
            third.length == 4 && (first.toInt() > 12 || first.toInt() == second.toInt()) ->
                LocalDate.of(third.toInt(), second.toInt(), first.toInt())
            else -> null
        }
    } catch (_: DateTimeException) {
        null
    }
    return date?.takeIf { it in LocalDate.of(1900, 1, 1)..today }
}
