package com.lumora.learning.supervisor

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.SupabaseRepository

class SupervisorHomeActivity : SupervisorBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Supervisor Overview", "School-wide administration console")
        loadOverview()
    }

    override fun onResume() {
        super.onResume()
        loadOverview()
    }

    private fun loadOverview() {
        val c = contentContainer()
        c.removeAllViews()
        val remote = SupabaseRepository.isConfigured() && PreferencesManager.getAccessToken()?.isNotBlank() == true && OfflineStore.isOnline(this)
        if (!remote) {
            c.addView(UiKit.text(this, "Offline / Supabase not reachable", 16f, true, resources.getColor(R.color.text_primary_light, theme)))
            c.addView(UiKit.emptyText(this, "Connect to the internet and ensure Supabase is configured in local.properties to load school data."))
            return
        }
        c.addView(UiKit.emptyText(this, "Loading school overview…"))
        runAsync({
            val profiles = SupabaseRepository.fetchAllProfiles().getOrNull().orEmpty()
            val subjects = SupabaseRepository.fetchAllSubjects().getOrNull().orEmpty()
            var lessons = 0
            var questions = 0
            subjects.forEach { s ->
                lessons += SupabaseRepository.fetchLessonsForSubjectAll(s.id).getOrNull()?.size ?: 0
                questions += SupabaseRepository.fetchQuestionsForSubject(s.id).getOrNull()?.size ?: 0
            }
            val students = profiles.count { it.role == "student" }
            val approvedTeachers = profiles.count { it.role == "teacher" && it.approvalStatus == "approved" }
            val pendingTeachers = profiles.count { it.role == "teacher" && it.approvalStatus == "pending" }
            val supervisors = profiles.count { it.role == "supervisor" }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                renderOverview(students, approvedTeachers, pendingTeachers, supervisors, subjects.size, lessons, questions, subjects.map { it.name })
            }
        })
    }

    private fun renderOverview(
        students: Int, approvedTeachers: Int, pending: Int, supervisors: Int,
        subjectCount: Int, lessons: Int, questions: Int, subjectNames: List<String>
    ) {
        val c = contentContainer()
        c.removeAllViews()
        c.addView(UiKit.text(this, "School Overview", 18f, true, resources.getColor(R.color.text_primary_light, theme)))
        c.addView(UiKit.space(this, 8))

        // badge if pending
        if (pending > 0) {
            val badge = UiKit.card(this)
            badge.setBackgroundColor(resources.getColor(R.color.card_bg_light, theme))
            badge.addView(UiKit.text(this, "⏳ $pending teacher application(s) waiting for approval", 14f, true, resources.getColor(R.color.accent_warning, theme)))
            val btn = UiKit.primaryButton(this, "Review Pending Teacher Applications")
            btn.setOnClickListener { startActivity(Intent(this, TeacherApprovalActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP }); finish() }
            badge.addView(UiKit.space(this, 6))
            badge.addView(btn)
            c.addView(badge)
        }

        fun addStat(label: String, value: Int, note: String = "") {
            val card = UiKit.card(this, LinearLayout.HORIZONTAL)
            card.addView(UiKit.text(this, value.toString(), 24f, true, resources.getColor(R.color.accent_primary, theme)))
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@SupervisorHomeActivity, 14) }
            col.addView(UiKit.text(this, label, 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            if (note.isNotBlank()) col.addView(UiKit.text(this, note, 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
            card.addView(col)
            c.addView(card)
        }
        addStat("Students", students, "Registered student accounts")
        addStat("Approved Teachers", approvedTeachers, "$pending pending · $supervisors supervisor(s)")
        addStat("Subjects", subjectCount, subjectNames.joinToString(", ").ifBlank { "No subjects created yet" })
        addStat("Lessons", lessons, "Published & draft lessons")
        addStat("Questions", questions, "Active question bank entries")

        c.addView(UiKit.space(this, 8))
        c.addView(UiKit.text(this, "Quick Actions", 17f, true, resources.getColor(R.color.text_primary_light, theme)))
        c.addView(UiKit.space(this, 6))
        val actions = listOf(
            "Teacher Applications" to TeacherApprovalActivity::class.java,
            "Subjects & Teacher Assignments" to SupervisorSubjectsActivity::class.java,
            "Users & Roles" to SupervisorUsersActivity::class.java,
            "Notices & Question Bank Health" to SupervisorNoticesActivity::class.java
        )
        actions.forEach { (label, cls) ->
            val b = UiKit.outlineButton(this, label)
            b.setOnClickListener {
                startActivity(Intent(this, cls).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP })
                finish()
            }
            c.addView(b)
            c.addView(UiKit.space(this, 6))
        }
    }
}
