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

class QuizActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setBackgroundColor(Color.parseColor("#FFF5F5F0"))
        layout.setPadding(24, 24, 24, 24)
        layout.gravity = Gravity.CENTER
        
        val titleTv = TextView(this)
        titleTv.text = "Quiz"
        titleTv.textSize = 28f
        titleTv.setTextColor(Color.parseColor("#FF1F2937"))
        titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        titleTv.gravity = Gravity.CENTER
        
        val q1Tv = TextView(this)
        q1Tv.text = "Q1: What is 7 + 5?"
        q1Tv.textSize = 18f
        q1Tv.setTextColor(Color.parseColor("#FF1F2937"))
        
        val optionsRow = LinearLayout(this)
        optionsRow.orientation = LinearLayout.HORIZONTAL
        optionsRow.gravity = Gravity.CENTER
        
        listOf("10", "11", "12", "13").forEach { answer ->
            val btn = Button(this)
            btn.text = answer
            btn.setTextColor(Color.parseColor("#FFFFFF"))
            btn.setBackgroundColor(Color.parseColor("#FF3B82F6"))
            btn.setPadding(24, 16, 24, 16)
            btn.setOnClickListener {
                val correct = answer == "12"
                val msgTv = TextView(this)
                msgTv.text = if (correct) "Correct!" else "Incorrect"
                msgTv.textSize = 18f
                msgTv.setTextColor(if (correct) Color.parseColor("#FF10B981") else Color.parseColor("#FFEF4444"))
                layout.addView(msgTv)
            }
            optionsRow.addView(btn)
        }
        
        layout.addView(titleTv)
        layout.addView(q1Tv)
        layout.addView(optionsRow)
        
        setContentView(layout)
    }
}