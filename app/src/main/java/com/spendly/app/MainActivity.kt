package com.spendly.app

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendly.app.data.preferences.Appearance
import com.spendly.app.data.preferences.Language
import com.spendly.app.data.preferences.OPEN_ADD
import com.spendly.app.data.preferences.SetupStep
import com.spendly.app.ui.navigation.SpendlyApp
import com.spendly.app.ui.screens.ledger.LedgerViewModel
import com.spendly.app.ui.screens.onboarding.PreferencesViewModel
import com.spendly.app.ui.screens.onboarding.SetupFlow
import com.spendly.app.ui.screens.onboarding.SplashScreen
import com.spendly.app.ui.theme.SpendlyTheme
import java.util.Locale
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val preferences by viewModels<PreferencesViewModel>()
    private val ledger by viewModels<LedgerViewModel>()
    private var addRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.action == OPEN_ADD) addRequest = 1
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, 0xFFE8F5FA.toInt())
        )
        setContent {
            val state by preferences.preferences.collectAsStateWithLifecycle()
            val dark = Appearance.Dark in state?.appearance.orEmpty()
            LaunchedEffect(dark) {
                val transparent = android.graphics.Color.TRANSPARENT
                val style = if (dark) SystemBarStyle.dark(transparent)
                else SystemBarStyle.light(transparent, transparent)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            SpendlyRoot(preferences, ledger, addRequest) {
                addRequest = 0
                intent.action = Intent.ACTION_MAIN
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == OPEN_ADD) addRequest++
    }
}

@Composable
internal fun SpendlyRoot(
    model: PreferencesViewModel, ledger: LedgerViewModel, addRequest: Int = 0, onAddHandled: () -> Unit = {}
) {
    val state by model.preferences.collectAsStateWithLifecycle()
    val saveError by model.saveError.collectAsStateWithLifecycle()
    val preferences = state
    var splashElapsed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1815)
        splashElapsed = true
    }

    val language = preferences?.language ?: Language.English
    val context = LocalContext.current
    val resultOwner = LocalActivityResultRegistryOwner.current
    val configuration = LocalConfiguration.current
    val localized = remember(context, configuration, language) {
        context.createConfigurationContext(Configuration(configuration).apply {
            setLocale(Locale.forLanguageTag(language.tag))
        })
    }
    val density = LocalDensity.current
    val fontScale = preferences?.textSize?.factor ?: 1f
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalActivityResultRegistryOwner provides checkNotNull(resultOwner),
        LocalConfiguration provides localized.resources.configuration,
        LocalResources provides localized.resources,
        LocalDensity provides Density(density.density, density.fontScale * fontScale)
    ) {
        SpendlyTheme(language, preferences?.appearance.orEmpty()) {
            Box(Modifier.fillMaxSize()) {
                when {
                    preferences == null -> SplashScreen()
                    preferences.step == SetupStep.Complete ->
                        SpendlyApp(ledger, preferences, model, addRequest, onAddHandled)
                    !splashElapsed && Appearance.ReduceMotion !in preferences.appearance && preferences.step == SetupStep.Language -> SplashScreen()
                    else -> SetupFlow(preferences, model)
                }
                if (saveError) {
                    Surface(
                        Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(16.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(stringResource(R.string.preferences_error), Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}
