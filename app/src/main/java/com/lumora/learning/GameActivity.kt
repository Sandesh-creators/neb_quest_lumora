package com.lumora.learning

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.RingView
import com.lumora.learning.common.UiKit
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
    private var answeredCount = 0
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
        val playAgain = findViewById<Button>(R.id.btn_play_again)
        LumoraMotion.bindPressScale(playAgain)
        playAgain.setOnClickListener { startNewGame() }
        val done = findViewById<Button>(R.id.btn_game_done)
        LumoraMotion.bindPressScale(done)
        done.setOnClickListener { tts.stop(); finish() }

        optionButtons.forEachIndexed { index, btn ->
            LumoraMotion.bindPressScale(btn, 0.98f)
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
        answeredCount = 0
        updateScoreDisplay()
        findViewById<LinearLayout>(R.id.result_container).visibility = View.GONE
        findViewById<LinearLayout>(R.id.options_container).visibility = View.VISIBLE
        buildSegments()
        if (questions.isNotEmpty()) {
            questions = questions.shuffled()
            nextQuestion()
        } else {
            nextArithmeticQuestion()
        }
        tts.speak("$subjectName challenge started")
    }

    private fun updateSegments() {
        val segments = findViewById<LinearLayout>(R.id.container_segments)
        val total = if (currentQuestion != null) minOf(maxQuestions, questions.size) else maxQuestions
        if (segments.childCount != total) buildSegments()
        for (i in 0 until segments.childCount) {
            val v = segments.getChildAt(i)
            val color = when {
                i < answeredCount -> UiKit.primary(this)
                i == currentIndex -> UiKit.primary(this)
                else -> UiKit.tonal(this)
            }
            (v.background as? GradientDrawable)?.setColor(color)
        }
    }

    private fun buildSegments() {
        val segments = findViewById<LinearLayout>(R.id.container_segments)
        segments.removeAllViews()
        val total = if (currentQuestion != null) minOf(maxQuestions, questions.size) else maxQuestions
        for (i in 0 until total) {
            val seg = View(this)
            seg.background = GradientDrawable().apply {
                cornerRadius = UiKit.dp(this@GameActivity, 4).toFloat()
                setColor(UiKit.tonal(this@GameActivity))
            }
            val lp = LinearLayout.LayoutParams(0, UiKit.dp(this@GameActivity, 6), 1f)
            if (i > 0) lp.marginStart = UiKit.dp(this@GameActivity, 6)
            seg.layoutParams = lp
            segments.addView(seg)
        }
        updateSegments()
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

        val tv = findViewById<TextView>(R.id.tv_question)
        tv.text = buildString {
            append(q.prompt)
            q.formula?.let { if (it.isNotBlank()) append("\n\n${it}") }
        }
        if (!isReducedMotion()) {
            tv.alpha = 0f
            tv.translationY = UiKit.dp(this, 12).toFloat()
            tv.animate().alpha(1f).translationY(0f).setDuration(260L).setInterpolator(LumoraMotion.entrance()).start()
        }
        setupOptionButtons()
        renderOptions(currentOptions.map { it.label })
        updateSegments()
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
        updateSegments()
        tts.speak("$a plus $b equals what")
    }

    private fun setupOptionButtons() {
        optionButtons.forEachIndexed { i, b ->
            b.setBackgroundResource(R.drawable.btn_outline)
            b.setTextColor(UiKit.ink(this))
            b.alpha = 1f
            b.isEnabled = i < 4
            b.visibility = View.VISIBLE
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
            selected.setTextColor(UiKit.onPrimary(this))
            LumoraMotion.pop(selected, 1.04f)
            tts.speak("Correct!")
        } else {
            selected.setTextColor(UiKit.danger(this))
            selected.background = GradientDrawable().apply {
                cornerRadius = UiKit.dp(this@GameActivity, 28).toFloat()
                setColor(androidx.core.content.ContextCompat.getColor(this@GameActivity, R.color.danger_container))
                setStroke(UiKit.dp(this@GameActivity, 1), UiKit.danger(this@GameActivity))
            }
            optionButtons.getOrNull(currentCorrectIndex)?.let { correctBtn ->
                correctBtn.setBackgroundResource(R.drawable.btn_primary)
                correctBtn.setTextColor(UiKit.onPrimary(this))
            }
            tts.speak("Incorrect")
        }
        updateScoreDisplay()
        currentIndex++
        answeredCount = (answeredCount + 1).coerceAtMost(if (currentQuestion != null) minOf(maxQuestions, questions.size) else maxQuestions)
        updateSegments()
        postUiDelay(900) {
            if (isFinishing || isDestroyed) return@postUiDelay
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
        val result = findViewById<LinearLayout>(R.id.result_container)
        result.visibility = View.VISIBLE
        findViewById<TextView>(R.id.tv_game_result).text = when {
            score >= 40 -> "Outstanding!"
            score >= 20 -> "Great job!"
            else -> "Game Complete!"
        }
        val count = if (currentQuestion != null) minOf(maxQuestions, questions.size) else maxQuestions
        val maxScore = count * 10
        val pct = if (maxScore > 0) score * 100 / maxScore else 0
        findViewById<TextView>(R.id.tv_final_score).text = "Final Score: $score / $maxScore"
        val ring = findViewById<RingView>(R.id.ring_game)
        ring.setRingColors(UiKit.tonal(this), if (pct >= 80) UiKit.success(this) else UiKit.primary(this))
        ring.setProgress(pct.toFloat(), animated = !isReducedMotion())
        LumoraMotion.slideUpIn(result, 20, LumoraMotion.STANDARD)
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
