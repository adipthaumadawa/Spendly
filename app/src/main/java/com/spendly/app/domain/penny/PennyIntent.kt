package com.spendly.app.domain.penny

import com.spendly.app.data.preferences.Category
import com.spendly.app.domain.ledger.*
import java.text.Normalizer
import java.util.Locale

internal const val MAX_PENNY_QUESTION = 240
internal enum class PennyPeriod(val report: ReportPeriod) {
    Today(ReportPeriod.Daily), Week(ReportPeriod.Weekly), Month(ReportPeriod.Monthly), LastMonth(ReportPeriod.Monthly)
}

internal sealed interface PennyIntent {
    data class Spending(val period: PennyPeriod, val category: Category? = null) : PennyIntent
    data class Breakdown(val period: PennyPeriod, val categories: List<Category> = emptyList()) : PennyIntent
    data class Budgets(val period: BudgetPeriod? = null, val category: Category? = null) : PennyIntent
    data object Savings : PennyIntent
    data object MonthComparison : PennyIntent
    data class ExpenseDraft(val text: String) : PennyIntent
    data object Clarify : PennyIntent
}

/** Replaceable interpretation boundary. Ledger data stays in the local calculation layer. */
internal fun interface PennyIntentProvider {
    fun interpret(question: String): PennyIntent
}

private val recordPrefix = Regex(
    """^(?:(?:please )?(?:record|log|add)(?: an? expense)?|වියදම සටහන් කරන්න|செலவைப் பதிவு செய்)[: ]+""", RegexOption.IGNORE_CASE
)
private val unsupported = bounded(
    """(?:income|earnings?|salary|investment[s]?|stocks?|invest|afford|buy|forecast|predict|loan[s]?|delete|remove|edit|change|transfer|withdraw|tomorrow|future|yesterday|last week|next week|next month|this year|last year|january|february|march|april|may|june|july|august|september|october|november|december|monday|tuesday|wednesday|thursday|friday|saturday|sunday|all time|this quarter|last quarter|ඊයේ|හෙට|පසුගිය සතිය|ලබන මාසය|ආදායම|முதலீடு|நேற்று|நாளை|கடந்த வாரம்|அடுத்த மாதம்|வருமானம்)"""
)
private val budgetWords = bounded("""(?:budget|budgets|අයවැය|අයවැයෙන්|வரவு செலவு|பட்ஜெட்)""")
private val savingsWords = bounded("""(?:saved|savings|save|goal progress|ඉතිරි කළ|ඉතිරි කර|ඉතිරිකිරීම්|සේවින්ග්ස්|சேமிப்பு|சேமித்த|சேமித்துள்ளேன்)""")
private val spendWords = bounded("""(?:spend|spent|spending|expenses?|money go|costs?|වියදම්|වැය|ගිය|செலவு|செலவிட்டேன்|செலவழித்தேன்|செலவுகள்|செலவுச்)""")
private val breakdownWords = bounded("""(?:most|top|breakdown|where|which category|summary|summari[sz]e|වැඩිපුර|වැඩිම|සාරාංශය|அதிகம்|அதிகமாக|சுருக்கம்|எங்கே)""")
private val comparison = bounded("""(?:compare|comparison|versus|vs\.?|සසඳන්න|සංසන්දනය|ஒப்பிடு|ஒப்பிடவும்)""")
private val conjunction = bounded("""(?:and|සහ|மற்றும்)""")
private val alternate = bounded("""(?:or|either|හෝ|அல்லது)""")
private val unknownEnglishFilter = Regex("""\b(?:on|for|in)\s+(.+?)[?.!]*$""")
private val budgetForecast = bounded("""(?:set|increase|reduce|can i|should i|need to)""")
private val periods = mapOf(
    PennyPeriod.Today to bounded("""(?:today|අද|இன்று|indru|ada)"""),
    PennyPeriod.Week to bounded("""(?:this week|week|weekly|මේ සතියේ|මේ සතිය|සතිය|இந்த வாரம்|இந்த வாரச்|வாரம்)"""),
    PennyPeriod.Month to bounded("""(?:this month|month to date|monthly|මේ මාසයේ|මේ මාසය|මෙම මාසයේ|இந்த மாதம்|இம்மாதம்)"""),
    PennyPeriod.LastMonth to bounded("""(?:last month|previous month|පසුගිය මාසයේ|පසුගිය මාසය|கடந்த மாதம்|போன மாதம்)""")
)
private val categoryWords = mapOf(
    Category.Food to bounded("""(?:food|meals?|lunch|groceries|කෑම|ආහාර|உணவு|சாப்பாடு|kama)"""),
    Category.Transport to bounded("""(?:transport|transit|bus|travel|ගමන්|ප්‍රවාහන|போக்குவரத்து|பேருந்து)"""),
    Category.Shopping to bounded("""(?:shopping|සාප්පු|ஷாப்பிங்)"""),
    Category.Bills to bounded("""(?:bills?|බිල්පත්|බිල්|கட்டணங்கள்)"""),
    Category.Education to bounded("""(?:education|අධ්‍යාපන|கல்வி)"""),
    Category.Health to bounded("""(?:health|සෞඛ්‍ය|சுகாதாரம்)"""),
    Category.Fun to bounded("""(?:fun|entertainment|විනෝද|பொழுதுபோக்கு)"""),
    Category.Other to bounded("""(?:other category|වෙනත්|மற்றவை)""")
)

