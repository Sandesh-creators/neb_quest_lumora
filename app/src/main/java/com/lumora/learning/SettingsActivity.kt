package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import java.util.Locale
import android.widget.Button
import android.widget.CheckBox
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate

class SettingsActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        setupTTS()

        findViewById<CheckBox>(R.id.cb_tts).setOnCheckedChangeListener { _, checked ->
            ttsEnabled = checked
            if (checked) {
                speak("Text to speech enabled")
            }
            Toast.makeText(this, "Text-to-Speech ${if (checked) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }
        findViewById<CheckBox>(R.id.cb_contrast).setOnCheckedChangeListener { _, checked ->
            Toast.makeText(this, "High Contrast ${if (checked) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }
        findViewById<CheckBox>(R.id.cb_motion).setOnCheckedChangeListener { _, checked ->
            Toast.makeText(this, "Reduced Motion ${if (checked) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }

        // Theme toggle
        findViewById<Button>(R.id.btn_theme_toggle).setOnClickListener {
            val currentMode = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
            val newMode = if (currentMode == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
                AppCompatDelegate.MODE_NIGHT_NO
            } else {
                AppCompatDelegate.MODE_NIGHT_YES
            }
            AppCompatDelegate.setDefaultNightMode(newMode)
            recreate()
        }

        // Actions
        findViewById<Button>(R.id.btn_reset).setOnClickListener {
            findViewById<CheckBox>(R.id.cb_tts).isChecked = false
            findViewById<CheckBox>(R.id.cb_contrast).isChecked = false
            findViewById<CheckBox>(R.id.cb_motion).isChecked = false
            ttsEnabled = false
            Toast.makeText(this, "Preferences reset", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_done).setOnClickListener {
            finish()
        }
    }

    private fun setupTTS() {
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setLanguage(Locale.US)
        }
    }

    private fun speak(text: String) {
        if (ttsEnabled) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.shutdown()
    }
}
