package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import android.graphics.Color

class SettingsActivity : AppCompatActivity() {
    private var textToSpeech = false
    private var highContrast = false
    private var reducedMotion = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val scrollView = ScrollView(this)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setBackgroundColor(Color.parseColor("#FFF5F5F0"))
        layout.setPadding(24, 24, 24, 24)
        
        val titleTv = TextView(this)
        titleTv.text = "Settings"
        titleTv.textSize = 28f
        titleTv.setTextColor(Color.parseColor("#FF1F2937"))
        titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        val accTitle = TextView(this)
        accTitle.text = "Accessibility"
        accTitle.textSize = 20f
        accTitle.setTextColor(Color.parseColor("#FF1F2937"))
        accTitle.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        layout.addView(titleTv)
        layout.addView(accTitle)
        layout.addView(makeToggleRow("Text-to-Speech", "Audio explanations", textToSpeech) { checked ->
            textToSpeech = checked
        })
        layout.addView(makeToggleRow("High Contrast Mode", "Increase contrast", highContrast) { checked ->
            highContrast = checked
        })
        layout.addView(makeToggleRow("Reduced Motion", "Minimize animations", reducedMotion) { checked ->
            reducedMotion = checked
        })
        
        val textTitle = TextView(this)
        textTitle.text = "Text Display"
        textTitle.textSize = 20f
        textTitle.setTextColor(Color.parseColor("#FF1F2937"))
        textTitle.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        layout.addView(textTitle)
        layout.addView(makeSelectionRow("Font Size", listOf("Small", "Medium", "Large", "Extra Large"), "Medium") { })
        layout.addView(makeSelectionRow("Line Spacing", listOf("Tight", "Normal", "Relaxed", "Open"), "Normal") { })
        layout.addView(makeSelectionRow("Letter Spacing", listOf("Tight", "Normal", "Wide", "Open"), "Normal") { })
        
        val themeTitle = TextView(this)
        themeTitle.text = "Theme"
        themeTitle.textSize = 20f
        themeTitle.setTextColor(Color.parseColor("#FF1F2937"))
        themeTitle.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        layout.addView(themeTitle)
        
        val themeRow = LinearLayout(this)
        themeRow.orientation = LinearLayout.HORIZONTAL
        themeRow.gravity = Gravity.CENTER_VERTICAL
        
        val lightBtn = Button(this)
        lightBtn.text = "Light"
        lightBtn.setTextColor(Color.parseColor("#FFFFFF"))
        lightBtn.setBackgroundColor(Color.parseColor("#FF3B82F6"))
        lightBtn.setPadding(24, 12, 24, 12)
        
        val darkBtn = Button(this)
        darkBtn.text = "Dark"
        darkBtn.setTextColor(Color.parseColor("#FF3B82F6"))
        darkBtn.setBackgroundColor(Color.parseColor("#FFEFF6FF"))
        darkBtn.setPadding(24, 12, 24, 12)
        
        val systemBtn = Button(this)
        systemBtn.text = "System"
        systemBtn.setTextColor(Color.parseColor("#FF3B82F6"))
        systemBtn.setBackgroundColor(Color.parseColor("#FFEFF6FF"))
        systemBtn.setPadding(24, 12, 24, 12)
        
        themeRow.addView(lightBtn)
        themeRow.addView(darkBtn)
        themeRow.addView(systemBtn)
        layout.addView(themeRow)
        
        val resetBtn = Button(this)
        resetBtn.text = "Reset All Preferences"
        resetBtn.setTextColor(Color.parseColor("#FFFFFF"))
        resetBtn.setBackgroundColor(Color.parseColor("#FFEF4444"))
        resetBtn.setPadding(24, 12, 24, 12)
        
        val backBtn = Button(this)
        backBtn.text = "Back to Dashboard"
        backBtn.setTextColor(Color.parseColor("#FF3B82F6"))
        backBtn.setBackgroundColor(Color.parseColor("#FFEFF6FF"))
        backBtn.setPadding(24, 12, 24, 12)
        backBtn.setOnClickListener { finish() }
        
        layout.addView(resetBtn)
        layout.addView(backBtn)
        
        scrollView.addView(layout)
        setContentView(scrollView)
    }
    
    private fun makeToggleRow(title: String, subtitle: String?, isOn: Boolean, onChange: (Boolean) -> Unit): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, 8, 0, 8)
        
        val infoCol = LinearLayout(this)
        infoCol.orientation = LinearLayout.VERTICAL
        
        val titleTv = TextView(this)
        titleTv.text = title
        titleTv.textSize = 16f
        titleTv.setTextColor(Color.parseColor("#FF1F2937"))
        titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        infoCol.addView(titleTv)
        subtitle?.let {
            val subTv = TextView(this)
            subTv.text = it
            subTv.textSize = 12f
            subTv.setTextColor(Color.parseColor("#FF6B7280"))
            infoCol.addView(subTv)
        }
        
        val cb = android.widget.CheckBox(this)
        cb.isChecked = isOn
        cb.setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
        
        row.addView(infoCol)
        row.addView(cb)
        
        return row
    }
    
    private fun makeSelectionRow(title: String, options: List<String>, current: String, onChange: (String) -> Unit): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.VERTICAL
        row.setPadding(0, 8, 0, 8)
        
        val titleTv = TextView(this)
        titleTv.text = title
        titleTv.textSize = 16f
        titleTv.setTextColor(Color.parseColor("#FF1F2937"))
        titleTv.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        
        row.addView(titleTv)
        
        val optionsRow = LinearLayout(this)
        optionsRow.orientation = LinearLayout.HORIZONTAL
        
        for (option in options) {
            val btn = Button(this)
            btn.text = option
            btn.setTextColor(if (option == current) Color.parseColor("#FFFFFF") else Color.parseColor("#FF3B82F6"))
            btn.setBackgroundColor(if (option == current) Color.parseColor("#FF3B82F6") else Color.parseColor("#FFEFF6FF"))
            btn.setPadding(12, 8, 12, 8)
            btn.setOnClickListener { onChange(option) }
            optionsRow.addView(btn)
        }
        
        row.addView(optionsRow)
        return row
    }
}