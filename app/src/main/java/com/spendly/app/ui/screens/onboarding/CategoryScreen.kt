package com.spendly.app.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.data.preferences.Category
import com.spendly.app.data.preferences.PreferencesState

private val labels = listOf(
    R.string.food, R.string.transport, R.string.shopping, R.string.bills,
    R.string.education, R.string.health, R.string.fun_category, R.string.other
)

private val CategoryNamesSaver = listSaver<List<String>, String>(save = { it }, restore = { it.toList() })

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryScreen(
    initial: PreferencesState,
    setup: Boolean,
    onBack: () -> Unit,
    onSave: (Set<Category>, Set<String>) -> Unit
) {
    var selected by rememberSaveable { mutableIntStateOf(initial.categories.fold(0) { bits, c -> bits or (1 shl c.ordinal) }) }
    var custom by rememberSaveable(stateSaver = CategoryNamesSaver) { mutableStateOf(initial.customCategories.sorted()) }
    var excluded by rememberSaveable(stateSaver = CategoryNamesSaver) { mutableStateOf(emptyList()) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    val back = { if (editing) editing = false else onBack() }
    val names = labels.map { stringResource(it) }
    BackHandler(editing, onBack = back)

    SetupScreen(12.dp) {
        SetupBack(back)
        if (setup) Text(stringResource(R.string.setup_step, 2), style = MaterialTheme.typography.bodySmall)
        if (editing) {
            val normalized = name.trim()
            val valid = normalized.isNotEmpty() && (names + custom).none { it.equals(normalized, ignoreCase = true) }
            SetupHeading(stringResource(R.string.create_category))
            SetupDescription(stringResource(R.string.create_category_hint))
            OutlinedTextField(
                name, { if (it.length <= 24) name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.category_name)) },
                supportingText = { Text(stringResource(R.string.category_name_limit)) },
                singleLine = true
            )
            SetupAction(stringResource(R.string.add_category), {
                custom = custom + normalized
                editing = false
            }, valid)
            SetupSkip(stringResource(R.string.cancel_setup), back)
        } else {
            SetupHeading(stringResource(R.string.choose_categories))
            SetupDescription(stringResource(R.string.categories_hint))
            Category.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { category ->
                        val bit = 1 shl category.ordinal
                        ChoiceChip(
                            names[category.ordinal], selected and bit != 0,
                            { selected = selected xor bit }, Modifier.weight(1f), multiple = true
                        )
                    }
                }
            }
            if (custom.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    custom.forEach { label ->
                        ChoiceChip(label, label !in excluded, {
                            excluded = if (label in excluded) excluded - label else excluded + label
                        }, multiple = true)
                    }
                }
            }
            Text(stringResource(R.string.custom_category_count, custom.size), style = MaterialTheme.typography.bodySmall)
            if (custom.size < 3) {
                SetupSkip(stringResource(R.string.add_another_category)) { name = ""; editing = true }
            }
            val active = Category.entries.filter { selected and (1 shl it.ordinal) != 0 }.toSet()
            val activeCustom = (custom - excluded.toSet()).toSet()
            val count = active.size + activeCustom.size
            Text(pluralStringResource(R.plurals.categories_selected, count, count))
            SetupAction(stringResource(if (setup) R.string.continue_entry else R.string.save_preferences), {
                onSave(active, activeCustom)
            })
            if (setup) SetupSkip(stringResource(R.string.skip_for_now)) { onSave(initial.categories, initial.customCategories) }
        }
    }
}
