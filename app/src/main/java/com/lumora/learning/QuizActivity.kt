package com.lumora.learning

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.RingView
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.DownloadManager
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
    private val answers = mutableListOf<Boolean?>()

    private var optionViews: List<LinearLayout> = emptyList()
    private var optionData: List<QuestionOption> = emptyList()
    private var optionLabels: List<TextView> = emptyList()
    private var optionBadges: List<TextView> = emptyList()
    private var optionIcons: List<ImageView> = emptyList()

    private lateinit var questionCard: View
    private lateinit var resultContainer: LinearLayout
    private lateinit var finalContainer: LinearLayout
    private lateinit var segments: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quiz)
        tts = SpeechHelper(this)
        applyAccessibility()

        subjectName = intent.getStringExtra("subject") ?: "Physics"
        subjectId = intent.getStringExtra("subject_id")
        lessonId = intent.getStringExtra("lesson_id")
        lessonTitle = intent.getStringExtra("lesson") ?: ""

        questionCard = findViewById(R.id.card_question)
        resultContainer = findViewById(R.id.result_container)
        finalContainer = findViewById(R.id.final_result_container)
        segments = findViewById(R.id.container_segments)

        findViewById<TextView>(R.id.tv_quiz_title).text = if (lessonTitle.isNotBlank()) "$lessonTitle Quiz" else "$subjectName Quiz"
        findViewById<Button>(R.id.btn_back).setOnClickListener { tts.stop(); finish() }
        bindOptionPress(null)

        loadQuestions()
    }

    private fun loadQuestions() {
        runAsync({
            val subject = OfflineStore.findSubject(this, subjectName)
            val lId = lessonId
            // Offline fallback chain: cached lesson quiz pack -> cached subject questions -> bundled assets.
            var all: List<QuestionItem> = emptyList()
            if (!lId.isNullOrBlank()) {
                val pack: JSONArray? = try { DownloadManager.quizPackArray(this, lId) } catch (_: Exception) { null }
                if (pack != null) {
                    val parsed = QuestionLoader.parseQuestions(pack.toString())
                    if (parsed.isNotEmpty()) all = parsed
                }
            }
            if (all.isEmpty() && subject != null) {
                all = try { OfflineStore.questions(this, subject) } catch (_: Exception) { emptyList() }
            }
            if (all.isEmpty()) {
                all = try { QuestionLoader(this).apply { loadQuestions() }.getQuestionsForSubject(subjectName) } catch (_: Exception) { emptyList() }
            }
            val shuffled = all.shuffled().take(5)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (subjectId == null && subject != null) subjectId = subject.id
                shuffledQuestions = shuffled
                answers.clear()
                repeat(shuffled.size) { answers.add(null) }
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
            answers.clear()
            repeat(shuffledQuestions.size) { answers.add(null) }
            finalContainer.visibility = View.GONE
            resultContainer.visibility = View.GONE
            questionCard.visibility = View.VISIBLE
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
        questionCard.visibility = View.VISIBLE
        findViewById<TextView>(R.id.tv_question_badge).text = "Offline library"
        findViewById<TextView>(R.id.tv_question).text = "No quiz questions are available for $subjectName yet."
        findViewById<LinearLayout>(R.id.options_container).visibility = View.GONE
        segments.removeAllViews()
        resultContainer.visibility = View.GONE
        finalContainer.visibility = View.GONE
        tts.speak("No questions available for $subjectName yet")
    }

    private fun bindOptionPress(views: List<View>?) { /* legacy no-op */ }

    private fun buildSegments() {
        segments.removeAllViews()
        val total = shuffledQuestions.size
        if (total == 0) return
        for (i in 0 until total) {
            val color = when {
                answers.getOrNull(i) == true -> UiKit.success(this)
                answers.getOrNull(i) == false -> UiKit.warning(this)
                i == currentQuestionIndex -> UiKit.primary(this)
                else -> UiKit.tonal(this)
            }
            val seg = View(this)
            val gd = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = UiKit.dp(this@QuizActivity, 4).toFloat()
                setColor(color)
            }
            seg.background = gd
            val lp = LinearLayout.LayoutParams(0, UiKit.dp(this@QuizActivity, 6), 1f)
            if (i > 0) lp.marginStart = UiKit.dp(this@QuizActivity, 6)
            seg.layoutParams = lp
            segments.addView(seg)
        }
    }

    private fun loadQuestion(index: Int) {
        if (index !in shuffledQuestions.indices) return
        answered = false
        currentQuestion = shuffledQuestions[index]
        resultContainer.visibility = View.GONE
        finalContainer.visibility = View.GONE
        questionCard.visibility = View.VISIBLE
        findViewById<TextView>(R.id.tv_quiz_progress).text = "Question ${index + 1} of ${shuffledQuestions.size}"
        buildSegments()

        val q = currentQuestion!!
        findViewById<TextView>(R.id.tv_question_badge).text = q.badge.ifBlank { "Question ${index + 1}" }
        val displayPrompt = buildString {
            append(q.prompt)
            q.formula?.let { if (it.isNotBlank()) append("\n\n${it}") }
            q.hint?.let { if (it.isNotBlank()) append("\n\nHint: $it") }
        }
        findViewById<TextView>(R.id.tv_question).text = displayPrompt

        // Slide + fade question in (260ms)
        if (!isReducedMotion()) {
            questionCard.alpha = 0f
            questionCard.translationX = UiKit.dp(this, 28).toFloat()
            questionCard.animate().translationX(0f).alpha(1f)
                .setDuration(260L).setInterpolator(LumoraMotion.entrance()).start()
        } else {
            questionCard.alpha = 1f; questionCard.translationX = 0f
        }

        val container = findViewById<LinearLayout>(R.id.options_container)
        container.removeAllViews()
        container.visibility = View.VISIBLE
        val shuffledOptions = q.options.shuffled()
        optionData = shuffledOptions
        val views = mutableListOf<LinearLayout>()
        val labels = mutableListOf<TextView>()
        val badges = mutableListOf<TextView>()
        val icons = mutableListOf<ImageView>()

        shuffledOptions.forEachIndexed { i, option ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = UiKit.dp(this@QuizActivity, 56)
                setPadding(UiKit.dp(this@QuizActivity, 12), UiKit.dp(this@QuizActivity, 10), UiKit.dp(this@QuizActivity, 12), UiKit.dp(this@QuizActivity, 10))
                background = optionBackground(isDefault = true)
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = UiKit.dp(this@QuizActivity, 10)
                }
                contentDescription = "Option ${('A' + i)}: ${option.label}"
            }
            val badge = TextView(this).apply {
                text = ('A' + i).toString()
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(UiKit.primary(this@QuizActivity))
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@QuizActivity, 10).toFloat()
                    setColor(UiKit.primaryContainer(this@QuizActivity))
                }
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@QuizActivity, 34), UiKit.dp(this@QuizActivity, 34))
                try { typeface = ResourcesCompat.getFont(this@QuizActivity, R.font.lexend_semibold) } catch (_: Exception) { setTypeface(null, Typeface.BOLD) }
            }
            row.addView(badge)

            val label = TextView(this).apply {
                text = option.label
                textSize = 15f
                setTextColor(UiKit.ink(this@QuizActivity))
                setLineSpacing(UiKit.dp(this@QuizActivity, 2).toFloat(), 1f)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = UiKit.dp(this@QuizActivity, 12)
                    marginEnd = UiKit.dp(this@QuizActivity, 8)
                }
                try { typeface = ResourcesCompat.getFont(this@QuizActivity, R.font.lexend_regular) } catch (_: Exception) {}
            }
            row.addView(label)

            val icon = ImageView(this).apply {
                visibility = View.GONE
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@QuizActivity, 22), UiKit.dp(this@QuizActivity, 22))
                contentDescription = null
            }
            row.addView(icon)

            LumoraMotion.bindPressScale(row, 0.98f)
            row.setOnClickListener { onOptionSelected(i) }
            views.add(row); labels.add(label); badges.add(badge); icons.add(icon)
            container.addView(row)
        }
        optionViews = views
        optionLabels = labels
        optionBadges = badges
        optionIcons = icons

        tts.speak(q.prompt)
    }

    private fun optionBackground(isDefault: Boolean = false, fill: Int? = null, stroke: Int? = null): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = UiKit.dp(this@QuizActivity, 16).toFloat()
            if (isDefault) {
                setColor(UiKit.cardBgColor(this@QuizActivity))
                setStroke(UiKit.dp(this@QuizActivity, 1), UiKit.hairline(this@QuizActivity))
            } else {
                setColor(fill ?: UiKit.tonal(this@QuizActivity))
                stroke?.let { setStroke(UiKit.dp(this@QuizActivity, 2), it) }
            }
        }
    }

    private fun onOptionSelected(selectedIndex: Int) {
        if (answered) return
        if (selectedIndex !in optionData.indices) return
        answered = true
        val chosen = optionData[selectedIndex]
        val correct = chosen.correct
        if (correct) score++ else score = score
        if (currentQuestionIndex in answers.indices) answers[currentQuestionIndex] = correct
        buildSegments()

        optionViews.forEachIndexed { i, v ->
            v.isClickable = false
            v.isEnabled = false
            v.isFocusable = false
            val opt = optionData[i]
            val fill: Int
            val stroke: Int
            val fg: Int
            val iconRes: Int?
            when {
                i == selectedIndex && correct -> {
                    fill = ContextCompat.getColor(this, R.color.success_container)
                    stroke = UiKit.success(this); fg = UiKit.ink(this); iconRes = R.drawable.ic_check
                }
                i == selectedIndex && !correct -> {
                    fill = ContextCompat.getColor(this, R.color.danger_container)
                    stroke = UiKit.danger(this); fg = UiKit.ink(this); iconRes = R.drawable.ic_close
                }
                opt.correct -> {
                    fill = ContextCompat.getColor(this, R.color.success_container)
                    stroke = UiKit.success(this); fg = UiKit.ink(this); iconRes = R.drawable.ic_check
                }
                else -> {
                    fill = UiKit.tonal(this); stroke = UiKit.hairline(this); fg = UiKit.inkSecondary(this); iconRes = null
                }
            }
            v.background = optionBackground(fill = fill, stroke = stroke)
            optionLabels.getOrNull(i)?.setTextColor(fg)
            optionBadges.getOrNull(i)?.setTextColor(if (i == selectedIndex) UiKit.primary(this) else UiKit.inkSecondary(this))
            val icon = optionIcons.getOrNull(i)
            if (icon != null) {
                if (iconRes != null) {
                    icon.visibility = View.VISIBLE
                    icon.setImageResource(iconRes)
                    icon.imageTintList = android.content.res.ColorStateList.valueOf(
                        if (i == selectedIndex && !correct) UiKit.danger(this) else UiKit.success(this)
                    )
                } else icon.visibility = View.GONE
            }
            if (i != selectedIndex && !opt.correct) v.alpha = 0.72f
        }
        if (correct) {
            optionViews.getOrNull(selectedIndex)?.let { LumoraMotion.pop(optionIcons.getOrNull(selectedIndex) ?: it, 1.15f) }
            tts.speak("You selected: ${chosen.label}. Correct!")
        } else {
            tts.speak("You selected: ${chosen.label}. Not quite.")
        }

        postUiDelay(360) {
            if (isFinishing || isDestroyed) return@postUiDelay
            showResult(correct, chosen.rationale.ifBlank { if (correct) "Correct!" else "Not quite." })
        }
    }

    private fun showResult(correct: Boolean, rationale: String) {
        val title = findViewById<TextView>(R.id.tv_result_title)
        val msg = findViewById<TextView>(R.id.tv_result_msg)
        val icon = findViewById<ImageView>(R.id.iv_result_icon)
        if (correct) {
            title.text = "Correct!"
            title.setTextColor(UiKit.success(this))
            icon.setImageResource(R.drawable.ic_check)
            icon.imageTintList = android.content.res.ColorStateList.valueOf(UiKit.success(this))
            msg.text = rationale
            tts.speak("Correct! $rationale")
        } else {
            title.text = "Not quite"
            title.setTextColor(UiKit.warning(this))
            icon.setImageResource(R.drawable.ic_close)
            icon.imageTintList = android.content.res.ColorStateList.valueOf(UiKit.warning(this))
            msg.text = rationale
            tts.speak("Incorrect. $rationale")
        }
        val next = findViewById<Button>(R.id.btn_next_question)
        next.text = if (currentQuestionIndex == shuffledQuestions.lastIndex) "See Results" else "Next Question"
        // Feedback sheet slides up in 280ms
        LumoraMotion.slideUpIn(resultContainer, 20, 280L)
        if (!isReducedMotion()) LumoraMotion.pop(icon, 1.15f)
    }

    private fun showFinalResult() {
        questionCard.visibility = View.GONE
        resultContainer.visibility = View.GONE
        finalContainer.visibility = View.VISIBLE
        val total = shuffledQuestions.size
        val percent = if (total > 0) score * 100 / total else 0
        findViewById<TextView>(R.id.tv_final_score).text = "$score / $total"
        findViewById<TextView>(R.id.tv_final_percent).text = "$percent%"

        val ring = findViewById<RingView>(R.id.results_ring)
        val accent = when {
            percent >= 80 -> UiKit.success(this)
            percent >= 50 -> UiKit.primary(this)
            else -> UiKit.warning(this)
        }
        ring.setRingColors(UiKit.tonal(this), accent)
        ring.setProgress(percent.toFloat(), animated = !isReducedMotion())

        val message = when {
            percent >= 80 -> "Excellent work!"
            percent >= 60 -> "Good job!"
            percent >= 40 -> "Keep practicing!"
            else -> "Don't give up — try again!"
        }
        findViewById<TextView>(R.id.tv_final_title).text = message

        // Animated badge pops
        val badges = findViewById<LinearLayout>(R.id.container_badges)
        badges.removeAllViews()
        val labels = mutableListOf<String>()
        labels.add("Completed")
        if (percent >= 80) labels.add("80%+ Mastered")
        if (percent == 100) labels.add("Perfect Score")
        labels.forEachIndexed { i, label ->
            val chip = UiKit.chip(this, "★ $label", UiKit.primaryContainer(this), UiKit.onPrimaryContainer(this))
            chip.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (i > 0) marginStart = UiKit.dp(this@QuizActivity, 6)
            }
            badges.addView(chip)
            if (!isReducedMotion()) {
                chip.postDelayed({ LumoraMotion.pop(chip, 1.12f) }, 260L + i * 90L)
            }
        }
        LumoraMotion.slideUpIn(finalContainer, 24, LumoraMotion.STANDARD)

        if (!attemptRecorded) {
            attemptRecorded = true
            OfflineStore.recordAttempt(this, subjectId ?: subjectName.lowercase(), lessonId, score, total)
        }
        tts.speak("Quiz complete. You scored $score out of $total. $message")
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        super.onDestroy()
        tts.shutdown()
    }
}
