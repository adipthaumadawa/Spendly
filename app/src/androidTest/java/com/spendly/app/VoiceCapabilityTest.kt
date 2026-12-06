package com.spendly.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.spendly.app.data.voice.AndroidVoiceRecognizer
import com.spendly.app.data.voice.VoiceMode
import com.spendly.app.data.voice.matchingSpeechLanguage
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceCapabilityTest {
    @Test
    fun checksPlatformCapabilityWithoutOpeningTheMicrophone() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val recognizer = AndroidVoiceRecognizer(context)
        val local = Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        val service = SpeechRecognizer.isRecognitionAvailable(context)
        assertEquals(local, recognizer.available(VoiceMode.OnDevice))
        assertEquals(service, recognizer.available(VoiceMode.Service))
        Log.i(TAG, "onDevice=$local, defaultService=$service")
        if (!local || Build.VERSION.SDK_INT < 33) return

        for (language in listOf("en", "si-LK", "ta-LK")) {
            val completed = CountDownLatch(1)
            var probe: SpeechRecognizer? = null
            instrumentation.runOnMainSync {
                probe = SpeechRecognizer.createOnDeviceSpeechRecognizer(context).also { client ->
                    val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                    client.checkRecognitionSupport(request, context.mainExecutor, object : RecognitionSupportCallback {
                        override fun onSupportResult(support: RecognitionSupport) {
                            val installed = matchingSpeechLanguage(language, support.installedOnDeviceLanguages)
                            val downloadable = matchingSpeechLanguage(
                                language, support.supportedOnDeviceLanguages + support.pendingOnDeviceLanguages
                            )
                            Log.i(TAG, "$language installed=$installed, downloadableOrPending=$downloadable")
                            completed.countDown()
                        }

                        override fun onError(error: Int) {
                            Log.i(TAG, "$language support check returned Android error $error")
                            completed.countDown()
                        }
                    })
                }
            }
            try {
                if (!completed.await(5, TimeUnit.SECONDS)) Log.i(TAG, "$language did not report support")
            } finally {
                instrumentation.runOnMainSync { probe?.destroy() }
            }
        }
    }

    private companion object {
        const val TAG = "SpendlyVoiceCapability"
    }
}
