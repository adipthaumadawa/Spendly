package com.spendly.app.ui.screens.entry

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.spendly.app.R
import com.spendly.app.data.preferences.Language
import com.spendly.app.data.voice.*
import com.spendly.app.domain.ledger.ExpenseTextIssue
import com.spendly.app.ui.components.*
import com.spendly.app.ui.screens.onboarding.ChoiceChip
import kotlinx.coroutines.delay

internal val LocalVoiceRecognizer = staticCompositionLocalOf<(Context) -> VoiceRecognizer> { ::AndroidVoiceRecognizer }
private enum class VoiceStage { Idle, Starting, Listening, Processing, Result }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VoiceExpenseScreen(
    appLanguage: Language, transcript: String, issue: ExpenseTextIssue?,
    onTranscript: (String) -> Unit, back: () -> Unit, review: () -> Unit, textInstead: () -> Unit
) {
    val context = LocalContext.current
    val factory = LocalVoiceRecognizer.current
    val recognizer = remember(context, factory) { factory(context.applicationContext) }
    val offline = remember(recognizer) { recognizer.available(VoiceMode.OnDevice) }
    val service = remember(recognizer) { recognizer.available(VoiceMode.Service) }
    var language by rememberSaveable { mutableStateOf<Language?>(null) }
    var stage by remember { mutableStateOf(if (transcript.isBlank()) VoiceStage.Idle else VoiceStage.Result) }
    var error by remember { mutableStateOf<VoiceError?>(null) }
    var alternatives by remember { mutableStateOf(emptyList<String>()) }
    var pendingPermission by remember { mutableStateOf<VoiceMode?>(null) }
    var consent by remember { mutableStateOf(false) }
    var duration by remember { mutableIntStateOf(0) }
    val active = stage in setOf(VoiceStage.Starting, VoiceStage.Listening, VoiceStage.Processing)
    val selected = language ?: appLanguage

    fun idleOrResult() =
        if (transcript.isNotBlank() || alternatives.isNotEmpty()) VoiceStage.Result else VoiceStage.Idle

    fun cancel() {
        recognizer.close()
        pendingPermission = null
        stage = idleOrResult()
        error = null
        duration = 0
    }

    fun start(mode: VoiceMode) {
        error = null
        duration = 0
        stage = VoiceStage.Starting
        recognizer.start(mode, speechLanguageTag(selected)) { event ->
            when (event) {
                VoiceEvent.Listening -> stage = VoiceStage.Listening
                VoiceEvent.Processing -> stage = VoiceStage.Processing
                is VoiceEvent.Result -> {
                    alternatives = event.alternatives.takeIf { it.size > 1 }.orEmpty()
                    onTranscript(event.alternatives.singleOrNull().orEmpty())
                    stage = VoiceStage.Result
                }
                is VoiceEvent.Failure -> {
                    stage = idleOrResult()
                    error = event.reason
                }
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val mode = pendingPermission
        pendingPermission = null
        if (mode != null) {
            if (granted) start(mode)
            else error = VoiceError.Permission
        }
    }

    fun request(mode: VoiceMode) {
        if (!recognizer.available(mode)) {
            error = VoiceError.Unavailable
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED) {
            start(mode)
        } else {
            pendingPermission = mode
            try {
                permission.launch(Manifest.permission.RECORD_AUDIO)
            } catch (_: RuntimeException) {
                pendingPermission = null
                error = VoiceError.Permission
            }
        }
    }

    fun stop() {
        stage = VoiceStage.Processing
        try {
            recognizer.stop()
        } catch (_: RuntimeException) {
            cancel()
            error = VoiceError.Failed
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (active) cancel()
        pendingPermission = null
        consent = false
    }
    DisposableEffect(recognizer) { onDispose { recognizer.close() } }
    LaunchedEffect(stage) {
        when (stage) {
            VoiceStage.Listening -> {
                val startAt = SystemClock.elapsedRealtime()
                while (duration < 30) {
                    delay(250)
                    duration = ((SystemClock.elapsedRealtime() - startAt) / 1000).toInt()
                }
                stop()
            }
            VoiceStage.Starting, VoiceStage.Processing -> {
                delay(15_000)
                cancel()
                error = VoiceError.Failed
            }
            else -> Unit
        }
    }

    SpendlyScreen {
        EntryHeading(stringResource(R.string.voice_entry_title), back)
        FlowRow(Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip(stringResource(R.string.voice_app_language), language == null, { language = null }, enabled = !active)
            for ((choice, label) in listOf(
                Language.English to R.string.language_english, Language.Sinhala to R.string.language_sinhala,
                Language.Tamil to R.string.language_tamil
            )) {
                ChoiceChip(stringResource(label), language == choice, { language = choice }, enabled = !active)
            }
        }
        SpendlyCard(Modifier.heightIn(min = 300.dp)) {
            Column(Modifier.fillMaxWidth().heightIn(min = 260.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
                Text(stringResource(R.string.voice_timer, duration), style = MaterialTheme.typography.headlineLarge)
                val button = when (stage) {
                    VoiceStage.Listening -> R.string.voice_stop
                    VoiceStage.Result -> R.string.voice_retry
                    else -> R.string.voice_start
                }
                Surface(onClick = {
                    if (stage == VoiceStage.Listening) stop()
                    else if (offline) request(VoiceMode.OnDevice)
                    else if (service) consent = true
                    else error = VoiceError.Unavailable
                }, enabled = pendingPermission == null && stage !in setOf(VoiceStage.Starting, VoiceStage.Processing),
                    modifier = Modifier.size(96.dp).semantics { role = Role.Button }, shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.voice_entry_mic), stringResource(button), Modifier.size(48.dp))
                    }
                }
                Text(stringResource(when (stage) {
                    VoiceStage.Idle -> R.string.voice_idle
                    VoiceStage.Starting -> R.string.voice_starting
                    VoiceStage.Listening -> R.string.voice_listening
                    VoiceStage.Processing -> R.string.voice_processing
                    VoiceStage.Result -> R.string.voice_ready
                }), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium)
                if (active) TextButton(::cancel) { Text(stringResource(R.string.voice_cancel_recording)) }
            }
        }
        error?.let {
            Text(stringResource(when (it) {
                VoiceError.Permission -> R.string.voice_permission
                VoiceError.NoSpeech -> R.string.voice_no_speech
                VoiceError.Language -> R.string.voice_language_error
                VoiceError.ModelMissing -> R.string.voice_model_missing
                VoiceError.Unavailable -> R.string.voice_unavailable
                VoiceError.Network -> R.string.voice_network
                VoiceError.Audio -> R.string.voice_audio
                VoiceError.Failed -> R.string.voice_failed
            }), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
        }
        if (!active && alternatives.isNotEmpty()) {
            Text(stringResource(R.string.voice_choose_transcript))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in alternatives) {
                    ChoiceChip(option, false, {
                        onTranscript(option)
                        alternatives = emptyList()
                    }, Modifier.fillMaxWidth())
                }
            }
        }
        if (!active && stage == VoiceStage.Result && alternatives.isEmpty()) {
            OutlinedTextField(transcript, onTranscript, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.voice_transcript)) }, minLines = 2, maxLines = 5,
                isError = issue != null, colors = ledgerFieldColors())
            ExpenseClarification(issue)
            SpendlyPrimaryButton(stringResource(R.string.continue_entry), review, Modifier.fillMaxWidth(),
                enabled = transcript.isNotBlank(), minHeight = 52.dp)
        }
        Surface(onClick = textInstead, enabled = !active,
            modifier = Modifier.fillMaxWidth().semantics { role = Role.Button },
            shape = MaterialTheme.shapes.medium) {
            Box(Modifier.heightIn(min = 52.dp).padding(14.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.voice_use_text), textAlign = TextAlign.Center)
            }
        }
        Text(stringResource(R.string.voice_privacy), style = MaterialTheme.typography.bodySmall)
        if (!offline) Text(stringResource(if (service) R.string.voice_no_local_service else R.string.voice_unavailable),
            style = MaterialTheme.typography.bodySmall)
        if (offline && service && !active && error in setOf(VoiceError.Language, VoiceError.ModelMissing, VoiceError.Unavailable, VoiceError.Failed)) {
            OutlinedButton({ consent = true }, Modifier.fillMaxWidth(), enabled = pendingPermission == null) {
                Text(stringResource(R.string.voice_use_service))
            }
        }
    }

    if (consent) AlertDialog(onDismissRequest = { consent = false },
        title = { Text(stringResource(R.string.voice_service_title)) },
        text = { Text(stringResource(R.string.voice_service_consent)) },
        confirmButton = {
            TextButton({
                consent = false
                request(VoiceMode.Service)
            }) { Text(stringResource(R.string.voice_use_service)) }
        },
        dismissButton = { TextButton({ consent = false }) { Text(stringResource(R.string.voice_decline_service)) } })
}

internal fun speechLanguageTag(language: Language): String = when (language) {
    Language.English -> "en"
    Language.Sinhala -> "si-LK"
    Language.Tamil -> "ta-LK"
}
