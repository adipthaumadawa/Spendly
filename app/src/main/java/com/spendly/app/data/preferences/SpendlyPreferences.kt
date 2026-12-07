package com.spendly.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import com.spendly.app.domain.ledger.categoryDescriptionKey

internal enum class Language(val tag: String) { English("en"), Sinhala("si"), Tamil("ta") }
internal enum class Period { Monthly, Weekly, Custom }
internal enum class SetupStep { Language, Welcome, Allowance, Categories, Reminder, Companion, Complete }
internal enum class TextSize(val factor: Float) { Small(0.9f), Medium(1f), Large(1.15f) }
internal enum class Appearance { Dark, HighContrast, ReduceMotion, Simple, HideAmounts }
internal enum class Category { Food, Transport, Shopping, Bills, Education, Health, Fun, Other }

internal data class Allowance(val minor: Long, val period: Period, val days: Int? = null)

internal data class ProgressPreferences(
    val showOnHome: Boolean = false,
    val showPenny: Boolean = false,
    val noSpendDays: Set<Long> = emptySet()
)

internal data class PreferencesState(
    val step: SetupStep = SetupStep.Language,
    val language: Language = Language.English,
    val allowance: Allowance? = null,
    val categories: Set<Category> = setOf(Category.Food, Category.Transport, Category.Shopping, Category.Bills),
    val customCategories: Set<String> = emptySet(),
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val textSize: TextSize = TextSize.Medium,
    val reminderMinute: Int = 0,
    val notificationsEnabled: Boolean = true,
    val budgetAlerts: Boolean = false,
    val appearance: Set<Appearance> = emptySet(),
    val notices: List<SpendlyNotice> = emptyList(),
    val progress: ProgressPreferences = ProgressPreferences(),
    val categoryLearning: Boolean = false,
    val learnedCategories: Map<String, String> = emptyMap(),
    val pennyAssistantEnabled: Boolean = false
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
            reminderHour = data[hour]?.takeIf { it in 0..23 } ?: 20,
            textSize = data[size].enumOr(TextSize.Medium),
            reminderMinute = data[minute]?.takeIf { it in 0..59 } ?: 0,
            notificationsEnabled = data[notifications] ?: true,
            budgetAlerts = data[budgets] ?: false,
            appearance = Appearance.entries.filter { it.name in data[appearance].orEmpty() }.toSet(),
            notices = data[inbox].orEmpty().mapNotNull(::decodeNotice)
                .sortedWith(compareByDescending<SpendlyNotice> { it.timestamp }.thenBy { it.key }).take(40),
            progress = ProgressPreferences(
                showOnHome = data[homeProgress] ?: false,
                showPenny = data[penny] ?: false,
                noSpendDays = data[checkIns].orEmpty().mapNotNull { it.toLongOrNull() }
                    .filter { it in earliestCheckIn..latestCheckIn }.toSet()
            ),
            pennyAssistantEnabled = data[assistantEnabled] ?: false,
            categoryLearning = data[learningEnabled] ?: false,
            learnedCategories = data[categoryMemory].orEmpty().mapNotNull { rule ->
                val separator = rule.indexOf('\n')
                if (separator <= 0 || separator == rule.lastIndex) null
                else rule.substring(separator + 1) to rule.substring(0, separator)
            }.toMap()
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

    suspend fun saveReminder(enabled: Boolean, value: Int, duringSetup: Boolean, minutes: Int = 0) {
        require(value in 0..23 && minutes in 0..59)
        val update: MutablePreferences.() -> Unit = {
            this[reminder] = enabled
            this[hour] = value
            this[minute] = minutes
        }
        if (duringSetup) move(SetupStep.Reminder, SetupStep.Companion, update)
        else store.edit { it.update() }
    }

    suspend fun setTextSize(value: TextSize) {
        store.edit { it[size] = value.name }
    }

    suspend fun setAppearance(option: Appearance, enabled: Boolean) {
        store.edit { data ->
            val current = data[appearance].orEmpty()
            data[appearance] = if (enabled) current + option.name else current - option.name
        }
    }

    suspend fun showProgressOnHome(enabled: Boolean) { store.edit { it[homeProgress] = enabled } }
    suspend fun showPennyOnHome(enabled: Boolean) { store.edit { it[penny] = enabled } }
    suspend fun setPennyAssistant(enabled: Boolean) { store.edit { it[assistantEnabled] = enabled } }

    suspend fun setNoSpend(day: Long, value: Boolean) {
        require(day in earliestCheckIn..latestCheckIn)
        store.edit { data ->
            val current = data[checkIns].orEmpty()
            data[checkIns] = if (value) current + day.toString() else current - day.toString()
        }
    }

    suspend fun setCategoryLearning(enabled: Boolean) { store.edit { it[learningEnabled] = enabled } }

    suspend fun rememberCategory(description: String, categoryId: String) {
        val key = categoryDescriptionKey(description)
        if (key.isBlank() || key.length > 500 || categoryId.isBlank() || '\n' in categoryId) return
        store.edit { data ->
            if (data[learningEnabled] == true) {
                val remaining = data[categoryMemory].orEmpty().filterNot { it.substringAfter('\n') == key }
                data[categoryMemory] = (remaining + "$categoryId\n$key").toSet()
            }
        }
    }

    suspend fun forgetCategory(description: String) {
        val key = categoryDescriptionKey(description)
        store.edit { data ->
            data[categoryMemory] = data[categoryMemory].orEmpty().filterNot { it.substringAfter('\n') == key }.toSet()
        }
    }

    suspend fun forgetAllCategories() { store.edit { it.remove(categoryMemory) } }

    suspend fun setNotifications(enabled: Boolean) { store.edit { it[notifications] = enabled } }
    suspend fun setBudgetAlerts(enabled: Boolean) { store.edit { it[budgets] = enabled } }

    suspend fun recordNotice(notice: SpendlyNotice): Boolean {
        var accepted = false
        store.edit { data ->
            if (data[notifications] == false) return@edit
            if (notice.kind == NoticeKind.Daily && data[reminder] != true) return@edit
            if (notice.kind != NoticeKind.Daily && data[budgets] != true) return@edit
            val events = data[inbox].orEmpty().mapNotNull(::decodeNotice)
                .filter { it.day >= notice.day - 40 }
            if (events.any { it.key == notice.key && it.kind.priority >= notice.kind.priority }) return@edit
            data[inbox] = (events + notice).map(SpendlyNotice::encode).toSet()
            accepted = true
        }
        return accepted
    }

    suspend fun markNoticesRead() {
        store.edit { data ->
            data[inbox] = data[inbox].orEmpty().mapNotNull(::decodeNotice)
                .map { it.copy(read = true).encode() }.toSet()
        }
    }

    private companion object {
        val earliestCheckIn = java.time.LocalDate.MIN.toEpochDay()
        val latestCheckIn = java.time.LocalDate.MAX.toEpochDay()
        val homeProgress = booleanPreferencesKey("show_progress_on_home")
        val penny = booleanPreferencesKey("show_penny_on_home")
        val assistantEnabled = booleanPreferencesKey("penny_assistant_enabled")
        val checkIns = stringSetPreferencesKey("no_spend_check_ins")
        val step = stringPreferencesKey("setup_step")
        val language = stringPreferencesKey("language")
        val minor = longPreferencesKey("allowance_minor")
        val period = stringPreferencesKey("allowance_period")
        val days = intPreferencesKey("allowance_days")
        val categories = stringSetPreferencesKey("categories")
        val custom = stringSetPreferencesKey("custom_categories")
        val reminder = booleanPreferencesKey("reminder")
        val hour = intPreferencesKey("reminder_hour")
        val minute = intPreferencesKey("reminder_minute")
        val learningEnabled = booleanPreferencesKey("category_learning_enabled")
        val categoryMemory = stringSetPreferencesKey("approved_category_preferences")
        val notifications = booleanPreferencesKey("notifications_enabled")
        val budgets = booleanPreferencesKey("budget_alerts")
        val appearance = stringSetPreferencesKey("appearance")
        val inbox = stringSetPreferencesKey("notification_inbox")
        val size = stringPreferencesKey("text_size")
    }
}

private inline fun <reified T : Enum<T>> String?.enumOr(default: T): T =
    enumValues<T>().firstOrNull { it.name == this } ?: default
