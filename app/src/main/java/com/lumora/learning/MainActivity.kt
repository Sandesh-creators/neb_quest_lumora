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

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildWelcomeScreen())
    }

    private fun buildWelcomeScreen(): View {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setBackgroundColor(Color.parseColor("#FFF5F5F0"))

        val iconText = TextView(this)
        iconText.text = "🌟"
        iconText.textSize = 72f
        iconText.gravity = Gravity.CENTER

        val title = TextView(this)
        title.text = "Lumora"
        title.textSize = 40f
        title.setTextColor(Color.parseColor("#FF3B82F6"))
        title.gravity = Gravity.CENTER
        title.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)

        val subtitle = TextView(this)
        subtitle.text = "Learn differently. Shine brilliantly."
        subtitle.textSize = 18f
        subtitle.setTextColor(Color.parseColor("#FF4B5563"))
        subtitle.gravity = Gravity.CENTER

        val desc = TextView(this)
        desc.text = "An inclusive, interactive educational platform designed to make learning accessible and enjoyable for students with dyslexia and other learning differences."
        desc.textSize = 14f
        desc.setTextColor(Color.parseColor("#FF6B7280"))
        desc.gravity = Gravity.CENTER

        val startBtn = Button(this)
        startBtn.text = "Get Started"
        startBtn.setTextColor(Color.parseColor("#FFFFFF"))
        startBtn.setBackgroundColor(Color.parseColor("#FF3B82F6"))
        startBtn.setPadding(40, 16, 40, 16)
        startBtn.setOnClickListener {
            val intent = Intent(this, DashboardActivity::class.java)
            startActivity(intent)
        }

        layout.addView(iconText)
        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(desc)
        layout.addView(startBtn)

        return layout
    }
}