package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.CheckBox
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import java.util.Locale

class SettingsActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PreferencesManager.init(this)
        setContentView(R.layout.activity_settings)
        setupTTS()
        loadPreferences()
        setupClicks()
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
        if (PreferencesManager.isTtsEnabled()) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null)
        }
    }

    private fun loadPreferences() {
        findViewById<CheckBox>(R.id.cb_tts).isChecked = PreferencesManager.isTtsEnabled()
        findViewById<CheckBox>(R.id.cb_contrast).isChecked = PreferencesManager.isHighContrast()
        findViewById<CheckBox>(R.id.cb_motion).isChecked = PreferencesManager.isReducedMotion()

        val btnTheme = findViewById<Button>(R.id.btn_theme_toggle)
        btnTheme.text = if (PreferencesManager.isDarkMode()) "Light" else "Dark"
    }

    private fun setupClicks() {
        // TTS toggle - persisted
        findViewById<CheckBox>(R.id.cb_tts).setOnCheckedChangeListener { _, checked ->
            PreferencesManager.setTtsEnabled(checked)
            if (checked) {
                speak("Text to speech enabled")
            }
            Toast.makeText(this, "Text-to-Speech ${if (checked) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }
        findViewById<CheckBox>(R.id.cb_contrast).setOnCheckedChangeListener { _, checked ->
            PreferencesManager.setHighContrast(checked)
            Toast.makeText(this, "High Contrast ${if (checked) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }
        findViewById<CheckBox>(R.id.cb_motion).setOnCheckedChangeListener { _, checked ->
            PreferencesManager.setReducedMotion(checked)
            Toast.makeText(this, "Reduced Motion ${if (checked) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }

        // Theme toggle - persisted
        findViewById<Button>(R.id.btn_theme_toggle).setOnClickListener {
            val currentMode = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
            val newMode = if (currentMode == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
                AppCompatDelegate.MODE_NIGHT_NO
            } else {
                AppCompatDelegate.MODE_NIGHT_YES
            }
            PreferencesManager.setDarkMode(newMode == AppCompatDelegate.MODE_NIGHT_YES)
            AppCompatDelegate.setDefaultNightMode(newMode)
            recreate()
        }

        // Actions
        findViewById<Button>(R.id.btn_reset).setOnClickListener {
            findViewById<CheckBox>(R.id.cb_tts).isChecked = false
            findViewById<CheckBox>(R.id.cb_contrast).isChecked = false
            findViewById<CheckBox>(R.id.cb_motion).isChecked = false
            PreferencesManager.setTtsEnabled(false)
            PreferencesManager.setHighContrast(false)
            PreferencesManager.setReducedMotion(false)
            Toast.makeText(this, "Preferences reset", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_done).setOnClickListener {
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.shutdown()
    }
}
