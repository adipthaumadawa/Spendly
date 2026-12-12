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

/** A line recognized by ML Kit, with image-space bounds when the recognizer provides them. */
internal data class ReceiptOcrLine(
    val text: String,
    val left: Int? = null,
    val top: Int? = null,
    val right: Int? = null,
    val bottom: Int? = null
) {
    val hasBounds: Boolean get() = left != null && top != null && right != null && bottom != null
}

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

internal fun interpretReceipt(
    text: String,
    today: LocalDate,
    ocrLines: List<ReceiptOcrLine>? = null
): ReceiptInterpretation {
    val lines = text.lineSequence().map { line ->
        line.trim().replace(Regex("""[\t\p{Z}]+"""), " ")
    }.filter(String::isNotEmpty).take(400).toList()
    val structuredLines = ocrLines.orEmpty().map { it.copy(text = it.text.trim().replace(Regex("""[\t\p{Z}]+"""), " ")) }
    val merchant = extractMerchant(lines, structuredLines, hasOcrLines = ocrLines != null)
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
        val sameLineNumbers = receiptAmounts(tail)
        val numbers = if (sameLineNumbers.isNotEmpty()) {
            sameLineNumbers
        } else {
            val structuredLabel = structuredLines.firstOrNull {
                it.text == line && it.hasBounds && totalLabel.containsMatchIn(it.text)
            }
            val associated = structuredLabel?.let { labelLine ->
                structuredLines.asSequence()
                    .filter { it !== labelLine && it.hasBounds && labelLine.hasBounds }
                    .filter { isAmountOnly(it.text) && isToRightOnSameRow(labelLine, it) }
                    .flatMap { receiptAmounts(it.text).asSequence() }
                    .distinct()
                    .toList()
            }
            when {
                !associated.isNullOrEmpty() -> associated
                structuredLabel != null -> emptyList()
                else -> receiptAmounts(tail.ifBlank { lines.getOrNull(index + 1).orEmpty() })
            }
        }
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

private fun extractMerchant(
    lines: List<String>,
    structuredLines: List<ReceiptOcrLine>,
    hasOcrLines: Boolean
): String? {
    val positioned = structuredLines.filter { it.hasBounds }
    if (positioned.isNotEmpty()) {
        return positioned.sortedWith(compareBy<ReceiptOcrLine> { it.top }.thenBy { it.left })
            .firstOrNull { candidate ->
                isMerchantText(candidate.text) && positioned.none { amount ->
                    isAmountOnly(amount.text) && isToRightOnSameRow(candidate, amount)
                }
            }?.text
    }

    // Production OCR always supplies line objects. Without bounds, do not promote a possibly
    // separated product label to merchant; a missing suggestion can be corrected in Review.
    if (hasOcrLines) return null
    return lines.take(5).takeWhile { !dateLabel.containsMatchIn(it) && dateToken.find(it)?.range?.first != 0 }
        .firstOrNull(::isMerchantText)
}

private fun isMerchantText(line: String): Boolean =
    line.length in 3..100 && line.count(Char::isLetter) >= 3 &&
        line.none(Char::isDigit) && !nonMerchantHeader.containsMatchIn(line) &&
        !totalLabel.containsMatchIn(line) && !qualifier.containsMatchIn(line)

private fun isAmountOnly(text: String): Boolean {
    val cleaned = localCurrency.replace(text.replace('₨', ' '), " ").trim()
    return cleaned.isNotEmpty() && receiptAmounts(text).isNotEmpty() &&
        cleaned.split(' ').all { token ->
            val ascii = token.map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
            parseLkrNumber(if (ascii.endsWith("/-") && '.' !in ascii) ascii.removeSuffix("/-") else ascii) != null
        }
}

private fun isToRightOnSameRow(label: ReceiptOcrLine, amount: ReceiptOcrLine): Boolean {
    label.left ?: return false
    val labelTop = label.top ?: return false
    val labelRight = label.right ?: return false
    val labelBottom = label.bottom ?: return false
    val amountLeft = amount.left ?: return false
    val amountTop = amount.top ?: return false
    val amountBottom = amount.bottom ?: return false
    val labelHeight = (labelBottom - labelTop).coerceAtLeast(1)
    val amountHeight = (amountBottom - amountTop).coerceAtLeast(1)
    val centerDistance = kotlin.math.abs((labelTop + labelBottom) - (amountTop + amountBottom))
    val rowTolerance = maxOf(labelHeight, amountHeight) * 2
    val horizontalTolerance = maxOf(labelHeight, amountHeight) / 2
    return amountLeft >= labelRight - horizontalTolerance && centerDistance <= rowTolerance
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
