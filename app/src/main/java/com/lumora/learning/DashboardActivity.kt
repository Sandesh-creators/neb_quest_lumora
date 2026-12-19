package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class DashboardActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PreferencesManager.init(this)
        setContentView(R.layout.activity_dashboard)
        setupTTS()
        speak("Welcome to your dashboard")

        findViewById<LinearLayout>(R.id.subject_math).setOnClickListener {
            speak("Mathematics - Calculus")
            startActivity(Intent(this, SubjectActivity::class.java).apply {
                putExtra("subject", "Mathematics")
            })
        }
        findViewById<LinearLayout>(R.id.subject_physics).setOnClickListener {
            speak("Physics - Heat and Thermodynamics")
            startActivity(Intent(this, SubjectActivity::class.java).apply {
                putExtra("subject", "Physics")
            })
        }
        findViewById<LinearLayout>(R.id.subject_chemistry).setOnClickListener {
            speak("Chemistry - Benzene reactions")
            startActivity(Intent(this, SubjectActivity::class.java).apply {
                putExtra("subject", "Chemistry")
            })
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
        if (PreferencesManager.isTtsEnabled()) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.shutdown()
    }
}
