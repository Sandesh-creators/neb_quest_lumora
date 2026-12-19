package com.lumora.learning

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeech.OnInitListener
import java.util.Locale

class SpeechHelper(private val context: Context) : OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var isSpeaking = false

    init {
        tts = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            val result = tts?.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                // Try default locale
                tts?.setLanguage(Locale.getDefault())
            }
        }
    }

    fun speak(text: String) {
        if (!isInitialized || tts == null) return
        if (isSpeaking) stop()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "LearniqTTS")
        isSpeaking = true
        // Reset speaking flag after a reasonable time
        tts?.setOnUtteranceCompletedListener { utteranceId ->
            isSpeaking = false
        }
    }

    fun stop() {
        tts?.stop()
        isSpeaking = false
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }
}
