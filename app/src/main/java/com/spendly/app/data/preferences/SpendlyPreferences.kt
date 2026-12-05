package com.spendly.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

internal enum class Language(val tag: String) { English("en"), Sinhala("si"), Tamil("ta") }
internal enum class Period { Monthly, Weekly, Custom }
internal enum class SetupStep { Language, Welcome, Allowance, Categories, Reminder, Companion, Complete }
internal enum class TextSize(val factor: Float) { Small(0.9f), Medium(1f), Large(1.15f) }
internal enum class Category { Food, Transport, Shopping, Bills, Education, Health, Fun, Other }

internal data class Allowance(val minor: Long, val period: Period, val days: Int? = null)

internal data class PreferencesState(
    val step: SetupStep = SetupStep.Language,
    val language: Language = Language.English,
    val allowance: Allowance? = null,
    val categories: Set<Category> = setOf(Category.Food, Category.Transport, Category.Shopping, Category.Bills),
    val customCategories: Set<String> = emptySet(),
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val textSize: TextSize = TextSize.Medium
)

private val Context.spendlyStore by preferencesDataStore("spendly_preferences")

internal class SpendlyPreferences(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.spendlyStore)

    val state = store.data.map { data ->
        PreferencesState(
            step = data[step].enumOr(SetupStep.Language),
            language = data[language].enumOr(Language.English),
            allowance = data[minor]?.let { Allowance(it, data[period].enumOr(Period.Monthly), data[days]) },
            categories = data[categories]?.mapNotNull { saved ->
                Category.entries.firstOrNull { it.name == saved }
            }?.toSet() ?: PreferencesState().categories,
            customCategories = data[custom].orEmpty(),
            reminderEnabled = data[reminder] ?: false,
            reminderHour = data[hour]?.takeIf { it in 19..21 } ?: 20,
            textSize = data[size].enumOr(TextSize.Medium)
        )
    }

    suspend fun move(expected: SetupStep, next: SetupStep, update: MutablePreferences.() -> Unit = {}) {
        store.edit { data ->
            if (data[step].enumOr(SetupStep.Language) == expected) {
                data.update()
                data[step] = next.name
            }
        }
    }

    suspend fun setLanguage(value: Language, duringSetup: Boolean) {
        if (duringSetup) move(SetupStep.Language, SetupStep.Welcome) { this[language] = value.name }
        else store.edit { it[language] = value.name }
    }

    suspend fun saveAllowance(value: Allowance?, duringSetup: Boolean) {
        val update: MutablePreferences.() -> Unit = {
            if (value == null) {
                remove(minor)
                remove(period)
                remove(days)
            } else {
                this[minor] = value.minor
                this[period] = value.period.name
                if (value.days == null) remove(days) else this[days] = value.days
            }
        }
        if (duringSetup) move(SetupStep.Allowance, SetupStep.Categories, update)
        else store.edit { it.update() }
    }

    suspend fun saveCategories(value: Set<Category>, names: Set<String>, duringSetup: Boolean) {
        val update: MutablePreferences.() -> Unit = {
            this[categories] = value.map { it.name }.toSet()
            this[custom] = names
        }
        if (duringSetup) move(SetupStep.Categories, SetupStep.Reminder, update)
        else store.edit { it.update() }
    }

    suspend fun saveReminder(enabled: Boolean, value: Int, duringSetup: Boolean) {
        val update: MutablePreferences.() -> Unit = {
            this[reminder] = enabled
            this[hour] = value
        }
        if (duringSetup) move(SetupStep.Reminder, SetupStep.Companion, update)
        else store.edit { it.update() }
    }

    suspend fun setTextSize(value: TextSize) {
        store.edit { it[size] = value.name }
    }

    private companion object {
        val step = stringPreferencesKey("setup_step")
        val language = stringPreferencesKey("language")
        val minor = longPreferencesKey("allowance_minor")
        val period = stringPreferencesKey("allowance_period")
        val days = intPreferencesKey("allowance_days")
        val categories = stringSetPreferencesKey("categories")
        val custom = stringSetPreferencesKey("custom_categories")
        val reminder = booleanPreferencesKey("reminder")
        val hour = intPreferencesKey("reminder_hour")
        val size = stringPreferencesKey("text_size")
    }
}

private inline fun <reified T : Enum<T>> String?.enumOr(default: T): T =
    enumValues<T>().firstOrNull { it.name == this } ?: default
