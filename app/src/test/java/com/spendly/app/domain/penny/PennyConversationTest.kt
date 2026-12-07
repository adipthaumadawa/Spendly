package com.spendly.app.domain.penny

import com.spendly.app.data.preferences.Appearance
import com.spendly.app.data.preferences.PreferencesState
import com.spendly.app.ui.screens.penny.PennyConversation
import com.spendly.app.ui.screens.penny.canAskPenny
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test

class PennyConversationTest {
    @Test
    fun requiresOptInAndBlocksHiddenAmountsEvenWhenCategoryLearningIsEnabled() {
        val optedIn = PreferencesState(pennyAssistantEnabled = true)
        assertFalse(PreferencesState(categoryLearning = true).canAskPenny)
        assertTrue(optedIn.canAskPenny)
        assertFalse(optedIn.copy(appearance = setOf(Appearance.HideAmounts)).canAskPenny)
    }

    @Test
    fun clearCancelsPendingAnswerAndConversationHasBoundedHistory() = runBlocking {
        val chat = PennyConversation(this)
        assertFalse(chat.ask("secret", false) { error("Privacy gate failed") })
        val answer = CompletableDeferred<PennyAnswer>()
        assertTrue(chat.ask("Question", true) { answer.await() })
        assertTrue(chat.state.value.busy)
        assertFalse(chat.ask("Duplicate", true) { error("Duplicate request") })
        yield()
        chat.clear()
        answer.complete(PennyAnswer.Clarify)
        yield()
        assertTrue(chat.state.value.messages.isEmpty())
        repeat(14) { index ->
            assertTrue(chat.ask("Question $index", true) { PennyAnswer.Clarify })
            yield()
        }
        assertEquals(12, chat.state.value.messages.size)
        assertEquals("Question 2", chat.state.value.messages.first().question)
        chat.clear()
        assertTrue(chat.state.value.messages.isEmpty())
    }
}
