package com.spendly.app.ui.screens.penny

import com.spendly.app.data.preferences.Appearance
import com.spendly.app.data.preferences.PreferencesState
import com.spendly.app.domain.penny.MAX_PENNY_QUESTION
import com.spendly.app.domain.penny.PennyAnswer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal val PreferencesState.canAskPenny: Boolean
    get() = pennyAssistantEnabled && Appearance.HideAmounts !in appearance

internal data class PennyMessage(val question: String, val answer: PennyAnswer? = null)
internal data class PennyConversationState(val messages: List<PennyMessage> = emptyList(), val busy: Boolean = false)

/** Holds only a bounded in-memory conversation. Owned and called on the UI thread. */
internal class PennyConversation(private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(PennyConversationState())
    val state = _state.asStateFlow()
    private var answerJob: Job? = null

    fun ask(raw: String, allowed: Boolean, calculate: suspend (String) -> PennyAnswer): Boolean {
        val question = raw.trim()
        if (!allowed || _state.value.busy || question.length !in 1..MAX_PENNY_QUESTION) return false
        val prefix = _state.value.messages.takeLast(11)
        _state.value = PennyConversationState(prefix + PennyMessage(question), busy = true)
        answerJob = scope.launch {
            val answer = try {
                calculate(question)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                PennyAnswer.Unavailable
            }
            ensureActive()
            _state.value = PennyConversationState(prefix + PennyMessage(question, answer))
        }
        return true
    }

    fun clear() {
        answerJob?.cancel()
        _state.value = PennyConversationState()
    }
}
