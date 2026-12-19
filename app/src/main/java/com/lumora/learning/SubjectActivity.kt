package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import android.graphics.Color

class SubjectActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val subjectId = intent.getStringExtra("subject") ?: "mathematics"
        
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
        titleTv.text = subjectId.capitalize()
        titleTv.textSize = 28f
        titleTv.setTextColor(Color.parseColor("#FF1F2937"))
        titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        headerRow.addView(backBtn)
        headerRow.addView(titleTv)
        
        layout.addView(headerRow)
        
        val lessons = listOf(
            Pair("Lesson 1", "Introduction to basics"),
            Pair("Lesson 2", "Core concepts"),
            Pair("Lesson 3", "Advanced topics"),
            Pair("Lesson 4", "Practice problems")
        )
        
        for (lesson in lessons) {
            val card = LinearLayout(this)
            card.orientation = LinearLayout.HORIZONTAL
            card.setPadding(16, 12, 16, 12)
            card.setBackgroundColor(Color.parseColor("#FFFFFFFF"))
            
            val infoCol = LinearLayout(this)
            infoCol.orientation = LinearLayout.VERTICAL
            
            val titleTv = TextView(this)
            titleTv.text = lesson.first
            titleTv.textSize = 16f
            titleTv.setTextColor(Color.parseColor("#FF1F2937"))
            titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            
            val subTv = TextView(this)
            subTv.text = lesson.second
            subTv.textSize = 12f
            subTv.setTextColor(Color.parseColor("#FF6B7280"))
            
            infoCol.addView(titleTv)
            infoCol.addView(subTv)
            
            val arrowTv = TextView(this)
            arrowTv.text = "›"
            arrowTv.textSize = 24f
            arrowTv.setTextColor(Color.parseColor("#FF3B82F6"))
            
            card.addView(infoCol)
            card.addView(arrowTv)
            card.setOnClickListener {
                val intent = Intent(this, LessonActivity::class.java)
                intent.putExtra("lesson", lesson.first)
                startActivity(intent)
            }
            
            layout.addView(card)
        }
        
        scrollView.addView(layout)
        setContentView(scrollView)
    }
}