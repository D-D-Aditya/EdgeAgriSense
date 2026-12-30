package com.example.edgeagrisense.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** Offline Android Text-to-Speech controller supporting English (en-IN) and Marathi (mr-IN). */
class OfflineTtsManager(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var initFailed = false

    var isSpeaking by mutableStateOf(false)
        private set

    var speechRate by mutableFloatStateOf(1.0f)
        private set

    var statusMessage by mutableStateOf<String?>(null)
        private set

    fun updateSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.5f, 2.0f)
    }

    fun warmup() {
        if (tts != null) return
        val engine = TextToSpeech(appContext) { status ->
            isInitialized = (status == TextToSpeech.SUCCESS)
            initFailed = !isInitialized
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                isSpeaking = true
            }

            override fun onDone(utteranceId: String?) {
                isSpeaking = false
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                isSpeaking = false
            }
        })
        tts = engine
    }

    fun speak(text: String, isMarathi: Boolean) {
        warmup()
        val engine = tts ?: return
        if (!isInitialized) {
            statusMessage = when {
                initFailed && isMarathi -> "या फोनवर व्हॉइस इंजिन उपलब्ध नाही."
                initFailed -> "Text-to-Speech engine unavailable on this device."
                isMarathi -> "व्हॉइस इंजिन अद्याप तयार नाही."
                else -> "Voice engine is not ready yet."
            }
            return
        }

        val targetLocale = if (isMarathi) {
            Locale.Builder().setLanguage("mr").setRegion("IN").build()
        } else {
            Locale.Builder().setLanguage("en").setRegion("IN").build()
        }
        val availability = engine.isLanguageAvailable(targetLocale)
        if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (!isMarathi) {
                statusMessage = null
                engine.language = Locale.ENGLISH
            } else {
                statusMessage = "या फोनवर ऑफलाइन मराठी आवाज उपलब्ध नाही. अँड्रॉइड व्हॉइस सेटिंग्ज तपासा."
                engine.language = Locale.Builder().setLanguage("en").setRegion("IN").build()
            }
        } else {
            statusMessage = null
            engine.language = targetLocale
        }

        engine.setSpeechRate(speechRate)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "eas_remedy_${System.currentTimeMillis()}")
        isSpeaking = true
    }

    fun stop() {
        tts?.stop()
        isSpeaking = false
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
