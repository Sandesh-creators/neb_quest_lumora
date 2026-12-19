package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var selectedSubject = "Physics"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setupClicks()
    }

    private fun setupClicks() {
        // Bottom Navigation
        findViewById<LinearLayout>(R.id.nav_home).setOnClickListener {
            // Already on home
        }
        findViewById<LinearLayout>(R.id.nav_lessons).setOnClickListener {
            startActivity(Intent(this, LessonActivity::class.java).apply {
                putExtra("subject", selectedSubject)
            })
        }
        findViewById<LinearLayout>(R.id.nav_games).setOnClickListener {
            startActivity(Intent(this, GameActivity::class.java).apply {
                putExtra("subject", selectedSubject)
            })
        }
        findViewById<LinearLayout>(R.id.nav_progress).setOnClickListener {
            startActivity(Intent(this, ProgressActivity::class.java))
        }
        findViewById<LinearLayout>(R.id.nav_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        // Subject Tabs
        val subjectNames = listOf("Physics", "Chemistry", "Mathematics", "Biology")
        val subjectIds = listOf(
            R.id.btn_subject_physics,
            R.id.btn_subject_chemistry,
            R.id.btn_subject_mathematics,
            R.id.btn_subject_biology
        )

        subjectIds.forEachIndexed { index, id ->
            findViewById<Button>(id).setOnClickListener {
                selectedSubject = subjectNames[index]
                updateTabSelection(subjectNames, subjectIds, selectedSubject)
                Toast.makeText(this, "Selected ${subjectNames[index]}", Toast.LENGTH_SHORT).show()
            }
        }

        // Quick Actions
        findViewById<Button>(R.id.btn_continue_lesson).setOnClickListener {
            startActivity(Intent(this, LessonActivity::class.java).apply {
                putExtra("subject", selectedSubject)
            })
        }
        findViewById<Button>(R.id.btn_start_quiz).setOnClickListener {
            startActivity(Intent(this, QuizActivity::class.java).apply {
                putExtra("subject", selectedSubject)
            })
        }
    }

    private fun updateTabSelection(names: List<String>, ids: List<Int>, selected: String) {
        ids.forEachIndexed { index, id ->
            val btn = findViewById<Button>(id)
            val isSelected = names[index] == selected
            btn.setTextColor(if (isSelected) getColor(R.color.physics) else getColor(R.color.text_secondary_light))
            btn.setBackgroundResource(if (isSelected) R.drawable.subject_tab_selected else R.drawable.subject_tab_unselected)
        }
    }
}
