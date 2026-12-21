package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.data.cache.OfflineStore
import org.json.JSONArray

class QuizActivity : BaseActivity() {

    private lateinit var tts: SpeechHelper
    private var currentQuestionIndex = 0
    private var score = 0
    private var shuffledQuestions: List<QuestionItem> = emptyList()
    private var currentQuestion: QuestionItem? = null
    private var subjectName = "Physics"
    private var subjectId: String? = null
    private var lessonId: String? = null
    private var lessonTitle: String = ""
    private var answered = false
    private var attemptRecorded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quiz)
        tts = SpeechHelper(this)
        applyAccessibility()

        subjectName = intent.getStringExtra("subject") ?: "Physics"
        subjectId = intent.getStringExtra("subject_id")
        lessonId = intent.getStringExtra("lesson_id")
        lessonTitle = intent.getStringExtra("lesson") ?: ""

        findViewById<TextView>(R.id.tv_quiz_title).text = if (lessonTitle.isNotBlank()) "$lessonTitle Quiz" else "$subjectName Quiz"

        findViewById<Button>(R.id.btn_back).setOnClickListener { tts.stop(); finish() }

        loadQuestions()
    }

    private fun loadQuestions() {
        runAsync({
            val subject = OfflineStore.findSubject(this, subjectName)
            val all = if (subject != null) OfflineStore.questions(this, subject) else QuestionLoader(this).apply { loadQuestions() }.getQuestionsForSubject(subjectName)
            val shuffled = all.shuffled().take(5)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (subjectId == null && subject != null) subjectId = subject.id
                shuffledQuestions = shuffled
                if (shuffled.isEmpty()) {
                    showEmptyState()
                    return@runOnUiThread
                }
                setupListeners()
                currentQuestionIndex = 0
                score = 0
                attemptRecorded = false
                loadQuestion(0)
            }
        })
    }

    private fun setupListeners() {
        findViewById<Button>(R.id.btn_next_question).setOnClickListener {
            if (!answered) return@setOnClickListener
            tts.stop()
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
            attemptRecorded = false
            shuffledQuestions = shuffledQuestions.shuffled()
            findViewById<LinearLayout>(R.id.final_result_container).visibility = View.GONE
            findViewById<LinearLayout>(R.id.result_container).visibility = View.GONE
            loadQuestion(0)
        }
        findViewById<Button>(R.id.btn_done_quiz).setOnClickListener {
            tts.stop()
            setResult(RESULT_OK, Intent().putExtra("score", score))
            finish()
        }
    }

    private fun showEmptyState() {
        findViewById<TextView>(R.id.tv_quiz_progress).text = "No questions available"
        findViewById<TextView>(R.id.tv_question).text = "No quiz questions are available for $subjectName yet."
        findViewById<LinearLayout>(R.id.options_container).visibility = View.GONE
        findViewById<LinearLayout>(R.id.result_container).visibility = View.GONE
        findViewById<LinearLayout>(R.id.final_result_container).visibility = View.GONE
        tts.speak("No questions available for $subjectName yet")
    }

    private fun loadQuestion(index: Int) {
        if (index !in shuffledQuestions.indices) return
        answered = false
        currentQuestion = shuffledQuestions[index]
        findViewById<TextView>(R.id.tv_quiz_progress).text = "Question ${index + 1} of ${shuffledQuestions.size}"
        val q = currentQuestion!!
        val displayPrompt = buildString {
            append(q.prompt)
            q.formula?.let { if (it.isNotBlank()) append("\n\n${it}") }
            q.hint?.let { if (it.isNotBlank()) append("\n\nHint: $it") }
        }
        findViewById<TextView>(R.id.tv_question).text = displayPrompt

        val container = findViewById<LinearLayout>(R.id.options_container)
        container.removeAllViews()

        val shuffledOptions = q.options.shuffled()
        shuffledOptions.forEach { option ->
            val btn = Button(this)
            btn.text = option.label
            btn.textSize = 15f
            btn.isAllCaps = false
            btn.minHeight = dp(48)
            btn.setPadding(dp(12), dp(10), dp(12), dp(10))
            btn.setTextColor(resources.getColor(R.color.text_primary_light, theme))
            btn.setBackgroundResource(R.drawable.btn_outline)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = dp(8)
            btn.layoutParams = lp
            btn.setOnClickListener {
                if (answered) return@setOnClickListener
                answered = true
                for (i in 0 until container.childCount) (container.getChildAt(i) as Button).isEnabled = false
                btn.setBackgroundResource(R.drawable.btn_primary)
                btn.setTextColor(android.graphics.Color.WHITE)
                tts.speak("You selected: ${option.label}")
                postUiDelay(450) {
                    if (option.correct) {
                        score++
                        showResult(true, option.rationale.ifBlank { "Correct!" })
                    } else {
                        showResult(false, option.rationale.ifBlank { "Not quite." })
                        for (i in 0 until container.childCount) {
                            val child = container.getChildAt(i) as Button
                            if (shuffledOptions[i].correct) {
                                child.setTextColor(resources.getColor(R.color.accent_success, theme))
                                child.setTypeface(null, android.graphics.Typeface.BOLD)
                            }
                        }
                    }
                }
            }
            container.addView(btn)
        }

        findViewById<LinearLayout>(R.id.result_container).visibility = View.GONE
        findViewById<LinearLayout>(R.id.final_result_container).visibility = View.GONE
        tts.speak(q.prompt)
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
            tts.speak("Correct! $rationale")
        } else {
            title.text = "Incorrect"
            title.setTextColor(resources.getColor(R.color.accent_warning, theme))
            msg.text = rationale
            tts.speak("Incorrect. $rationale")
        }
        val next = findViewById<Button>(R.id.btn_next_question)
        next.text = if (currentQuestionIndex == shuffledQuestions.lastIndex) "See Results" else "Next Question"
    }

    private fun showFinalResult() {
        findViewById<TextView>(R.id.tv_final_score).text = "$score / ${shuffledQuestions.size}"
        findViewById<LinearLayout>(R.id.final_result_container).visibility = View.VISIBLE

        if (!attemptRecorded) {
            attemptRecorded = true
            OfflineStore.recordAttempt(this, subjectId ?: subjectName.lowercase(), lessonId, score, shuffledQuestions.size)
        }

        val percent = if (shuffledQuestions.isNotEmpty()) score * 100 / shuffledQuestions.size else 0
        val message = when {
            percent >= 80 -> "Excellent work!"
            percent >= 60 -> "Good job!"
            percent >= 40 -> "Keep practicing!"
            else -> "Don't give up, try again!"
        }
        findViewById<TextView>(R.id.tv_final_title).text = message
        tts.speak("Quiz complete. You scored $score out of ${shuffledQuestions.size}. $message")
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        super.onDestroy()
        tts.shutdown()
    }
}