internal object LocalPennyInterpreter : PennyIntentProvider {
    override fun interpret(question: String): PennyIntent {
        if (question.isBlank() || question.length > MAX_PENNY_QUESTION) return PennyIntent.Clarify
        val normalized = Normalizer.normalize(question, Normalizer.Form.NFC)
            .trim().replace(Regex("""[\s\p{Z}]+"""), " ")
        recordPrefix.find(normalized)?.let { prefix ->
            val draft = normalized.substring(prefix.range.last + 1)
            return if (parseExpenseText(draft) is ExpenseTextResult.Parsed) PennyIntent.ExpenseDraft(draft)
            else PennyIntent.Clarify
        }
        val text = normalized.lowercase(Locale.ROOT)
        if (unsupported.containsMatchIn(text) || alternate.containsMatchIn(text) || text.any(Char::isDigit)) {
            return PennyIntent.Clarify
        }
        val selected = periods.filterValues { it.containsMatchIn(text) }.keys
        val categories = categoryWords.filterValues { it.containsMatchIn(text) }.keys.toList()
        val budget = budgetWords.containsMatchIn(text)
        val savings = savingsWords.containsMatchIn(text)
        val comparing = comparison.containsMatchIn(text)
        val spending = spendWords.containsMatchIn(text)
        val filter = unknownEnglishFilter.find(text)?.groupValues?.get(1)
        if ((budget || spending) && categories.isEmpty() && filter != null &&
            periods.values.none { it.matches(filter) }) return PennyIntent.Clarify
        if (savings && (budget || spending)) return PennyIntent.Clarify
        if (comparing && !budget && !savings && categories.isEmpty() &&
            selected == setOf(PennyPeriod.Month, PennyPeriod.LastMonth)) return PennyIntent.MonthComparison
        if (selected.size > 1 || (!comparing && conjunction.containsMatchIn(text))) return PennyIntent.Clarify
        val period = selected.singleOrNull()
        if (budget) {
            if (period == PennyPeriod.Today || period == PennyPeriod.LastMonth || categories.size > 1 ||
                comparing || budgetForecast.containsMatchIn(text)) return PennyIntent.Clarify
            return PennyIntent.Budgets(period?.let {
                if (it == PennyPeriod.Week) BudgetPeriod.Weekly else BudgetPeriod.Monthly
            }, categories.singleOrNull())
        }
        if (savings) {
            return if (period == null && categories.isEmpty() && !comparing && !budgetForecast.containsMatchIn(text)) {
                PennyIntent.Savings
            } else PennyIntent.Clarify
        }
        val scope = period ?: PennyPeriod.Month
        if (comparing) return if (categories.size == 2) PennyIntent.Breakdown(scope, categories) else PennyIntent.Clarify
        if (breakdownWords.containsMatchIn(text) && categories.isEmpty() && (spending || period != null)) {
            return PennyIntent.Breakdown(scope)
        }
        if (spending && categories.size <= 1) {
            return PennyIntent.Spending(scope, categories.singleOrNull())
        }
        return PennyIntent.Clarify
    }
}
