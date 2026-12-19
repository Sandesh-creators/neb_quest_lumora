package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class SubjectActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var subjectName = "Physics"
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PreferencesManager.init(this)
        setContentView(R.layout.activity_subject)
        setupTTS()

        subjectName = intent.getStringExtra("subject") ?: "Physics"
        val chapter = LessonContent.getChapter(subjectName)

        findViewById<TextView>(R.id.tv_subject_name).text = if (chapter != null) {
            "$subjectName\n${chapter.chapter}"
        } else {
            subjectName
        }

        speak("$subjectName - ${chapter?.chapter ?: "Subject Overview"}")

        findViewById<Button>(R.id.btn_back).setOnClickListener {
            tts?.stop()
            finish()
        }

        findViewById<LinearLayout>(R.id.lesson_1).setOnClickListener {
            startActivity(Intent(this, LessonActivity::class.java).apply {
                putExtra("lesson", chapter?.chapter ?: "$subjectName Introduction")
                putExtra("subject", subjectName)
            })
            speak("Starting lesson: ${chapter?.chapter ?: subjectName}")
        }
        findViewById<LinearLayout>(R.id.lesson_2).setOnClickListener {
            startActivity(Intent(this, LessonActivity::class.java).apply {
                putExtra("lesson", "${chapter?.chapter ?: subjectName} - Advanced")
                putExtra("subject", subjectName)
            })
            speak("Starting advanced lesson")
        }
        findViewById<LinearLayout>(R.id.lesson_3).setOnClickListener {
            Toast.makeText(this, "Coming soon!", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btn_take_quiz).setOnClickListener {
            startActivity(Intent(this, QuizActivity::class.java).apply {
                putExtra("subject", subjectName)
            })
            speak("Starting quiz for $subjectName")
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
