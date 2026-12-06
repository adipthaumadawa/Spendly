package com.spendly.app.domain.ledger

import org.junit.Assert.*
import org.junit.Test

class ExpenseTextTest {
    @Test
    fun extractsAmountsAndDescriptionsInAllSupportedScripts() {
        assertParsed("Bus fare 80", 8000, "Bus fare")
        assertParsed("Spent Rs. 250 on lunch", 25000, "lunch")
        assertParsed("බස් ගාස්තු 80", 8000, "බස් ගාස්තු")
        assertParsed("කෑමට රුපියල් 250", 25000, "කෑමට")
        assertParsed("பஸ் கட்டணம் ௮௦", 8000, "பஸ் கட்டணம்")
        assertParsed("கட்டணம் ரூ.80.50", 8050, "கட்டணம்")
        assertParsed("tea LKR1,200.05", 120005, "tea")
        assertParsed("Paid Rs. 12,34,567.89 for tuition", 123456789, "tuition")
    }

    @Test
    fun parsesPrototypeMixedLanguageExamples() {
        assertParsed("Spent 450 on lunch today", 45000, "lunch")
        assertParsed("අද දිවා ආහාරයට 450 ක් වැය කළා", 45000, "දිවා ආහාරයට")
        assertParsed("இன்று மதிய உணவுக்கு 450 செலவு செய்தேன்", 45000, "மதிய உணவுக்கு")
        assertParsed("Lunch ekata 500 giya", 50000, "Lunch")
        assertParsed("Lunch ku 500 rupees spend panninen", 50000, "Lunch")
    }

    @Test
    fun rejectsIncompleteAmbiguousAndUnsupportedMoneyExpressions() {
        val cases = mapOf(
            "bus fare" to ExpenseTextIssue.MissingAmount,
            "Rs. 250" to ExpenseTextIssue.MissingDescription,
            "bus 80 and lunch 250" to ExpenseTextIssue.MultipleAmounts,
            "bus 80 or 90" to ExpenseTextIssue.Unclear,
            "around 250 lunch" to ExpenseTextIssue.Unclear,
            "bus 80 yesterday" to ExpenseTextIssue.Unclear,
            "lunch 250 cents" to ExpenseTextIssue.Unclear,
            "bus tickets 2 people" to ExpenseTextIssue.Unclear,
            "did not spend 80 on lunch" to ExpenseTextIssue.Unclear,
            "bus 80%" to ExpenseTextIssue.Unclear,
            "received salary 250" to ExpenseTextIssue.Unclear,
            "bus 80 each" to ExpenseTextIssue.Unclear,
            "bus -80" to ExpenseTextIssue.InvalidAmount,
            "bus − 80" to ExpenseTextIssue.InvalidAmount,
            "bus 0" to ExpenseTextIssue.InvalidAmount,
            "tea 1.001" to ExpenseTextIssue.InvalidAmount,
            "tea 25,00" to ExpenseTextIssue.InvalidAmount,
            "tea .50" to ExpenseTextIssue.InvalidAmount,
            "tea 50k" to ExpenseTextIssue.InvalidAmount,
            "tea 50," to ExpenseTextIssue.InvalidAmount,
            "tea ₹250" to ExpenseTextIssue.Currency,
            "tea USD250" to ExpenseTextIssue.Currency,
            "tea 92233720368547758.08" to ExpenseTextIssue.InvalidAmount
        )
        cases.forEach { (input, expected) -> assertEquals(input, ExpenseTextResult.Clarify(expected), parseExpenseText(input)) }
        assertParsed("tea 92233720368547758.07", Long.MAX_VALUE, "tea")
    }

    @Test
    fun suggestionsRequireOneRuleOrAnExplicitAvailablePreference() {
        val food = "preset:food"
        val transport = "preset:transport"
        val available = setOf(food, transport)
        assertEquals(food, suggestCategory("කෑමට", available))
        assertEquals(food, suggestCategory("மதிய உணவுக்கு", available))
        assertEquals(transport, suggestCategory("பஸ் fare", available))
        assertEquals(transport, suggestCategory("බස් ගාස්තු", available))
        assertNull(suggestCategory("business", available))
        assertNull(suggestCategory("bus and lunch", available))
        assertNull(suggestCategory("something", available))
        assertEquals(food, suggestCategory(" BUS   FARE ", available, mapOf("bus fare" to food)))
        assertEquals(transport, suggestCategory("bus fare", available, mapOf("bus fare" to "custom:removed")))
    }

    private fun assertParsed(text: String, minor: Long, description: String) {
        assertEquals(text, ExpenseTextResult.Parsed(minor, description), parseExpenseText(text))
    }
}
