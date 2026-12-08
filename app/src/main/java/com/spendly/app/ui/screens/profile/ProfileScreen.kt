package com.spendly.app.ui.screens.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spendly.app.R
import com.spendly.app.data.preferences.*
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.onboarding.ChoiceChip
import com.spendly.app.ui.screens.onboarding.label
import com.spendly.app.ui.screens.onboarding.PreferenceSwitch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileScreen(
    state: PreferencesState,
    onLanguage: (Language) -> Unit,
    onSize: (TextSize) -> Unit,
    onAllowance: () -> Unit,
    onCategories: () -> Unit,
    onReminder: () -> Unit,
    onNotifications: () -> Unit,
    onPrivacy: () -> Unit,
    onAppearance: (Appearance, Boolean) -> Unit,
    onStreaks: () -> Unit,
    onPenny: () -> Unit,
    onShowProgress: (Boolean) -> Unit,
    onShowPenny: (Boolean) -> Unit,
    onPennyAssistant: (Boolean) -> Unit
) {
    SpendlyScreen(horizontalPadding = 20.dp) {
        Text(
            stringResource(R.string.profile_and_settings),
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.headlineSmall
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeading(stringResource(R.string.language_setting))
            FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 3) {
                Language.entries.forEach { lang ->
                    ChoiceChip(stringResource(lang.label), state.language == lang, { onLanguage(lang) }, Modifier.weight(1f))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeading(stringResource(R.string.notice_comfort))
            SpendlyCard {
                listOf(
                    Appearance.Dark to R.string.notice_dark,
                    Appearance.Simple to R.string.notice_simple,
                    Appearance.ReduceMotion to R.string.notice_reduce_motion,
                    Appearance.HighContrast to R.string.notice_high_contrast
                ).forEach { (option, label) ->
                    PreferenceSwitch(stringResource(label), option in state.appearance) { onAppearance(option, it) }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeading(stringResource(R.string.text_size))
            FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 3) {
                TextSize.entries.forEach { size ->
                    val label = when (size) {
                        TextSize.Small -> R.string.size_small
                        TextSize.Medium -> R.string.size_medium
                        TextSize.Large -> R.string.size_large
                    }
                    ChoiceChip(stringResource(label), state.textSize == size, { onSize(size) }, Modifier.weight(1f))
                }
            }
            Text(stringResource(R.string.text_size_sample))
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeading(stringResource(R.string.grow_streaks_badges))
            SpendlyCard {
                PreferenceSwitch(stringResource(R.string.grow_show_progress), state.progress.showOnHome, onShowProgress)
                PreferenceSwitch(stringResource(R.string.grow_show_penny), state.progress.showPenny, onShowPenny)
                ProfileAction(stringResource(R.string.grow_streaks_badges), onStreaks)
                PreferenceSwitch(stringResource(R.string.penny_enabled), state.pennyAssistantEnabled, onPennyAssistant)
                ProfileAction(stringResource(R.string.grow_penny), onPenny)
            }
        }
        SpendlyCard {
            ProfileAction(stringResource(R.string.allowance), onAllowance)
            ProfileAction(stringResource(R.string.category_preferences), onCategories)
            ProfileAction(stringResource(R.string.reminders), onReminder)
            ProfileAction(stringResource(R.string.notice_settings), onNotifications)
            ProfileAction(stringResource(R.string.notice_privacy), onPrivacy)
        }
    }
}

@Composable
internal fun ProfileAction(label: String, onClick: () -> Unit) {
    Surface(onClick, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f))
            Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(20.dp))
        }
    }
}
