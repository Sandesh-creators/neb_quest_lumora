package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class QuizActivity : AppCompatActivity() {

    private var currentQuestion = 0
    private var score = 0
    private var totalQuestions = 3

    private val questions = listOf(
        mapOf(
            "question" to "What is force measured in?",
            "options" to listOf("Joules", "Newtons", "Watts", "Volts"),
            "correct" to 1
        ),
        mapOf(
            "question" to "What is F = ma?",
            "options" to listOf("Force law", "Energy law", "Second law", "Third law"),
            "correct" to 2
        ),
        mapOf(
            "question" to "Gravity is a _____ force.",
            "options" to listOf("Contact", "Non-contact", "Magnetic", "Friction"),
            "correct" to 1
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quiz)

        val lesson = intent.getStringExtra("lesson") ?: "Lesson"
        findViewById<TextView>(R.id.tv_quiz_title).text = "$lesson Quiz"

        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }

        loadQuestion()

        findViewById<Button>(R.id.btn_next_question).setOnClickListener {
            currentQuestion++
            if (currentQuestion < totalQuestions) {
                loadQuestion()
            } else {
                showFinalResult()
            }
        }

        findViewById<Button>(R.id.btn_retry_quiz).setOnClickListener {
            currentQuestion = 0
            score = 0
            findViewById<LinearLayout>(R.id.final_result_container).visibility = View.GONE
            findViewById<LinearLayout>(R.id.result_container).visibility = View.GONE
            loadQuestion()
        }

        findViewById<Button>(R.id.btn_done_quiz).setOnClickListener {
            setResult(RESULT_OK, Intent().putExtra("score", score))
            finish()
        }
    }

    private fun loadQuestion() {
        val q = questions[currentQuestion]
        findViewById<TextView>(R.id.tv_quiz_progress).text = "Question ${currentQuestion + 1} of $totalQuestions"
        findViewById<TextView>(R.id.tv_question).text = q["question"] as String

        val options = q["options"] as List<String>
        val correctIdx = q["correct"] as Int
        val container = findViewById<LinearLayout>(R.id.options_container)
        container.removeAllViews()

        options.forEachIndexed { index, option ->
            val btn = Button(this)
            btn.text = option
            btn.textSize = 16f
            btn.setPadding(16, 12, 16, 12)
            btn.setTextColor(getColor(R.color.text_primary_light))
            btn.setBackgroundResource(R.drawable.btn_outline)
            btn.setOnClickListener {
                // Reset all buttons
                for (i in 0 until container.childCount) {
                    val child = container.getChildAt(i) as Button
                    child.setBackgroundResource(R.drawable.btn_outline)
                    child.setTextColor(getColor(R.color.text_primary_light))
                }
                // Highlight selected
                btn.setBackgroundResource(R.drawable.btn_primary)
                btn.setTextColor(android.graphics.Color.WHITE)

                // Check answer after delay
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    if (index == correctIdx) {
                        score++
                        showResult(true)
                    } else {
                        showResult(false)
                    }
                }, 400)
            }
            container.addView(btn)
        }

        findViewById<LinearLayout>(R.id.result_container).visibility = View.GONE
        findViewById<LinearLayout>(R.id.final_result_container).visibility = View.GONE
    }

    private fun showResult(correct: Boolean) {
        val resultContainer = findViewById<LinearLayout>(R.id.result_container)
        val title = findViewById<TextView>(R.id.tv_result_title)
        val msg = findViewById<TextView>(R.id.tv_result_msg)

        resultContainer.visibility = View.VISIBLE
        if (correct) {
            title.text = "Correct!"
            title.setTextColor(getColor(R.color.accent_success))
            msg.text = "Well done!"
        } else {
            title.text = "Incorrect"
            title.setTextColor(getColor(R.color.accent_warning))
            msg.text = "Try again next time."
        }
    }

    private fun showFinalResult() {
        findViewById<TextView>(R.id.tv_final_score).text = "$score/$totalQuestions"
        findViewById<LinearLayout>(R.id.final_result_container).visibility = View.VISIBLE
    }
}
