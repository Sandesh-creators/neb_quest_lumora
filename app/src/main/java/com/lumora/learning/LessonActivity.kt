package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import android.graphics.Color

class LessonActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val lessonTitle = intent.getStringExtra("lesson") ?: "Lesson"
        
        val scrollView = ScrollView(this)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setBackgroundColor(Color.parseColor("#FFF5F5F0"))
        layout.setPadding(24, 24, 24, 24)
        
        val headerRow = LinearLayout(this)
        headerRow.orientation = LinearLayout.HORIZONTAL
        headerRow.gravity = Gravity.CENTER_VERTICAL
        
        val backBtn = Button(this)
        backBtn.text = "←"
        backBtn.setTextColor(Color.parseColor("#FF3B82F6"))
        backBtn.setBackgroundColor(Color.parseColor("#FFEFF6FF"))
        backBtn.setPadding(16, 8, 16, 8)
        backBtn.setOnClickListener { finish() }
        
        val titleTv = TextView(this)
        titleTv.text = lessonTitle
        titleTv.textSize = 24f
        titleTv.setTextColor(Color.parseColor("#FF1F2937"))
        titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        headerRow.addView(backBtn)
        headerRow.addView(titleTv)
        
        val steps = listOf(
            "Step 1: Introduction to the concept",
            "Step 2: Key principles explained",
            "Step 3: Worked example",
            "Step 4: Practice exercise"
        )
        
        for (step in steps) {
            val stepTv = TextView(this)
            stepTv.text = step
            stepTv.textSize = 16f
            stepTv.setTextColor(Color.parseColor("#FF4B5563"))
            stepTv.setPadding(16, 8, 16, 8)
            stepTv.setBackgroundColor(Color.parseColor("#FFFFFFFF"))
            layout.addView(stepTv)
        }
        
        val quizBtn = Button(this)
        quizBtn.text = "Take Knowledge Check"
        quizBtn.setTextColor(Color.parseColor("#FFFFFF"))
        quizBtn.setBackgroundColor(Color.parseColor("#FF3B82F6"))
        quizBtn.setPadding(24, 16, 24, 16)
        quizBtn.setOnClickListener {
            val intent = Intent(this, QuizActivity::class.java)
            intent.putExtra("lesson", lessonTitle)
            startActivity(intent)
        }
        
        layout.addView(headerRow)
        layout.addView(quizBtn)
        
        scrollView.addView(layout)
        setContentView(scrollView)
    }
}