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

class DashboardActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val scrollView = ScrollView(this)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setBackgroundColor(Color.parseColor("#FFF5F5F0"))
        layout.setPadding(24, 24, 24, 24)
        
        val greeting = TextView(this)
        greeting.text = "Good morning, learner!"
        greeting.textSize = 28f
        greeting.setTextColor(Color.parseColor("#FF1F2937"))
        greeting.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        layout.addView(greeting)
        layout.addView(TextView(this).apply {
            text = "Ready to learn something new today?"
            textSize = 16f
            setTextColor(Color.parseColor("#FF6B7280"))
        })
        
        layout.addView(makeStatCard("Learning Streak", "5 days", Color.parseColor("#FF10B981")))
        layout.addView(makeStatCard("Total Points", "150 pts", Color.parseColor("#FF3B82F6")))
        
        layout.addView(TextView(this).apply {
            text = "Subjects"
            textSize = 20f
            setTextColor(Color.parseColor("#FF1F2937"))
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        })
        
        layout.addView(makeSubjectCard("Mathematics", "📐", Color.parseColor("#FF3B82F6")) {
            val intent = Intent(this, SubjectActivity::class.java)
            intent.putExtra("subject", "mathematics")
            startActivity(intent)
        })
        layout.addView(makeSubjectCard("Physics", "⚛️", Color.parseColor("#FF8B5CF6")) {
            val intent = Intent(this, SubjectActivity::class.java)
            intent.putExtra("subject", "physics")
            startActivity(intent)
        })
        layout.addView(makeSubjectCard("Chemistry", "⚗️", Color.parseColor("#FFEF4444")) {
            val intent = Intent(this, SubjectActivity::class.java)
            intent.putExtra("subject", "chemistry")
            startActivity(intent)
        })
        
        layout.addView(TextView(this).apply {
            text = "Educational Games"
            textSize = 20f
            setTextColor(Color.parseColor("#FF1F2937"))
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        })
        
        layout.addView(makeGameCard("Equation Builder", Color.parseColor("#FF3B82F6")) {
            val intent = Intent(this, GameActivity::class.java)
            intent.putExtra("game", "equation_builder")
            startActivity(intent)
        })
        
        layout.addView(Button(this).apply {
            text = "Progress"
            setTextColor(Color.parseColor("#FF3B82F6"))
            setBackgroundColor(Color.parseColor("#FFEFF6FF"))
            setPadding(24, 12, 24, 12)
            setOnClickListener {
                val intent = Intent(this@DashboardActivity, ProgressActivity::class.java)
                startActivity(intent)
            }
        })
        layout.addView(Button(this).apply {
            text = "Settings"
            setTextColor(Color.parseColor("#FF3B82F6"))
            setBackgroundColor(Color.parseColor("#FFEFF6FF"))
            setPadding(24, 12, 24, 12)
            setOnClickListener {
                val intent = Intent(this@DashboardActivity, SettingsActivity::class.java)
                startActivity(intent)
            }
        })
        
        scrollView.addView(layout)
        setContentView(scrollView)
    }
    
    private fun makeStatCard(label: String, value: String, color: Int): LinearLayout {
        val card = android.widget.LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER
        card.setPadding(16, 16, 16, 16)
        card.setBackgroundColor(Color.parseColor("#FFFFFFFF"))
        
        val valTv = TextView(this)
        valTv.text = value
        valTv.textSize = 20f
        valTv.setTextColor(color)
        valTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        val labelTv = TextView(this)
        labelTv.text = label
        labelTv.textSize = 12f
        labelTv.setTextColor(Color.parseColor("#FF6B7280"))
        
        card.addView(valTv)
        card.addView(labelTv)
        return card
    }
    
    private fun makeSubjectCard(title: String, icon: String, color: Int, onClick: () -> Unit): LinearLayout {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER
        card.setPadding(16, 16, 16, 16)
        card.setBackgroundColor(multiplyAlpha(color, 0.1f))
        
        val iconTv = TextView(this)
        iconTv.text = icon
        iconTv.textSize = 32f
        
        val titleTv = TextView(this)
        titleTv.text = title
        titleTv.textSize = 16f
        titleTv.setTextColor(color)
        titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        card.addView(iconTv)
        card.addView(titleTv)
        card.setOnClickListener { onClick() }
        return card
    }
    
    private fun makeGameCard(title: String, color: Int, onClick: () -> Unit): LinearLayout {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER
        card.setPadding(16, 16, 16, 16)
        card.setBackgroundColor(Color.parseColor("#FFFFFFFF"))
        
        val titleTv = TextView(this)
        titleTv.text = title
        titleTv.textSize = 16f
        titleTv.setTextColor(color)
        titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        card.addView(titleTv)
        card.setOnClickListener { onClick() }
        return card
    }
    
    private fun multiplyAlpha(color: Int, alpha: Float): Int {
        val a = (Color.alpha(color) * alpha).toInt()
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}