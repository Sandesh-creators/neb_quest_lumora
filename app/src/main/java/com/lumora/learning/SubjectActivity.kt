package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SubjectActivity : AppCompatActivity() {
    private var subjectName = "Physics"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_subject)

        subjectName = intent.getStringExtra("subject") ?: "Physics"
        findViewById<TextView>(R.id.tv_subject_name).text = subjectName

        // Back button
        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }

        // Lessons
        findViewById<LinearLayout>(R.id.lesson_1).setOnClickListener {
            startActivity(Intent(this, LessonActivity::class.java).apply {
                putExtra("lesson", "Introduction to Forces")
                putExtra("subject", subjectName)
            })
        }
        findViewById<LinearLayout>(R.id.lesson_2).setOnClickListener {
            startActivity(Intent(this, LessonActivity::class.java).apply {
                putExtra("lesson", "Newton's Laws of Motion")
                putExtra("subject", subjectName)
            })
        }
        findViewById<LinearLayout>(R.id.lesson_3).setOnClickListener {
            Toast.makeText(this, "Coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Quiz
        findViewById<Button>(R.id.btn_take_quiz).setOnClickListener {
            startActivity(Intent(this, QuizActivity::class.java).apply {
                putExtra("subject", subjectName)
            })
        }
    }
}
