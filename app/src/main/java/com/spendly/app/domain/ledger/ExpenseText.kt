package com.spendly.app.domain.ledger

import com.spendly.app.data.preferences.allowanceAmount
import java.text.Normalizer
import java.util.Locale

internal const val MAX_EXPENSE_TEXT = 500

internal enum class ExpenseTextIssue { MissingAmount, MultipleAmounts, InvalidAmount, MissingDescription, Currency, Unclear }

internal sealed interface ExpenseTextResult {
    data class Parsed(val amountMinor: Long, val description: String) : ExpenseTextResult
    data class Clarify(val issue: ExpenseTextIssue) : ExpenseTextResult
}

private val whitespace = Regex("""[\s\p{Z}]+""")
private val amountToken = Regex("""[0-9]+(?:[.,][0-9]+)*""")
private val groupedAmount = Regex("""(?:[0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,2}(?:,[0-9]{2})+,[0-9]{3})(?:\.[0-9]{1,2})?""")
private val currencyMarkers = bounded(
    """(?:lkr|rs\.?|rupees?|රුපියල්|රු\.?|ரூபாய்|ரூ\.?)(?:\.)?"""
)
private val foreignCurrency = bounded("""(?:usd|eur|inr|gbp|aud|cad|sgd|aed|jpy|dollars?|euros?|pounds?)""")
private val uncertain = bounded(
    """(?:about|around|approx(?:imately)?|maybe|roughly|estimated|at least|up to|minus|negative|cents?|thousand|million|lakh|crore|each|per person|split|between|or|yesterday|tomorrow|last night|last week|last month|monday|tuesday|wednesday|thursday|friday|saturday|sunday|received|salary|refund(?:ed)?|didn.t (?:pay|spend)|did not (?:pay|spend)|not spent|not paid|ඊයේ|හෙට|සඳුදා|අඟහරුවාදා|බදාදා|බ්‍රහස්පතින්දා|සිකුරාදා|සෙනසුරාදා|ඉරිදා|පමණ|ආසන්න වශයෙන්|ලැබුණා|நேற்று|நாளை|திங்கட்கிழமை|செவ்வாய்க்கிழமை|புதன்கிழமை|வியாழக்கிழமை|வெள்ளிக்கிழமை|சனிக்கிழமை|ஞாயிற்றுக்கிழமை|சுமார்|கிட்டத்தட்ட|திருப்பித் தந்த|பெற்றேன்)"""
)
// Quantities and durations cannot safely be interpreted as rupee amounts.
private val nonMoneySuffix = Regex(
    """^\s*(?:kg|grams?|litres?|liters?|km|kilometres?|kilometers?|tickets?|hours?|minutes?|days?|weeks?|people|pieces?|කිලෝ|දින|පැය|கிலோ|நாட்கள்|மணி)(?![\p{L}\p{M}])""",
    RegexOption.IGNORE_CASE
)
private val leadingFrame = Regex(
    """^(?:(?:i\s+(?:spent|paid)|spent|paid|for|on|today|අද|இன்று)(?:\s+|$))+""", RegexOption.IGNORE_CASE
)
private val trailingFrame = Regex(
    """(?:^|\s)(?:today|ekata|ku|giya|spend panninen|ක්|වැය කළා|වියදම් කළා|செலவு செய்தேன்|செலவு)(?=\s*$)""",
    RegexOption.IGNORE_CASE
)

// Word boundaries include script marks so a short cue cannot match inside a different word.
internal fun bounded(pattern: String) =
    Regex("""(?<![\p{L}\p{M}])$pattern(?![\p{L}\p{M}])""", RegexOption.IGNORE_CASE)

internal fun categoryDescriptionKey(description: String): String =
    Normalizer.normalize(description, Normalizer.Form.NFC)
        .replace(whitespace, " ").trim().lowercase(Locale.ROOT)

internal fun parseExpenseText(input: String): ExpenseTextResult {
    if (input.length > MAX_EXPENSE_TEXT) return ExpenseTextResult.Clarify(ExpenseTextIssue.Unclear)
    val text = Normalizer.normalize(input, Normalizer.Form.NFC).replace(whitespace, " ").trim()
    if (text.any { Character.getType(it) == Character.CURRENCY_SYMBOL.toInt() && it != '₨' } ||
        foreignCurrency.containsMatchIn(text)
    ) return ExpenseTextResult.Clarify(ExpenseTextIssue.Currency)
    if (uncertain.containsMatchIn(text) || text.any { it in "?？%％=×÷~≈" }) {
        return ExpenseTextResult.Clarify(ExpenseTextIssue.Unclear)
    }

    val withoutCurrency = currencyMarkers.replace(text.replace('₨', ' '), " ").trim()
    // Convert digits only for matching, preserving offsets and the original description.
    val digits = withoutCurrency.map { c -> c.digitToIntOrNull()?.digitToChar() ?: c }.joinToString("")
    val matches = amountToken.findAll(digits).take(2).toList()
    if (matches.isEmpty()) return ExpenseTextResult.Clarify(ExpenseTextIssue.MissingAmount)
    if (matches.size > 1) return ExpenseTextResult.Clarify(ExpenseTextIssue.MultipleAmounts)
    val amount = matches.single()
    val start = amount.range.first
    val end = amount.range.last + 1
    val before = digits.getOrNull(start - 1)
    val after = digits.getOrNull(end)
    if (before?.isAttachedToAmount() == true || after?.isAttachedToAmount() == true ||
        before in listOf('.', ',') || after == ',' || digits.startsWith("..", end)
    ) return ExpenseTextResult.Clarify(ExpenseTextIssue.InvalidAmount)
    // A separated minus sign or slash can be a negative amount, date, or ratio.
    if (digits.substring(0, start).trimEnd().lastOrNull() in amountOperators ||
        digits.substring(end).trimStart().firstOrNull() in amountOperators
    ) return ExpenseTextResult.Clarify(ExpenseTextIssue.InvalidAmount)

    if (nonMoneySuffix.containsMatchIn(digits.substring(end))) {
        return ExpenseTextResult.Clarify(ExpenseTextIssue.Unclear)
    }
    val amountText = amount.value
    if (',' in amountText && !groupedAmount.matches(amountText)) {
        return ExpenseTextResult.Clarify(ExpenseTextIssue.InvalidAmount)
    }
    val minor = allowanceAmount(amountText.replace(",", ""))
        ?: return ExpenseTextResult.Clarify(ExpenseTextIssue.InvalidAmount)
    val description = listOf(withoutCurrency.substring(0, start), withoutCurrency.substring(end))
        .map(::cleanDescription).filter { it.isNotEmpty() }.joinToString(" ")
    if (description.none { it.isLetter() }) return ExpenseTextResult.Clarify(ExpenseTextIssue.MissingDescription)
    return ExpenseTextResult.Parsed(minor, description)
}

private val amountOperators = setOf('-', '+', '−', '–', '—', '/', '⁄', ':', '*')

private fun Char.isAttachedToAmount(): Boolean =
    isLetter() || Character.getType(this) in setOf(
        Character.NON_SPACING_MARK.toInt(), Character.COMBINING_SPACING_MARK.toInt(), Character.ENCLOSING_MARK.toInt()
    )

private fun cleanDescription(value: String): String {
    var text = value.trim { it.isWhitespace() || it in ".,;!()" }
    text = leadingFrame.replace(text, "")
    // Some expressions end with more than one framing term, such as “ක් වැය කළා”.
    while (trailingFrame.containsMatchIn(text)) text = trailingFrame.replace(text, "").trim()
    return text
}
