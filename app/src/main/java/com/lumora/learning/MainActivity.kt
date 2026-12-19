package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var selectedSubject = "Physics"
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PreferencesManager.init(this)
        applyTheme()
        setContentView(R.layout.activity_main)
        setupTTS()
        setupClicks()
    }

    private fun applyTheme() {
        val isDark = PreferencesManager.isDarkMode()
        AppCompatDelegate.setDefaultNightMode(
            if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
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

    private fun setupClicks() {
        // Bottom Navigation
        findViewById<LinearLayout>(R.id.nav_home).setOnClickListener {
            speak("Home screen")
        }
        findViewById<LinearLayout>(R.id.nav_lessons).setOnClickListener {
            speak("Lessons")
            startActivity(Intent(this, LessonActivity::class.java).apply {
                putExtra("subject", selectedSubject)
            })
        }
        findViewById<LinearLayout>(R.id.nav_games).setOnClickListener {
            speak("Games")
            startActivity(Intent(this, GameActivity::class.java).apply {
                putExtra("subject", selectedSubject)
            })
        }
        findViewById<LinearLayout>(R.id.nav_progress).setOnClickListener {
            speak("Progress")
            startActivity(Intent(this, ProgressActivity::class.java))
        }
        findViewById<LinearLayout>(R.id.nav_settings).setOnClickListener {
            speak("Settings")
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        // Subject Tabs
        val subjectNames = listOf("Physics", "Chemistry", "Mathematics", "Biology")
        val subjectIds = listOf(
            R.id.btn_subject_physics,
            R.id.btn_subject_chemistry,
            R.id.btn_subject_mathematics,
            R.id.btn_subject_biology
        )

        subjectIds.forEachIndexed { index, id ->
            findViewById<Button>(id).setOnClickListener {
                selectedSubject = subjectNames[index]
                updateTabSelection(subjectNames, subjectIds, selectedSubject)
                speak("Selected ${subjectNames[index]}")
            }
        }

        // Quick Actions
        findViewById<Button>(R.id.btn_continue_lesson).setOnClickListener {
            speak("Starting lesson for $selectedSubject")
            startActivity(Intent(this, LessonActivity::class.java).apply {
                putExtra("subject", selectedSubject)
            })
        }
        findViewById<Button>(R.id.btn_start_quiz).setOnClickListener {
            speak("Starting quiz for $selectedSubject")
            startActivity(Intent(this, QuizActivity::class.java).apply {
                putExtra("subject", selectedSubject)
            })
        }
    }

    private fun updateTabSelection(names: List<String>, ids: List<Int>, selected: String) {
        ids.forEachIndexed { index, id ->
            val btn = findViewById<Button>(id)
            val isSelected = names[index] == selected
            btn.setTextColor(if (isSelected) {
                resources.getColor(R.color.tab_selected_text_light, theme)
            } else {
                resources.getColor(R.color.tab_unselected_text_light, theme)
            })
            btn.setBackgroundResource(if (isSelected) R.drawable.subject_tab_selected else R.drawable.subject_tab_unselected)
        }
    }

    fun toggleTheme(view: View) {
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

    override fun onDestroy() {
        super.onDestroy()
        tts?.shutdown()
    }
}
