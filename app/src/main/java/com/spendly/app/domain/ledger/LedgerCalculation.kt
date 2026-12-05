package com.spendly.app.domain.ledger

import com.spendly.app.data.preferences.Allowance
import com.spendly.app.data.preferences.Category
import com.spendly.app.data.preferences.Period
import java.math.BigInteger
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale

internal data class AllowanceStatus(
    val period: Period,
    val limitMinor: Long,
    val spentMinor: BigInteger,
    val remainingMinor: BigInteger,
    val usedPercent: BigInteger
)

internal data class LedgerSummary(
    val balance: BigInteger? = null,
    val allowance: AllowanceStatus? = null,
    val recent: List<LedgerRecord> = emptyList(),
    val quickAdds: List<LedgerRecord> = emptyList()
)

internal fun allowanceStart(plan: Allowance, today: LocalDate): LocalDate = when (plan.period) {
    Period.Monthly -> today.withDayOfMonth(1)
    Period.Weekly -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    Period.Custom -> today.minusDays((plan.days ?: 1).toLong() - 1)
}

internal fun ledgerSummary(records: List<LedgerRecord>, plan: Allowance?, today: LocalDate): LedgerSummary {
    val end = today.toEpochDay()
    val current = records.filter { it.date <= end }
    var balance = BigInteger.ZERO
    var spending = BigInteger.ZERO
    val start = plan?.let { allowanceStart(it, today).toEpochDay() }
    for (record in current) {
        val amount = BigInteger.valueOf(record.amountMinor)
        if (record.kind == TransactionKind.Income) balance += amount
        else {
            balance -= amount
            if (start != null && record.date >= start) spending += amount
        }
    }
    val allowance = plan?.takeIf { it.minor > 0 }?.let {
        val limit = BigInteger.valueOf(it.minor)
        AllowanceStatus(it.period, it.minor, spending, limit - spending,
            spending * BigInteger.valueOf(100) / limit)
    }
    val quickAdds = current.asSequence().filter { it.kind == TransactionKind.Expense }
        .distinctBy { Triple(it.categoryId, it.amountMinor, normalizedNote(it.note)) }.take(2).toList()
    return LedgerSummary(balance.takeIf { current.isNotEmpty() }, allowance, current.take(5), quickAdds)
}

private fun normalizedNote(note: String): String = note.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

internal fun suggestCategory(
    note: String,
    history: List<LedgerRecord>,
    available: Set<String>,
    excluding: String
): String? {
    val normalized = normalizedNote(note)
    if (normalized.isBlank()) return null
    history.firstOrNull {
        it.id != excluding && it.kind == TransactionKind.Expense && it.categoryId in available &&
            normalizedNote(it.note) == normalized
    }?.categoryId?.let { return it }
    return categoryRules.firstOrNull { (category, phrases) ->
        category.ledgerId() in available && phrases.any { phrase ->
            if (phrase.all { it in 'a'..'z' || it == ' ' }) {
                Regex("(?<![a-z])" + Regex.escape(phrase) + "(?![a-z])").containsMatchIn(normalized)
            } else normalized.contains(phrase)
        }
    }?.first?.ledgerId()
}

private val categoryRules = listOf(
    Category.Food to listOf("lunch", "tea", "coffee", "meal", "groceries", "කෑම", "තේ", "உணவு", "தேநீர்"),
    Category.Transport to listOf("bus", "train", "fuel", "taxi", "බස්", "දුම්රිය", "பேருந்து", "ரயில்"),
    Category.Shopping to listOf("clothes", "shoes", "shopping", "ඇඳුම්", "உடை"),
    Category.Bills to listOf("electricity", "internet", "water bill", "විදුලි", "மின்சாரம்"),
    Category.Education to listOf("tuition", "book", "school", "පොත්", "புத்தகம்"),
    Category.Health to listOf("pharmacy", "medicine", "doctor", "බෙහෙත්", "மருந்து"),
    Category.Fun to listOf("cinema", "movie", "concert", "චිත්‍රපට", "திரைப்படம்")
)
