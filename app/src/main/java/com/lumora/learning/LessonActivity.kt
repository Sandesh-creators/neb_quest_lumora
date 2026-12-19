package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LessonActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lesson)

        val subject = intent.getStringExtra("subject") ?: "Physics"

        val chapter = LessonContent.getChapter(subject)

        findViewById<TextView>(R.id.tv_lesson_title).text = if (chapter != null) chapter.chapter else "$subject Lesson"
        findViewById<TextView>(R.id.tv_lesson_subtitle).text = "$subject • Interactive Learning"

        val content = buildLessonContent(subject, chapter)
        findViewById<TextView>(R.id.tv_content).text = content

        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<Button>(R.id.btn_knowledge_check).setOnClickListener {
            startActivity(Intent(this, QuizActivity::class.java).apply {
                putExtra("lesson", chapter?.chapter ?: subject)
                putExtra("subject", subject)
            })
        }
    }

    private fun buildLessonContent(subject: String, chapter: LessonChapter?): String {
        return if (chapter != null) {
            """
${chapter.chapter}
====================

${chapter.description}

KEY CONCEPTS:
${chapter.keyConcepts.joinToString("\n• ")}

EXAMPLES:
${chapter.examples.joinToString("\n• ")}

Tap "Take Knowledge Check" to test your understanding of this chapter.
            """.trimIndent()
        } else {
            """
$subject Lesson
====================

Welcome to this interactive lesson on $subject.

This lesson will guide you through key concepts with step-by-step explanations and interactive examples.

Tap "Take Knowledge Check" when you're ready to test your understanding.
            """.trimIndent()
        }
    }
}
