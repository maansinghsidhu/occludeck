package io.appfactory.occludeck.platform

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import java.util.Locale
import java.util.UUID

/** Tactile feedback tuned for index cards: paper ticks, crisp confirms, soft rejects. */
class Haptics(private val view: View, private val enabled: Boolean) {
    private fun perform(constant: Int) {
        if (enabled) view.performHapticFeedback(constant)
    }

    fun tick() = perform(HapticFeedbackConstants.KEYBOARD_TAP)

    fun flipMidpoint() = perform(HapticFeedbackConstants.CONTEXT_CLICK)

    fun confirm() = perform(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        },
    )

    fun reject() = perform(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        },
    )

    fun reveal() = perform(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_END
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        },
    )
}

@Composable
fun rememberHaptics(enabled: Boolean = true): Haptics {
    val view = LocalView.current
    return remember(view, enabled) { Haptics(view, enabled) }
}

/** Offline-first text-to-speech + speech recognition used by hands-free voice recall. */
interface VoiceIO {
    val available: Boolean

    fun speak(text: String, onDone: () -> Unit)

    fun listen(onResult: (String?) -> Unit)

    fun stop()

    fun release()
}

class AndroidVoiceIO(private val context: Context) : VoiceIO {
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var recognizer: SpeechRecognizer? = null

    override val available: Boolean
        get() = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    init {
        tts =
            runCatching {
                TextToSpeech(context) { status ->
                    ttsReady = status == TextToSpeech.SUCCESS
                    if (ttsReady) tts?.language = Locale.getDefault()
                }
            }.getOrNull()
    }

    override fun speak(text: String, onDone: () -> Unit) {
        val engine = tts
        if (engine == null || !ttsReady) {
            main.post(onDone)
            return
        }
        val id = UUID.randomUUID().toString()
        engine.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    if (utteranceId == id) main.post(onDone)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId == id) main.post(onDone)
                }
            },
        )
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), id)
    }

    override fun listen(onResult: (String?) -> Unit) {
        main.post {
            if (!available) {
                onResult(null)
                return@post
            }
            recognizer?.destroy()
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = sr
            sr.setRecognitionListener(
                object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) = Unit

                    override fun onBeginningOfSpeech() = Unit

                    override fun onRmsChanged(rmsdB: Float) = Unit

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() = Unit

                    override fun onError(error: Int) = onResult(null)

                    override fun onResults(results: Bundle?) {
                        onResult(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull())
                    }

                    override fun onPartialResults(partialResults: Bundle?) = Unit

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                },
            )
            sr.startListening(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                },
            )
        }
    }

    override fun stop() {
        main.post { runCatching { recognizer?.stopListening() } }
        runCatching { tts?.stop() }
    }

    override fun release() {
        main.post {
            runCatching { recognizer?.destroy() }
            recognizer = null
        }
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
