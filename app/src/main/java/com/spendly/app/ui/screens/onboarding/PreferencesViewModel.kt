package com.spendly.app.ui.screens.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spendly.app.data.preferences.*
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class PreferencesViewModel(
    application: Application,
    private val repository: SpendlyPreferences,
    private val synchronizeNotifications: ((PreferencesState, Boolean) -> Unit)? = null,
    private val onPreferencesChanged: (PreferencesState) -> Unit
) : AndroidViewModel(application) {
    constructor(application: Application) : this(
        application, SpendlyPreferences(application), { state, preserve ->
            ensureNotificationChannels(application, state.language)
            scheduleReminder(application, state, preserve)
            if (!state.notificationsEnabled || !state.budgetAlerts) clearBudgetNotice(application)
        }, {}
    )
    private val _saveError = MutableStateFlow(false)
    val saveError = _saveError.asStateFlow()
    val preferences = repository.state.retryWhen { error, _ ->
        if (error !is IOException) return@retryWhen false
        _saveError.value = true
        delay(1_000)
        true
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun move(from: SetupStep, to: SetupStep) = save { repository.move(from, to) }
    fun language(language: Language, setup: Boolean) = save { repository.setLanguage(language, setup) }
    fun allowance(value: Allowance?, setup: Boolean, done: () -> Unit = {}) = save {
        repository.saveAllowance(value, setup)
        done()
    }
    fun categories(value: Set<Category>, names: Set<String>, setup: Boolean, done: () -> Unit = {}) = save {
        repository.saveCategories(value, names, setup)
        done()
    }
    fun textSize(size: TextSize) = save { repository.setTextSize(size) }
    fun reminder(enabled: Boolean, hour: Int, setup: Boolean, minute: Int = 0, done: () -> Unit = {}) = save {
        repository.saveReminder(enabled, hour, setup, minute)
        done()
    }

    fun appearance(option: Appearance, enabled: Boolean) = save { repository.setAppearance(option, enabled) }
    fun showProgress(enabled: Boolean) = save { repository.showProgressOnHome(enabled) }
    fun showPenny(enabled: Boolean) = save { repository.showPennyOnHome(enabled) }
    fun pennyAssistant(enabled: Boolean) = save { repository.setPennyAssistant(enabled) }
    fun noSpend(day: java.time.LocalDate, checked: Boolean) = save {
        if (day == java.time.LocalDate.now()) repository.setNoSpend(day.toEpochDay(), checked)
    }
    fun categoryLearning(enabled: Boolean) = save { repository.setCategoryLearning(enabled) }
    fun forgetCategory(description: String) = save { repository.forgetCategory(description) }
    fun forgetAllCategories() = save { repository.forgetAllCategories() }
    suspend fun rememberCategory(description: String, categoryId: String) {
        try {
            repository.rememberCategory(description, categoryId)
        } catch (_: IOException) {
            _saveError.value = true
        }
    }
    fun notifications(enabled: Boolean) = save { repository.setNotifications(enabled) }
    fun budgetAlerts(enabled: Boolean) = save { repository.setBudgetAlerts(enabled) }
    fun markNoticesRead() = save { repository.markNoticesRead() }
    fun reconcileNotifications() { preferences.value?.let { synchronizeNotifications?.invoke(it, true) } }

    init {
        viewModelScope.launch {
            var previousTime: Pair<Int, Int>? = null
            preferences.filterNotNull().distinctUntilChangedBy { listOf(it.reminderEnabled, it.reminderHour, it.reminderMinute, it.notificationsEnabled, it.budgetAlerts, it.language) }.collect { value ->
                val time = value.reminderHour to value.reminderMinute
                synchronizeNotifications?.invoke(value, previousTime == null || previousTime == time)
                previousTime = time
                onPreferencesChanged(value)
            }
        }
    }

    private fun save(action: suspend () -> Unit) {
        viewModelScope.launch {
            _saveError.value = false
            try {
                action()
            } catch (_: IOException) {
                _saveError.value = true
            }
        }
    }
}
