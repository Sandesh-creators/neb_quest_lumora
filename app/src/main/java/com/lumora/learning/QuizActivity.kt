package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class QuizActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var currentQuestionIndex = 0
    private var score = 0
    private var shuffledQuestions: List<QuestionItem> = emptyList()
    private var currentQuestion: QuestionItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PreferencesManager.init(this)
        setContentView(R.layout.activity_quiz)
        setupTTS()

        val subject = intent.getStringExtra("subject") ?: "Physics"
        val lesson = intent.getStringExtra("lesson") ?: ""

        findViewById<TextView>(R.id.tv_quiz_title).text = if (lesson.isNotEmpty()) "$lesson Quiz" else "$subject Quiz"

        // Load and shuffle questions for this subject
        val loader = QuestionLoader(this)
        loader.loadQuestions()
        shuffledQuestions = loader.getShuffledQuestions(subject, 5)

        // Handle case where subject has no questions (e.g., Biology)
        if (shuffledQuestions.isEmpty()) {
            findViewById<TextView>(R.id.tv_quiz_progress).text = "No questions available"
            findViewById<TextView>(R.id.tv_question).text = "No quiz questions are available for $subject yet."
            findViewById<LinearLayout>(R.id.options_container).visibility = View.GONE
            findViewById<LinearLayout>(R.id.result_container).visibility = View.GONE
            speak("No questions available for $subject yet")
            return
        }

        findViewById<Button>(R.id.btn_back).setOnClickListener {
            tts?.stop()
            finish()
        }

        findViewById<Button>(R.id.btn_next_question).setOnClickListener {
            tts?.stop()
            currentQuestionIndex++
            if (currentQuestionIndex < shuffledQuestions.size) {
                loadQuestion(currentQuestionIndex)
            } else {
                showFinalResult()
            }
        }

        findViewById<Button>(R.id.btn_retry_quiz).setOnClickListener {
            currentQuestionIndex = 0
            score = 0
            shuffledQuestions = loader.getShuffledQuestions(subject, 5)
            findViewById<LinearLayout>(R.id.final_result_container).visibility = View.GONE
            findViewById<LinearLayout>(R.id.result_container).visibility = View.GONE
            loadQuestion(0)
        }

        findViewById<Button>(R.id.btn_done_quiz).setOnClickListener {
            tts?.stop()
            setResult(RESULT_OK, Intent().putExtra("score", score))
            finish()
        }

        loadQuestion(0)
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

    private fun loadQuestion(index: Int) {
        currentQuestion = shuffledQuestions[index]

        findViewById<TextView>(R.id.tv_quiz_progress).text = "Question ${index + 1} of ${shuffledQuestions.size}"
        findViewById<TextView>(R.id.tv_question).text = currentQuestion?.prompt ?: "Question not available"

        val options = currentQuestion?.options ?: emptyList()
        val container = findViewById<LinearLayout>(R.id.options_container)
        container.removeAllViews()

        // Shuffle options order
        val shuffledOptions = options.toMutableList()
        shuffledOptions.shuffle()

        shuffledOptions.forEachIndexed { optIndex, option ->
            val btn = Button(this)
            btn.text = option.label
            btn.textSize = 16f
            btn.setPadding(16, 12, 16, 12)
            btn.setTextColor(resources.getColor(R.color.text_primary_light, theme))
            btn.setBackgroundResource(R.drawable.btn_outline)
            btn.setOnClickListener {
                // Reset all buttons
                for (i in 0 until container.childCount) {
                    val child = container.getChildAt(i) as Button
                    child.setBackgroundResource(R.drawable.btn_outline)
                    child.setTextColor(resources.getColor(R.color.text_primary_light, theme))
                    child.isEnabled = false
                }
                // Highlight selected
                btn.setBackgroundResource(R.drawable.btn_primary)
                btn.setTextColor(android.graphics.Color.WHITE)

                // Speak the answer
                speak("You selected: ${option.label}")

                // Check answer after delay
                Handler(Looper.getMainLooper()).postDelayed({
                    if (option.correct) {
                        score++
                        showResult(true, option.rationale)
                    } else {
                        showResult(false, option.rationale)
                        // Show correct answer
                        for (i in 0 until container.childCount) {
                            val child = container.getChildAt(i) as Button
                            val opt = shuffledOptions[i]
                            if (opt.correct) {
                                child.setBackgroundResource(android.R.drawable.btn_default)
                                child.setTextColor(resources.getColor(R.color.accent_success, theme))
                            }
                        }
                    }
                }, 600)
            }
            container.addView(btn)
        }

        findViewById<LinearLayout>(R.id.result_container).visibility = View.GONE
        findViewById<LinearLayout>(R.id.final_result_container).visibility = View.GONE

        // Speak the question
        speak(currentQuestion?.prompt ?: "")
    }

    private fun showResult(correct: Boolean, rationale: String) {
        val resultContainer = findViewById<LinearLayout>(R.id.result_container)
        val title = findViewById<TextView>(R.id.tv_result_title)
        val msg = findViewById<TextView>(R.id.tv_result_msg)

        resultContainer.visibility = View.VISIBLE
        if (correct) {
            title.text = "Correct!"
            title.setTextColor(resources.getColor(R.color.accent_success, theme))
            msg.text = rationale
            speak("Correct! ${rationale}")
        } else {
            title.text = "Incorrect"
            title.setTextColor(resources.getColor(R.color.accent_warning, theme))
            msg.text = rationale
            speak("Incorrect. ${rationale}")
        }
    }

    private fun showFinalResult() {
        findViewById<TextView>(R.id.tv_final_score).text = "$score/${shuffledQuestions.size}"
        findViewById<LinearLayout>(R.id.final_result_container).visibility = View.VISIBLE

        val percent = if (shuffledQuestions.size > 0) (score * 100 / shuffledQuestions.size) else 0
        val message = when {
            percent >= 80 -> "Excellent work!"
            percent >= 60 -> "Good job!"
            percent >= 40 -> "Keep practicing!"
            else -> "Don't give up, try again!"
        }
        speak("Quiz complete. You scored $score out of ${shuffledQuestions.size}. $message")
        Toast.makeText(this, "$message Score: $score/${shuffledQuestions.size}", Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.shutdown()
    }
}
