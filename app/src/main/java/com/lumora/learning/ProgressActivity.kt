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

class ProgressActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val scrollView = ScrollView(this)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setBackgroundColor(Color.parseColor("#FFF5F5F0"))
        layout.setPadding(24, 24, 24, 24)
        
        val titleTv = TextView(this)
        titleTv.text = "My Progress"
        titleTv.textSize = 28f
        titleTv.setTextColor(Color.parseColor("#FF1F2937"))
        titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        layout.addView(titleTv)
        
        val streakLayout = LinearLayout(this)
        streakLayout.orientation = LinearLayout.HORIZONTAL
        streakLayout.setPadding(16, 16, 16, 16)
        streakLayout.gravity = Gravity.CENTER_VERTICAL
        
        val streakIcon = TextView(this)
        streakIcon.text = "🔥"
        streakIcon.textSize = 48f
        
        val streakInfo = LinearLayout(this)
        streakInfo.orientation = LinearLayout.VERTICAL
        
        val streakTitle = TextView(this)
        streakTitle.text = "Learning Streak"
        streakTitle.textSize = 18f
        streakTitle.setTextColor(Color.parseColor("#FF1F2937"))
        streakTitle.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        val streakValue = TextView(this)
        streakValue.text = "5 consecutive days"
        streakValue.textSize = 14f
        streakValue.setTextColor(Color.parseColor("#FF6B7280"))
        
        streakInfo.addView(streakTitle)
        streakInfo.addView(streakValue)
        
        streakLayout.addView(streakIcon)
        streakLayout.addView(streakInfo)
        
        layout.addView(streakLayout)
        
        val statsRow = LinearLayout(this)
        statsRow.orientation = LinearLayout.HORIZONTAL
        statsRow.setWeightSum(2f)
        
        val lessonsCard = makeStatCard("Lessons Completed", "3", Color.parseColor("#FF3B82F6"))
        val pointsCard = makeStatCard("Total Points", "150 pts", Color.parseColor("#FF10B981"))
        
        statsRow.addView(lessonsCard)
        statsRow.addView(pointsCard)
        
        layout.addView(statsRow)
        
        val achTitle = TextView(this)
        achTitle.text = "Achievements"
        achTitle.textSize = 20f
        achTitle.setTextColor(Color.parseColor("#FF1F2937"))
        achTitle.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        layout.addView(achTitle)
        
        val achCard = LinearLayout(this)
        val achLayout = LinearLayout(this)
        achLayout.orientation = LinearLayout.HORIZONTAL
        achLayout.setPadding(16, 16, 16, 16)
        achLayout.gravity = Gravity.CENTER_VERTICAL
        
        val achIcon = TextView(this)
        achIcon.text = "🏆"
        achIcon.textSize = 32f
        
        val achInfo = LinearLayout(this)
        achInfo.orientation = LinearLayout.VERTICAL
        
        val achName = TextView(this)
        achName.text = "First Steps"
        achName.textSize = 16f
        achName.setTextColor(Color.parseColor("#FF1F2937"))
        achName.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        val achDesc = TextView(this)
        achDesc.text = "Complete your first lesson"
        achDesc.textSize = 12f
        achDesc.setTextColor(Color.parseColor("#FF6B7280"))
        
        achInfo.addView(achName)
        achInfo.addView(achDesc)
        
        achLayout.addView(achIcon)
        achLayout.addView(achInfo)
        
        layout.addView(achLayout)
        
        val backBtn = Button(this)
        backBtn.text = "Back to Dashboard"
        backBtn.setTextColor(Color.parseColor("#FF3B82F6"))
        backBtn.setBackgroundColor(Color.parseColor("#FFEFF6FF"))
        backBtn.setPadding(24, 12, 24, 12)
        backBtn.setOnClickListener { finish() }
        
        layout.addView(backBtn)
        
        scrollView.addView(layout)
        setContentView(scrollView)
    }
    
    private fun makeStatCard(label: String, value: String, color: Int): LinearLayout {
        val card = LinearLayout(this)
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
}