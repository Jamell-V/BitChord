package com.music.bitchord.dj

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale

/**
 * Audiomix's AI DJ voice: it talks with the phone's own text-to-speech and hears
 * with the phone's own speech recogniser. Both must be used from the main thread.
 */
class AiDjHost(private val context: Context) {
    /** 0 resting, 1 talking, 2 listening. */
    val phase = MutableStateFlow(0)

    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: Pair<String, () -> Unit>? = null
    private val callbacks = HashMap<String, () -> Unit>()
    private var recognizer: SpeechRecognizer? = null

    fun start() {
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            main.post {
                ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    tts?.language = Locale.getDefault()
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) = finish(utteranceId, true)
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) = finish(utteranceId, true)
                        override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId, false)
                    })
                    pending?.let { (text, done) -> speak(text, done) }
                } else {
                    // No voice on this phone: carry on without it.
                    pending?.second?.invoke()
                }
                pending = null
            }
        }
    }

    private fun finish(id: String?, completed: Boolean) {
        main.post {
            val done = callbacks.remove(id)
            if (phase.value == 1 && callbacks.isEmpty()) phase.value = 0
            if (completed) done?.invoke()
        }
    }

    /** Says [text]; [done] runs when it has finished (not when it was cut off). */
    fun speak(text: String, done: () -> Unit = {}) {
        val t = tts
        if (t == null || !ready) {
            if (t == null) start()
            pending = text to done
            return
        }
        val id = "dj${System.nanoTime()}"
        callbacks[id] = done
        phase.value = 1
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    /** Cuts the DJ off mid-sentence. */
    fun stopSpeaking() {
        tts?.stop()
        callbacks.clear()
        if (phase.value == 1) phase.value = 0
    }

    /** Listens once. [onText] gets what was said; [onNothing] runs if nothing was heard. */
    fun listen(onText: (String) -> Unit, onNothing: () -> Unit = {}) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onNothing()
            return
        }
        stopSpeaking()
        recognizer?.destroy()
        val r = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onError(error: Int) {
                phase.value = 0
                onNothing()
            }
            override fun onResults(results: Bundle?) {
                phase.value = 0
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (text.isNullOrBlank()) onNothing() else onText(text)
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        phase.value = 2
        r.startListening(intent)
    }

    fun shutdown() {
        recognizer?.destroy()
        recognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        pending = null
        callbacks.clear()
        phase.value = 0
    }
}
