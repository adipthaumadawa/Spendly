package com.spendly.app.data.voice

import android.speech.SpeechRecognizer
import com.spendly.app.domain.ledger.ExpenseTextIssue
import com.spendly.app.domain.ledger.ExpenseTextResult
import com.spendly.app.domain.ledger.parseExpenseText
import org.junit.Assert.*
import org.junit.Test

class VoiceResultsTest {
    @Test
    fun keepsDistinctHypothesesForMultilingualReview() {
        val heard = speechAlternatives(listOf(" ", " Bus fare 80 ", "Bus fare 80", "කෑමට රුපියල් 250", "பஸ் கட்டணம் 90",
            "fourth alternative", "x".repeat(501)))
        assertEquals(listOf("Bus fare 80", "කෑමට රුපියල් 250", "பஸ் கட்டணம் 90"), heard)
        assertEquals(listOf(8000L, 25000L, 9000L), heard.map { (parseExpenseText(it) as ExpenseTextResult.Parsed).amountMinor })
    }

    @Test
    fun ambiguousAmountsAndWordsRequireEditing() {
        assertEquals(ExpenseTextResult.Clarify(ExpenseTextIssue.MultipleAmounts), parseExpenseText("Bus fare 80 90"))
        assertEquals(ExpenseTextResult.Clarify(ExpenseTextIssue.MissingAmount), parseExpenseText("Paid eighty rupees for bus fare"))
        assertTrue(speechAlternatives(listOf(" ", "x".repeat(501))).isEmpty())
    }

    @Test
    fun choosesAnInstalledLanguageVariantWithoutSwitchingLanguages() {
        assertEquals("en-LK", matchingSpeechLanguage("en-LK", listOf("en-US", "en-LK")))
        assertEquals("ta-IN", matchingSpeechLanguage("ta-LK", listOf("en-US", "ta-IN")))
        assertNull(matchingSpeechLanguage("si-LK", listOf("en-US", "ta-IN")))
    }

    @Test
    fun mapsRecognitionFailuresToActionableStates() {
        assertEquals(VoiceError.Permission, voiceError(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS))
        assertEquals(VoiceError.NoSpeech, voiceError(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
        assertEquals(VoiceError.Language, voiceError(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED))
        assertEquals(VoiceError.ModelMissing, voiceError(SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE))
        assertEquals(VoiceError.Network, voiceError(SpeechRecognizer.ERROR_NETWORK_TIMEOUT))
        assertEquals(VoiceError.Audio, voiceError(SpeechRecognizer.ERROR_AUDIO))
        assertEquals(VoiceError.Failed, voiceError(SpeechRecognizer.ERROR_CLIENT))
    }
}
