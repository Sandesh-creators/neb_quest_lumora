package com.lumora.learning

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.data.cache.OfflineStore
import kotlin.random.Random

class GameActivity : BaseActivity() {

    private lateinit var tts: SpeechHelper
    private var score = 0
    private var currentIndex = 0
    private val maxQuestions = 5
    private var questions: List<QuestionItem> = emptyList()
    private var currentQuestion: QuestionItem? = null
    private var currentOptions: List<QuestionOption> = emptyList()
    private var currentCorrectIndex = -1
    private var subjectName = "General"
    private var answered = false
    private val optionButtons by lazy {
        listOf(
            findViewById<Button>(R.id.btn_option_a),
            findViewById<Button>(R.id.btn_option_b),
            findViewById<Button>(R.id.btn_option_c),
            findViewById<Button>(R.id.btn_option_d)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)
        tts = SpeechHelper(this)
        applyAccessibility()

        subjectName = intent.getStringExtra("subject") ?: "General"
        findViewById<TextView>(R.id.tv_game_title).text = "$subjectName Challenge"
        findViewById<View>(R.id.btn_back).setOnClickListener { tts.stop(); finish() }
        findViewById<Button>(R.id.btn_play_again).setOnClickListener { startNewGame() }
        findViewById<Button>(R.id.btn_game_done).setOnClickListener { tts.stop(); finish() }

        optionButtons.forEachIndexed { index, btn ->
            btn.setOnClickListener { onOptionClicked(index) }
        }

        loadQuestions()
    }

    private fun loadQuestions() {
        runAsync({
            val subject = OfflineStore.findSubject(this, subjectName)
            val loaded = if (subject != null) OfflineStore.questions(this, subject) else emptyList()
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                questions = loaded
                startNewGame()
            }
        })
    }

    private fun startNewGame() {
        score = 0
        currentIndex = 0
        updateScoreDisplay()
        findViewById<LinearLayout>(R.id.result_container).visibility = View.GONE
        findViewById<LinearLayout>(R.id.options_container).visibility = View.VISIBLE
        if (questions.isNotEmpty()) {
            questions = questions.shuffled()
            nextQuestion()
        } else {
            nextArithmeticQuestion()
        }
        tts.speak("$subjectName challenge started")
    }

    private fun nextQuestion() {
        if (currentIndex >= maxQuestions || currentIndex >= questions.size) {
            showFinalResult(); return
        }
        answered = false
        val q = questions[currentIndex]
        currentQuestion = q
        currentOptions = q.options.shuffled()
        currentCorrectIndex = currentOptions.indexOfFirst { it.correct }

        findViewById<TextView>(R.id.tv_question).text = buildString {
            append(q.prompt)
            q.formula?.let { if (it.isNotBlank()) append("\n\n${it}") }
        }
        setupOptionButtons()
        renderOptions(currentOptions.map { it.label })
        tts.speak(q.prompt)
    }

    private fun nextArithmeticQuestion() {
        if (currentIndex >= maxQuestions) { showFinalResult(); return }
        answered = false
        val a = Random.nextInt(1, 12)
        val b = Random.nextInt(1, 12)
        val correct = a + b
        currentQuestion = null
        findViewById<TextView>(R.id.tv_question).text = "$a + $b = ?"
        val wrong = listOf(correct - 1, correct + 1, correct + 2, correct - 2)
            .filter { it != correct && it >= 0 }.distinct().take(3)
            .let { if (it.size < 3) it + listOf(correct + 3, correct + 4) else it }.distinct().take(3)
        val labels = (listOf(correct) + wrong).shuffled()
        currentCorrectIndex = labels.indexOf(correct)
        currentOptions = emptyList()
        setupOptionButtons()
        renderOptions(labels.map { it.toString() })
        tts.speak("$a plus $b equals what")
    }

    private fun setupOptionButtons() {
        optionButtons.forEachIndexed { i, b ->
            b.setBackgroundResource(R.drawable.btn_outline)
            b.setTextColor(resources.getColor(R.color.text_primary_light, theme))
            b.isEnabled = i < 4
            b.visibility = View.VISIBLE
            b.setTypeface(null, android.graphics.Typeface.NORMAL)
        }
    }

    private fun renderOptions(labels: List<String>) {
        optionButtons.forEachIndexed { i, btn ->
            if (i < labels.size) {
                btn.text = labels[i]
                btn.visibility = View.VISIBLE
            } else {
                btn.visibility = View.INVISIBLE
            }
        }
    }

    private fun onOptionClicked(index: Int) {
        if (answered) return
        if (index >= optionButtons.size) return
        if (currentQuestion == null && currentIndex >= maxQuestions) return
        answered = true
        optionButtons.forEach { it.isEnabled = false }

        val selected = optionButtons[index]
        if (index == currentCorrectIndex) {
            score += 10
            selected.setBackgroundResource(R.drawable.btn_primary)
            selected.setTextColor(android.graphics.Color.WHITE)
            tts.speak("Correct!")
        } else {
            selected.setTextColor(resources.getColor(R.color.accent_warning, theme))
            optionButtons.getOrNull(currentCorrectIndex)?.let { correctBtn ->
                correctBtn.setBackgroundResource(R.drawable.btn_primary)
                correctBtn.setTextColor(android.graphics.Color.WHITE)
            }
            tts.speak("Incorrect")
        }
        updateScoreDisplay()
        currentIndex++
        postUiDelay(900) {
            if (currentIndex >= maxQuestions || (currentQuestion != null && currentIndex >= questions.size)) {
                showFinalResult()
            } else if (currentQuestion != null) {
                nextQuestion()
            } else {
                nextArithmeticQuestion()
            }
        }
    }

    private fun showFinalResult() {
        findViewById<LinearLayout>(R.id.options_container).visibility = View.GONE
        findViewById<LinearLayout>(R.id.result_container).visibility = View.VISIBLE
        findViewById<TextView>(R.id.tv_game_result).text = "Game Complete!"
        val answeredCount = if (currentQuestion != null) minOf(maxQuestions, questions.size) else maxQuestions
        val maxScore = answeredCount * 10
        findViewById<TextView>(R.id.tv_final_score).text = "Final Score: $score / $maxScore"
        tts.speak("Game complete. Your final score is $score out of $maxScore")
    }

    private fun updateScoreDisplay() {
        findViewById<TextView>(R.id.tv_score).text = "Score: $score"
    }

    override fun onDestroy() {
        super.onDestroy()
        tts.shutdown()
    }
}
