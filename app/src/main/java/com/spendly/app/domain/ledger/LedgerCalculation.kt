package com.spendly.app.domain.ledger

import com.spendly.app.data.preferences.Allowance
import com.spendly.app.data.preferences.Category
import com.spendly.app.data.preferences.Period
import java.math.BigInteger
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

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
        .distinctBy { Triple(it.categoryId, it.amountMinor, categoryDescriptionKey(it.note)) }.take(2).toList()
    return LedgerSummary(balance.takeIf { current.isNotEmpty() }, allowance, current.take(5), quickAdds)
}

internal fun suggestCategory(
    note: String,
    available: Set<String>,
    learned: Map<String, String> = emptyMap()
): String? {
    val description = categoryDescriptionKey(note)
    if (description.isBlank()) return null
    learned[description]?.takeIf { it in available }?.let { return it }
    return categoryRules.filter { (id, rule) ->
        id in available && rule.containsMatchIn(description)
    }.singleOrNull()?.first
}

private val categoryRules = listOf(
    Category.Food to listOf("lunch", "dinner", "breakfast", "tea", "coffee", "meal", "groceries", "rice",
        "කෑම", "කෑමට", "ආහාර", "ආහාරයට", "තේ", "බත්", "உணவு", "உணவுக்கு", "தேநீர்", "சாப்பாடு", "சாப்பாட்டுக்கு"),
    Category.Transport to listOf("bus", "train", "fuel", "taxi", "tuk tuk", "tuktuk", "petrol",
        "බස්", "දුම්රිය", "ඉන්ධන", "பஸ்", "பேருந்து", "ரயில்", "பெட்ரோல்"),
    Category.Shopping to listOf("clothes", "shoes", "shopping", "ඇඳුම්", "සපත්තු", "உடை", "ஆடை"),
    Category.Bills to listOf("electricity", "internet", "water bill", "phone bill", "විදුලි", "විදුලිය", "මීටර",
        "மின்சாரம்", "மின் கட்டணம்", "இணையம்"),
    Category.Education to listOf("tuition", "book", "books", "school", "පොත්", "පන්තිය", "புத்தகம்", "பள்ளி"),
    Category.Health to listOf("pharmacy", "medicine", "doctor", "බෙහෙත්", "වෛද්‍ය", "மருந்து", "மருத்துவர்"),
    Category.Fun to listOf("cinema", "movie", "concert", "චිත්‍රපට", "චිත්‍රපටය", "திரைப்படம்", "சினிமா")
).map { (category, phrases) ->
    category.ledgerId() to bounded(phrases.joinToString("|", "(?:", ")") { Regex.escape(it) })
}
