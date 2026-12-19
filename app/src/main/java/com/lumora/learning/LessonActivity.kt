package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class LessonActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lesson)

        val lesson = intent.getStringExtra("lesson") ?: "Lesson"
        val subject = intent.getStringExtra("subject") ?: "General"

        findViewById<TextView>(R.id.tv_lesson_title).text = lesson
        findViewById<TextView>(R.id.tv_lesson_subtitle).text = "$subject • Interactive"

        val content = when (lesson) {
            "Introduction to Forces" -> """
Forces are pushes or pulls that can change the motion of an object.

Key concepts:
• A force has both magnitude and direction
• Forces are measured in Newtons (N)
• Contact forces require physical contact
• Non-contact forces (like gravity) act at a distance

Net force is the sum of all forces acting on an object.
            """.trimIndent()
            "Newton's Laws of Motion" -> """
Newton's Three Laws of Motion:

1. First Law (Inertia): An object at rest stays at rest, and an object in motion stays in motion unless acted upon by an unbalanced force.

2. Second Law (F=ma): Force equals mass times acceleration. The acceleration of an object is directly proportional to the net force and inversely proportional to its mass.

3. Third Law (Action-Reaction): For every action, there is an equal and opposite reaction.
            """.trimIndent()
            else -> """
Welcome to this interactive lesson on $lesson.

This lesson will guide you through the key concepts with step-by-step explanations and interactive examples.

Tap "Take Knowledge Check" when you're ready to test your understanding.
            """.trimIndent()
        }

        findViewById<TextView>(R.id.tv_content).text = content

        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<Button>(R.id.btn_knowledge_check).setOnClickListener {
            startActivity(Intent(this, QuizActivity::class.java).apply {
                putExtra("lesson", lesson)
                putExtra("subject", subject)
            })
        }
    }
}
