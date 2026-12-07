package com.spendly.app.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import com.spendly.app.ui.components.SpendlyScaffold
import com.spendly.app.ui.theme.typographyFor
import com.spendly.app.R
import com.spendly.app.data.preferences.*

internal val Language.label: Int
    get() = when (this) {
        Language.English -> R.string.language_english
        Language.Sinhala -> R.string.language_sinhala
        Language.Tamil -> R.string.language_tamil
    }

@Composable
internal fun SplashScreen() {
    SpendlyScaffold(gradientTop = Color(0xFFF5FDFB)) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            val artworkWidth = minOf(300.dp, maxWidth, maxHeight / 2)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Artwork(
                    R.drawable.spendly_lockup,
                    Modifier.width(artworkWidth).aspectRatio(4f / 3),
                    stringResource(R.string.app_name)
                )
                Text(stringResource(R.string.splash_tagline), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp))
            }
        }
    }
}

@Composable
internal fun SetupFlow(state: PreferencesState, model: PreferencesViewModel) {
    val back = when (state.step) {
        SetupStep.Language, SetupStep.Complete -> null
        SetupStep.Welcome -> SetupStep.Language
        SetupStep.Allowance -> SetupStep.Welcome
        SetupStep.Categories -> SetupStep.Allowance
        SetupStep.Reminder -> SetupStep.Categories
        SetupStep.Companion -> SetupStep.Reminder
    }
    val goBack: () -> Unit = { back?.let { model.move(state.step, it) } }
    BackHandler(back != null, onBack = goBack)

    when (state.step) {
        SetupStep.Language -> LanguageScreen(state.language) { model.language(it, true) }
        SetupStep.Welcome -> WelcomeScreen(state.language, goBack) {
            model.move(SetupStep.Welcome, SetupStep.Allowance)
        }
        SetupStep.Allowance -> AllowanceScreen(state.allowance, true, goBack) { model.allowance(it, true) }
        SetupStep.Categories -> CategoryScreen(state, true, goBack) { selected, custom ->
            model.categories(selected, custom, true)
        }
        SetupStep.Reminder -> ReminderScreen(state, true, goBack) { enabled, hour, minute ->
            model.reminder(enabled, hour, true, minute)
        }
        SetupStep.Companion -> CompanionScreen(goBack) { model.move(SetupStep.Companion, SetupStep.Complete) }
        SetupStep.Complete -> Unit
    }
}

@Composable
private fun LanguageScreen(initial: Language, onContinue: (Language) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(initial.takeUnless { it == Language.English }) }
    SetupScreen {
        SetupHeading(stringResource(R.string.choose_language))
        SetupDescription(stringResource(R.string.change_language_hint))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Language.entries.forEach { language ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected == language) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        Modifier.selectable(selected == language, role = Role.RadioButton) { selected = language }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(stringResource(language.label), style = typographyFor(language).titleMedium.copy(fontSize = 20.sp, lineHeight = 30.sp))
                        if (language != Language.English) {
                            Text(stringResource(if (language == Language.Sinhala) R.string.sinhala_translation
                            else R.string.tamil_translation), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        SetupAction(stringResource(R.string.continue_entry), { onContinue(selected ?: initial) })
    }
}

@Composable
private fun WelcomeScreen(language: Language, onBack: () -> Unit, onNext: () -> Unit) {
    SetupScreen {
        SetupBack(onBack)
        Artwork(
            R.drawable.spendly_lockup,
            Modifier.align(Alignment.CenterHorizontally).size(width = 180.dp, height = 135.dp),
            stringResource(R.string.app_name)
        )
        val english = language == Language.English
        Artwork(
            if (english) R.drawable.penny_welcome else R.drawable.penny_localized,
            Modifier.align(Alignment.CenterHorizontally).height(if (english) 191.dp else 176.dp)
        )
        SetupHeading(stringResource(R.string.welcome_title))
        SetupDescription(stringResource(R.string.welcome_body))
        SetupAction(stringResource(R.string.setup_next), onNext)
        if (!english) SetupSkip(stringResource(R.string.skip_for_now), onNext)
    }
}

@Composable
private fun CompanionScreen(onBack: () -> Unit, onFinish: () -> Unit) {
    SetupScreen(20.dp, Color(0xFFF7FFFF)) {
        SetupBack(onBack)
        Artwork(R.drawable.penny_intro, Modifier.fillMaxWidth().height(152.dp))
        Text(
            stringResource(R.string.companion_title),
            Modifier.fillMaxWidth(),
            style = com.spendly.app.ui.theme.setupHeadingStyle().copy(fontSize = 28.sp, lineHeight = 39.2.sp),
            textAlign = TextAlign.Center
        )
        Text(stringResource(R.string.companion_unavailable), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        SetupSkip(stringResource(R.string.skip_for_now), onFinish)
    }
}
