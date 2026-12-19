package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale
import kotlin.random.Random

class GameActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var score = 0
    private var questionsAnswered = 0
    private val maxQuestions = 5
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PreferencesManager.init(this)
        setContentView(R.layout.activity_game)
        setupTTS()

        val subject = intent.getStringExtra("subject") ?: "General"
        findViewById<TextView>(R.id.tv_game_title).text = "$subject Challenge"

        speak("$subject challenge started")

        updateScoreDisplay()
        generateQuestion()

        val buttons = listOf(
            findViewById<Button>(R.id.btn_option_a),
            findViewById<Button>(R.id.btn_option_b),
            findViewById<Button>(R.id.btn_option_c),
            findViewById<Button>(R.id.btn_option_d)
        )

        buttons.forEachIndexed { index, btn ->
            btn.setOnClickListener {
                checkAnswer(index, btn)
            }
        }

        findViewById<Button>(R.id.btn_play_again).setOnClickListener {
            score = 0
            questionsAnswered = 0
            findViewById<LinearLayout>(R.id.result_container).visibility = android.view.View.GONE
            findViewById<LinearLayout>(R.id.options_container).visibility = android.view.View.VISIBLE
            updateScoreDisplay()
            generateQuestion()
            speak("Game restarted")
        }

        findViewById<Button>(R.id.btn_game_done).setOnClickListener {
            tts?.stop()
            finish()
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

    private fun generateQuestion() {
        val a = Random.nextInt(1, 10)
        val b = Random.nextInt(1, 10)
        val correct = a + b

        findViewById<TextView>(R.id.tv_question).text = "$a + ? = $correct"
        findViewById<LinearLayout>(R.id.result_container).visibility = android.view.View.GONE
        findViewById<LinearLayout>(R.id.options_container).visibility = android.view.View.VISIBLE

        val buttons = listOf(
            findViewById<Button>(R.id.btn_option_a),
            findViewById<Button>(R.id.btn_option_b),
            findViewById<Button>(R.id.btn_option_c),
            findViewById<Button>(R.id.btn_option_d)
        )

        buttons.forEach { b ->
            b.setBackgroundResource(R.drawable.btn_primary)
            b.setTextColor(android.graphics.Color.WHITE)
            b.isEnabled = true
        }

        val correctPos = Random.nextInt(0, 4)
        val wrongAnswers = listOf(correct - 2, correct + 1, correct - 1, correct + 2)
            .filter { it > 0 && it != correct }
            .distinct()
            .take(3)

        var wrongIdx = 0
        for (i in buttons.indices) {
            if (i == correctPos) {
                buttons[i].tag = "correct"
                buttons[i].text = correct.toString()
            } else {
                val wrongVal = if (wrongIdx < wrongAnswers.size) wrongAnswers[wrongIdx] else correct + 3 + wrongIdx
                buttons[i].tag = "wrong"
                buttons[i].text = wrongVal.toString()
                wrongIdx++
            }
        }

        speak("$a plus what equals $correct")
    }

    private fun checkAnswer(selectedIndex: Int, btn: Button) {
        val buttons = listOf(
            findViewById<Button>(R.id.btn_option_a),
            findViewById<Button>(R.id.btn_option_b),
            findViewById<Button>(R.id.btn_option_c),
            findViewById<Button>(R.id.btn_option_d)
        )

        buttons.forEach { b -> b.isEnabled = false }

        if (btn.tag == "correct") {
            score += 10
            btn.setTextColor(resources.getColor(R.color.accent_success, theme))
            speak("Correct!")
        } else {
            btn.setTextColor(resources.getColor(R.color.text_secondary_light, theme))
            buttons.first { it.tag == "correct" }.setTextColor(resources.getColor(R.color.accent_success, theme))
            speak("Incorrect!")
        }

        questionsAnswered++
        updateScoreDisplay()

        if (questionsAnswered >= maxQuestions) {
            Handler(Looper.getMainLooper()).postDelayed({
                findViewById<LinearLayout>(R.id.options_container).visibility = android.view.View.GONE
                findViewById<LinearLayout>(R.id.result_container).visibility = android.view.View.VISIBLE
                findViewById<TextView>(R.id.tv_game_result).text = "Game Complete!"
                findViewById<TextView>(R.id.tv_final_score).text = "Final Score: $score / ${maxQuestions * 10}"
                speak("Game complete. Your final score is $score out of ${maxQuestions * 10}")
            }, 800)
        } else {
            Handler(Looper.getMainLooper()).postDelayed({
                generateQuestion()
            }, 1200)
        }
    }

    private fun updateScoreDisplay() {
        findViewById<TextView>(R.id.tv_score).text = "Score: $score"
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.shutdown()
    }
}
