package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {
    private var isDarkMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        // Accessibility toggles
        findViewById<CheckBox>(R.id.cb_tts).setOnCheckedChangeListener { _, checked ->
            Toast.makeText(this, "Text-to-Speech ${if (checked) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }
        findViewById<CheckBox>(R.id.cb_contrast).setOnCheckedChangeListener { _, checked ->
            Toast.makeText(this, "High Contrast ${if (checked) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }
        findViewById<CheckBox>(R.id.cb_motion).setOnCheckedChangeListener { _, checked ->
            Toast.makeText(this, "Reduced Motion ${if (checked) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }

        // Theme toggle
        findViewById<Button>(R.id.btn_theme_toggle).setOnClickListener {
            isDarkMode = !isDarkMode
            val btn = findViewById<Button>(R.id.btn_theme_toggle)
            btn.text = if (isDarkMode) "Light" else "Dark"
            Toast.makeText(this, "Switched to ${if (isDarkMode) "Dark" else "Light"} mode", Toast.LENGTH_SHORT).show()
        }

        // Actions
        findViewById<Button>(R.id.btn_reset).setOnClickListener {
            findViewById<CheckBox>(R.id.cb_tts).isChecked = false
            findViewById<CheckBox>(R.id.cb_contrast).isChecked = false
            findViewById<CheckBox>(R.id.cb_motion).isChecked = false
            Toast.makeText(this, "Preferences reset", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_done).setOnClickListener {
            finish()
        }
    }
}
