package com.spendly.app.data.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.spendly.app.domain.ledger.MAX_EXPENSE_TEXT
import java.util.Locale

internal enum class VoiceMode { OnDevice, Service }

internal enum class VoiceError { Permission, NoSpeech, Language, ModelMissing, Unavailable, Network, Audio, Failed }

internal sealed interface VoiceEvent {
    data object Listening : VoiceEvent
    data object Processing : VoiceEvent
    data class Result(val alternatives: List<String>) : VoiceEvent
    data class Failure(val reason: VoiceError) : VoiceEvent
}

internal interface VoiceRecognizer {
    fun available(mode: VoiceMode): Boolean
    fun start(mode: VoiceMode, language: String, emit: (VoiceEvent) -> Unit)
    fun stop()
    fun close()
}

internal class AndroidVoiceRecognizer(private val context: Context) : VoiceRecognizer {
    private var current: SpeechRecognizer? = null

    override fun available(mode: VoiceMode): Boolean = when (mode) {
        VoiceMode.OnDevice -> Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        VoiceMode.Service -> SpeechRecognizer.isRecognitionAvailable(context)
    }

    override fun start(mode: VoiceMode, language: String, emit: (VoiceEvent) -> Unit) {
        close()
        if (!available(mode)) {
            emit(VoiceEvent.Failure(VoiceError.Unavailable))
            return
        }
        val recognizer = try {
            if (mode == VoiceMode.OnDevice && Build.VERSION.SDK_INT >= 31) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
        } catch (_: SecurityException) {
            emit(VoiceEvent.Failure(VoiceError.Permission))
            return
        } catch (_: RuntimeException) {
            emit(VoiceEvent.Failure(VoiceError.Unavailable))
            return
        }
        current = recognizer
        val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)

        fun finish(event: VoiceEvent) {
            if (current != recognizer) return
            close()
            emit(event)
        }

        fun listen() {
            if (current != recognizer) return
            try {
                recognizer.startListening(request)
            } catch (_: SecurityException) {
                finish(VoiceEvent.Failure(VoiceError.Permission))
            } catch (_: RuntimeException) {
                finish(VoiceEvent.Failure(VoiceError.Unavailable))
            }
        }

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (current == recognizer) emit(VoiceEvent.Listening)
            }
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                if (current == recognizer) emit(VoiceEvent.Processing)
            }
            override fun onError(error: Int) = finish(VoiceEvent.Failure(voiceError(error)))
            override fun onResults(results: Bundle?) {
                val alternatives = speechAlternatives(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty())
                finish(if (alternatives.isEmpty()) VoiceEvent.Failure(VoiceError.NoSpeech) else VoiceEvent.Result(alternatives))
            }
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        if (mode == VoiceMode.OnDevice && Build.VERSION.SDK_INT >= 33) {
            try {
                recognizer.checkRecognitionSupport(request, context.mainExecutor, object : RecognitionSupportCallback {
                    override fun onSupportResult(support: RecognitionSupport) {
                        val installed = matchingSpeechLanguage(language, support.installedOnDeviceLanguages)
                        val downloadable = matchingSpeechLanguage(
                            language, support.supportedOnDeviceLanguages + support.pendingOnDeviceLanguages
                        )
                        when {
                            installed != null -> {
                                request.putExtra(RecognizerIntent.EXTRA_LANGUAGE, installed)
                                listen()
                            }
                            downloadable != null -> finish(VoiceEvent.Failure(VoiceError.ModelMissing))
                            else -> finish(VoiceEvent.Failure(VoiceError.Language))
                        }
                    }
                    override fun onError(error: Int) {
                        if (error == SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT) listen()
                        else finish(VoiceEvent.Failure(voiceError(error)))
                    }
                })
            } catch (_: RuntimeException) {
                finish(VoiceEvent.Failure(VoiceError.Unavailable))
            }
        } else listen()
    }

    override fun stop() {
        current?.stopListening()
    }

    override fun close() {
        val recognizer = current ?: return
        current = null
        try {
            recognizer.cancel()
        } catch (_: RuntimeException) {
            // Destroy the service even if cancellation fails.
        } finally {
            try {
                recognizer.destroy()
            } catch (_: RuntimeException) {
                // The recognition service may have already disconnected.
            }
        }
    }
}

internal fun matchingSpeechLanguage(request: String, available: List<String>): String? {
    val base = Locale.forLanguageTag(request).language
    return available.firstOrNull { it.equals(request, ignoreCase = true) }
        ?: available.firstOrNull { Locale.forLanguageTag(it).language == base }
}

internal fun speechAlternatives(results: List<String>): List<String> = results.asSequence()
    .map(String::trim)
    .filter { it.isNotEmpty() && it.length <= MAX_EXPENSE_TEXT }
    .distinct()
    .take(3)
    .toList()

internal fun voiceError(code: Int): VoiceError = when (code) {
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceError.Permission
    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> VoiceError.NoSpeech
    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> VoiceError.Language
    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> VoiceError.ModelMissing
    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
    SpeechRecognizer.ERROR_SERVER, SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> VoiceError.Network
    SpeechRecognizer.ERROR_AUDIO -> VoiceError.Audio
    else -> VoiceError.Failed
}
