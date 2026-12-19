package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import android.graphics.Color

class GameActivity : AppCompatActivity() {
    private var score = 0
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val gameType = intent.getStringExtra("game") ?: "equation_builder"
        
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setBackgroundColor(Color.parseColor("#FFF5F5F0"))
        layout.setPadding(24, 24, 24, 24)
        layout.gravity = Gravity.CENTER
        
        val titleTv = TextView(this)
        titleTv.text = gameType.replace("_", " ").capitalize()
        titleTv.textSize = 28f
        titleTv.setTextColor(Color.parseColor("#FF1F2937"))
        titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        titleTv.gravity = Gravity.CENTER
        
        val scoreTv = TextView(this)
        scoreTv.text = "Score: $score"
        scoreTv.textSize = 20f
        scoreTv.setTextColor(Color.parseColor("#FF3B82F6"))
        scoreTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        scoreTv.gravity = Gravity.CENTER
        
        val questionTv = TextView(this)
        questionTv.text = "3 + ___ = 10"
        questionTv.textSize = 32f
        questionTv.setTextColor(Color.parseColor("#FF3B82F6"))
        questionTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        questionTv.gravity = Gravity.CENTER
        
        val optionsRow = LinearLayout(this)
        optionsRow.orientation = LinearLayout.HORIZONTAL
        optionsRow.gravity = Gravity.CENTER
        
        listOf("5", "6", "7", "8").forEach { answer ->
            val btn = Button(this)
            btn.text = answer
            btn.setTextColor(Color.parseColor("#FFFFFF"))
            btn.setBackgroundColor(Color.parseColor("#FF3B82F6"))
            btn.setPadding(24, 16, 24, 16)
            btn.setOnClickListener {
                if (answer == "7") {
                    score += 10
                    scoreTv.text = "Score: $score"
                    questionTv.text = "✅ Correct!"
                    questionTv.setTextColor(Color.parseColor("#FF10B981"))
                    optionsRow.removeView(btn)
                    if (optionsRow.childCount == 0) {
                        showGameOver(layout)
                    }
                } else {
                    btn.setBackgroundColor(Color.parseColor("#FFEF4444"))
                }
            }
            optionsRow.addView(btn)
        }
        
        layout.addView(titleTv)
        layout.addView(scoreTv)
        layout.addView(questionTv)
        layout.addView(optionsRow)
        
        setContentView(layout)
    }
    
    private fun showGameOver(layout: LinearLayout) {
        layout.removeAllViews()
        
        val iconTv = TextView(this)
        iconTv.text = "🎉"
        iconTv.textSize = 64f
        iconTv.gravity = Gravity.CENTER
        
        val titleTv = TextView(this)
        titleTv.text = "Game Complete!"
        titleTv.textSize = 28f
        titleTv.setTextColor(Color.parseColor("#FF1F2937"))
        titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        titleTv.gravity = Gravity.CENTER
        
        val scoreTv = TextView(this)
        scoreTv.text = "Final Score: $score"
        scoreTv.textSize = 20f
        scoreTv.setTextColor(Color.parseColor("#FF3B82F6"))
        scoreTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        scoreTv.gravity = Gravity.CENTER
        
        val playBtn = Button(this)
        playBtn.text = "Play Again"
        playBtn.setTextColor(Color.parseColor("#FFFFFF"))
        playBtn.setBackgroundColor(Color.parseColor("#FF3B82F6"))
        playBtn.setPadding(24, 12, 24, 12)
        playBtn.setOnClickListener {
            score = 0
            recreate()
        }
        
        val doneBtn = Button(this)
        doneBtn.text = "Done"
        doneBtn.setTextColor(Color.parseColor("#FF3B82F6"))
        doneBtn.setBackgroundColor(Color.parseColor("#FFEFF6FF"))
        doneBtn.setPadding(24, 12, 24, 12)
        doneBtn.setOnClickListener { finish() }
        
        layout.addView(iconTv)
        layout.addView(titleTv)
        layout.addView(scoreTv)
        layout.addView(playBtn)
        layout.addView(doneBtn)
    }
}