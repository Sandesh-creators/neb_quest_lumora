package com.lumora.learning.supervisor

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.SupabaseRepository

class SupervisorHomeActivity : SupervisorBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Supervisor Overview", "School-wide administration console")
        highlightNav()
        loadOverview()
    }

    override fun onResume() {
        super.onResume()
        highlightNav()
        loadOverview()
    }

    private fun loadOverview() {
        val c = contentContainer()
        c.removeAllViews()
        val remote = SupabaseRepository.isConfigured() && PreferencesManager.getAccessToken()?.isNotBlank() == true && OfflineStore.isOnline(this)
        if (!remote) {
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_cloud_off, "Offline / Supabase not reachable",
                "Connect to the internet and ensure Supabase is configured in local.properties to load school data."
            ))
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

        // Pending applications banner with amber pulse
        if (pending > 0) {
            val badge = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@SupervisorHomeActivity, 10).toFloat()
                    setColor(UiKit.primaryContainer(this@SupervisorHomeActivity))
                }
                setPadding(UiKit.dp(this@SupervisorHomeActivity, 16), UiKit.dp(this@SupervisorHomeActivity, 16), UiKit.dp(this@SupervisorHomeActivity, 16), UiKit.dp(this@SupervisorHomeActivity, 16))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = UiKit.dp(this@SupervisorHomeActivity, 14)
                }
            }
            val top = UiKit.row(this)
            top.gravity = Gravity.CENTER_VERTICAL
            val icon = UiKit.icon(this, R.drawable.ic_teacher, 22, UiKit.accent(this))
            top.addView(icon)
            top.addView(UiKit.text(this, "$pending teacher application(s) waiting for approval", 14f, true, UiKit.ink(this)).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = UiKit.dp(this@SupervisorHomeActivity, 8)
                }
            })
            badge.addView(top)
            val btn = UiKit.primaryButton(this, "Review Pending Applications")
            btn.setOnClickListener {
                startActivity(Intent(this, TeacherApprovalActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                })
                finish()
            }
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = UiKit.dp(this, 12)
            btn.layoutParams = lp
            badge.addView(btn)
            c.addView(badge)
            if (!isReducedMotion()) {
                LumoraMotion.pulse(icon, 0.4f, 1f, 900L)
            }
            LumoraMotion.slideUpIn(badge, 14, LumoraMotion.STANDARD)
        }

        // 2x2 structured console metric tiles (amber-capped)
        data class Metric(val label: String, val value: Int, val note: String, val icon: Int)
        val metrics = listOf(
            Metric("Students", students, "Registered accounts", R.drawable.ic_users),
            Metric("Teachers", approvedTeachers, "$pending pending · $supervisors supervisor(s)", R.drawable.ic_teacher),
            Metric("Subjects", subjectCount, subjectNames.joinToString(", ").ifBlank { "No subjects yet" }, R.drawable.ic_subjects),
            Metric("Lessons", lessons, "$questions questions in banks", R.drawable.ic_lesson)
        )
        metrics.chunked(2).forEachIndexed { rowIndex, pair ->
            val row = UiKit.row(this)
            row.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiKit.dp(this@SupervisorHomeActivity, 10)
            }
            pair.forEachIndexed { i, metric ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundResource(UiKit.cardBgRes(this@SupervisorHomeActivity))
                    setPadding(UiKit.dp(this@SupervisorHomeActivity, 14), UiKit.dp(this@SupervisorHomeActivity, 16), UiKit.dp(this@SupervisorHomeActivity, 14), UiKit.dp(this@SupervisorHomeActivity, 14))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (i == 0) marginEnd = UiKit.dp(this@SupervisorHomeActivity, 5) else marginStart = UiKit.dp(this@SupervisorHomeActivity, 5)
                    }
                    minimumHeight = UiKit.dp(this@SupervisorHomeActivity, 142)
                }
                val top = UiKit.row(this)
                val label = UiKit.text(this, metric.label.uppercase(), 11f, true, UiKit.inkSecondary(this)).apply {
                    letterSpacing = 0.06f
                }
                top.addView(label, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                top.addView(UiKit.icon(this, metric.icon, 18, UiKit.primary(this)))
                card.addView(top)
                val tv = UiKit.text(this, "0", 30f, true, UiKit.ink(this)).apply {
                    setPadding(0, UiKit.dp(this@SupervisorHomeActivity, 8), 0, 0)
                }
                card.addView(tv)
                card.addView(UiKit.text(this, metric.note, 11f, false, UiKit.inkSecondary(this)).apply {
                    maxLines = 2
                })
                LumoraMotion.countUp(tv, 0, metric.value)
                LumoraMotion.entranceView(card, rowIndex * 2 + i)
                row.addView(card)
            }
            c.addView(row)
        }

        c.addView(UiKit.minorLabel(this, "Console actions").apply {
            setPadding(0, UiKit.dp(this@SupervisorHomeActivity, 10), 0, UiKit.dp(this@SupervisorHomeActivity, 8))
        })
        val actions = listOf(
            Triple("Teacher Applications", R.drawable.ic_teacher, "Approve, reject & assign subjects") to TeacherApprovalActivity::class.java,
            Triple("Subjects & Assignments", R.drawable.ic_subjects, "Create subjects & assign teachers") to SupervisorSubjectsActivity::class.java,
            Triple("Users & Roles", R.drawable.ic_users, "Search users, manage roles & status") to SupervisorUsersActivity::class.java,
            Triple("Notices & Question Bank", R.drawable.ic_notifications, "School announcements & bank health") to SupervisorNoticesActivity::class.java
        )
        actions.forEachIndexed { idx, (data, cls) ->
            val (label, _, sub) = data
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(UiKit.outlinedBgRes(this@SupervisorHomeActivity))
                setPadding(UiKit.dp(this@SupervisorHomeActivity, 12), UiKit.dp(this@SupervisorHomeActivity, 12), UiKit.dp(this@SupervisorHomeActivity, 12), UiKit.dp(this@SupervisorHomeActivity, 12))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = UiKit.dp(this@SupervisorHomeActivity, 8)
                }
                isClickable = true
                isFocusable = true
            }
            val index = UiKit.text(this, String.format("%02d", idx + 1), 13f, true, UiKit.primary(this)).apply {
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@SupervisorHomeActivity, 6).toFloat()
                    setColor(UiKit.primaryContainer(this@SupervisorHomeActivity))
                }
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@SupervisorHomeActivity, 38), UiKit.dp(this@SupervisorHomeActivity, 38))
            }
            card.addView(index)
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = UiKit.dp(this@SupervisorHomeActivity, 12)
                }
            }
            col.addView(UiKit.text(this, label, 15f, true, UiKit.ink(this)))
            col.addView(UiKit.text(this, sub, 12f, false, UiKit.inkSecondary(this)))
            card.addView(col)
            card.addView(UiKit.icon(this, R.drawable.ic_chevron_right, 20, UiKit.inkSecondary(this)))
            LumoraMotion.bindPressScale(card, 0.98f)
            card.setOnClickListener {
                startActivity(Intent(this, cls).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP })
                finish()
            }
            c.addView(card)
        }
    }
}
