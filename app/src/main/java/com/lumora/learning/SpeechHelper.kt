package com.lumora.learning

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** TTS helper gated by the optional Text-to-Speech setting (PreferencesManager). */
class SpeechHelper(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var ready = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            val res = tts?.setLanguage(Locale.US)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.getDefault())
            }
        }
    }

    fun speak(text: String) {
        if (!ready || tts == null) return
        if (!PreferencesManager.isTtsEnabled()) return
        if (text.isBlank()) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "LumoraTTS")
    }

    fun stop() { tts?.stop() }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
