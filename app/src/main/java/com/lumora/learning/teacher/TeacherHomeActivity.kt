package com.lumora.learning.teacher

import android.content.Intent
import android.os.Bundle
import android.view.View
import com.lumora.learning.PreferencesManager
import com.lumora.learning.QuestionLoader
import com.lumora.learning.R
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.LocalCache
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository

class TeacherHomeActivity : TeacherBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Teacher Overview", "Focused workspace for assigned subjects")
        findViewById<View>(R.id.teacher_nav_overview).setBackgroundColor(resources.getColor(R.color.card_bg_light, theme))
        loadOverview()
    }

    override fun onResume() {
        super.onResume()
        loadOverview()
    }

    private fun loadOverview() {
        val name = PreferencesManager.getUserName()?.takeIf { it.isNotBlank() } ?: "Educator"
        val container = contentContainer()
        container.removeAllViews()
        container.addView(UiKit.text(this, "Welcome, $name", 18f, true, resources.getColor(R.color.text_primary_light, theme)))
        container.addView(UiKit.space(this, 8))

        runAsync({
            val subjects = TeacherData.assignedSubjects(this)
            var students = 0
            var pendingSubmissions = 0
            var recentAttempts = 0
            var remoteOk = false
            if (TeacherData.isRemoteReady(this)) {
                val token = PreferencesManager.getAccessToken() ?: ""
                SupabaseRepository.fetchAllProfiles().getOrNull()?.let { all ->
                    students = all.count { it.role == "student" && it.approvalStatus == "approved" }
                    LocalCache.write(this, "students_count", students.toString())
                }
                val subs = SupabaseClient.select("assignment_submissions", "select=id&status=eq.submitted&limit=250", token)
                if (subs.ok) pendingSubmissions = subs.jsonArray()?.length() ?: 0
                val attempts = SupabaseClient.select("quiz_attempts", "select=id&order=created_at.desc&limit=50", token)
                if (attempts.ok) recentAttempts = attempts.jsonArray()?.length() ?: 0
                remoteOk = true
            }
            if (!remoteOk) {
                students = LocalCache.read(this, "students_count")?.toIntOrNull() ?: 0
            }
            questionsBankSize = QuestionLoader(this).apply { loadQuestions() }.loadQuestions().size
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                renderOverview(subjects, students, pendingSubmissions, recentAttempts, remoteOk)
            }
        })
    }

    private var questionsBankSize = 0

    private fun renderOverview(
        subjects: List<Subject>,
        students: Int,
        pendingSubmissions: Int,
        recentAttempts: Int,
        remoteOk: Boolean
    ) {
        val container = contentContainer()
        container.removeAllViews()
        val name = PreferencesManager.getUserName()?.takeIf { it.isNotBlank() } ?: "Educator"
        container.addView(UiKit.text(this, "Welcome, $name", 18f, true, resources.getColor(R.color.text_primary_light, theme)))
        container.addView(UiKit.text(this,
            if (remoteOk) "Synced with Supabase" else "Offline / cached data — changes queue locally",
            12f, false, resources.getColor(R.color.accent_warning, theme)))
        container.addView(UiKit.space(this, 10))

        // Stats row
        val row = UiKit.row(this)
        row.layoutParams = android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.MATCH_PARENT, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT)
        row.setPadding(0, 0, 0, UiKit.dp(this, 6))
        fun statCard(label: String, value: String) {
            val c = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
                setBackgroundColor(resources.getColor(R.color.card_bg_light, theme))
                setPadding(UiKit.dp(this@TeacherHomeActivity, 8), UiKit.dp(this@TeacherHomeActivity, 12), UiKit.dp(this@TeacherHomeActivity, 8), UiKit.dp(this@TeacherHomeActivity, 12))
                layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = UiKit.dp(this@TeacherHomeActivity, 4)
                }
            }
            c.addView(UiKit.text(this, value, 20f, true, resources.getColor(R.color.accent_primary, theme)))
            c.addView(UiKit.text(this, label, 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
            row.addView(c)
        }
        statCard("Subjects", subjects.size.toString())
        statCard("Students", students.toString())
        statCard("To grade", pendingSubmissions.toString())
        statCard("Attempts", recentAttempts.toString())
        container.addView(row)
        container.addView(UiKit.space(this, 12))

        container.addView(UiKit.text(this, "Your Assigned Subjects", 17f, true, resources.getColor(R.color.text_primary_light, theme)))
        if (subjects.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No subjects assigned yet. A supervisor must approve your application and assign subjects."))
        } else {
            subjects.forEach { s ->
                val card = UiKit.card(this)
                card.addView(UiKit.text(this, s.name, 16f, true, resources.getColor(R.color.text_primary_light, theme)))
                card.addView(UiKit.text(this, s.description.ifBlank { "Manage lessons, materials, questions & gradebook" }, 12f, false, resources.getColor(R.color.text_secondary_light, theme)))
                container.addView(card)
            }
        }

        container.addView(UiKit.space(this, 8))
        container.addView(UiKit.text(this, "Quick Actions", 17f, true, resources.getColor(R.color.text_primary_light, theme)))
        container.addView(UiKit.space(this, 6))

        val actions = listOf(
            "Lessons & Materials" to TeacherMaterialsActivity::class.java,
            "Question Bank" to TeacherQuestionsActivity::class.java,
            "Assignments & Notices" to TeacherAssignmentsActivity::class.java,
            "Gradebook & Analytics" to TeacherGradebookActivity::class.java
        )
        actions.forEach { (label, cls) ->
            val b = UiKit.primaryButton(this, label)
            b.setOnClickListener {
                startActivity(Intent(this, cls).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP })
                finish()
            }
            val lp = android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.MATCH_PARENT, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = UiKit.dp(this, 8)
            b.layoutParams = lp
            container.addView(b)
        }
        container.addView(UiKit.text(this, "Question bank reference count: $questionsBankSize bundled / synced questions", 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
    }
}
