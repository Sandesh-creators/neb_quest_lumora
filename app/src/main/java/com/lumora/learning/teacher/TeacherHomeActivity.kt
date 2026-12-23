package com.lumora.learning.teacher

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.lumora.learning.PreferencesManager
import com.lumora.learning.QuestionLoader
import com.lumora.learning.R
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.LocalCache
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository

class TeacherHomeActivity : TeacherBaseActivity() {

    private var questionsBankSize = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Teacher Overview", "Focused workspace for assigned subjects")
        highlightNav()
        loadOverview()
    }

    override fun onResume() {
        super.onResume()
        highlightNav()
        loadOverview()
    }

    private fun loadOverview() {
        val container = contentContainer()
        container.removeAllViews()
        container.addView(UiKit.emptyText(this, "Loading overview…"))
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

        val hero = UiKit.tonalCard(this)
        hero.addView(UiKit.minorLabel(this, "Focused studio · today's desk").apply {
            setPadding(0, 0, 0, UiKit.dp(this@TeacherHomeActivity, 6))
        })
        hero.addView(UiKit.text(this, "Welcome,\n$name", 22f, true, UiKit.ink(this)))
        val statusRow = UiKit.row(this)
        statusRow.setPadding(0, UiKit.dp(this, 8), 0, 0)
        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (remoteOk) UiKit.success(this@TeacherHomeActivity) else UiKit.warning(this@TeacherHomeActivity))
            }
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@TeacherHomeActivity, 8), UiKit.dp(this@TeacherHomeActivity, 8))
        }
        statusRow.addView(dot)
        statusRow.addView(UiKit.text(
            this,
            if (remoteOk) "Synced with Supabase" else "Offline / cached data — changes queue locally",
            12f, false, UiKit.inkSecondary(this)
        ).apply {
            setPadding(UiKit.dp(this@TeacherHomeActivity, 8), 0, 0, 0)
        })
        hero.addView(statusRow)
        container.addView(hero)

        // 2x2 compact studio stat tiles
        val kpis = listOf(
            Triple("Subjects", subjects.size, R.drawable.ic_subjects) to UiKit.primary(this),
            Triple("Students", students, R.drawable.ic_users) to UiKit.primary(this),
            Triple("To grade", pendingSubmissions, R.drawable.ic_clipboard) to UiKit.warning(this),
            Triple("Attempts", recentAttempts, R.drawable.ic_quiz) to UiKit.success(this)
        )
        kpis.chunked(2).forEachIndexed { rowIndex, pair ->
            val row = UiKit.row(this)
            row.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiKit.dp(this@TeacherHomeActivity, 10)
            }
            pair.forEachIndexed { i, (data, accent) ->
                val (label, value, iconRes) = data
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setBackgroundResource(UiKit.cardBgRes(this@TeacherHomeActivity))
                    setPadding(UiKit.dp(this@TeacherHomeActivity, 12), UiKit.dp(this@TeacherHomeActivity, 12), UiKit.dp(this@TeacherHomeActivity, 12), UiKit.dp(this@TeacherHomeActivity, 12))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (i == 0) marginEnd = UiKit.dp(this@TeacherHomeActivity, 5) else marginStart = UiKit.dp(this@TeacherHomeActivity, 5)
                    }
                    minimumHeight = UiKit.dp(this@TeacherHomeActivity, 84)
                }
                val iconWrap = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        cornerRadius = UiKit.dp(this@TeacherHomeActivity, 10).toFloat()
                        setColor(UiKit.primaryContainer(this@TeacherHomeActivity))
                    }
                    layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@TeacherHomeActivity, 34), UiKit.dp(this@TeacherHomeActivity, 34))
                }
                iconWrap.addView(UiKit.icon(this, iconRes, 18, accent))
                card.addView(iconWrap)
                val col = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = UiKit.dp(this@TeacherHomeActivity, 10)
                    }
                }
                val tvValue = UiKit.text(this, "0", 22f, true, UiKit.ink(this))
                col.addView(tvValue)
                col.addView(UiKit.text(this, label, 11f, false, UiKit.inkSecondary(this)))
                card.addView(col)
                LumoraMotion.countUp(tvValue, 0, value)
                LumoraMotion.entranceView(card, rowIndex * 2 + i)
                row.addView(card)
            }
            container.addView(row)
        }

        container.addView(UiKit.text(this, "Your Assigned Subjects", 18f, true, UiKit.ink(this)).apply {
            setPadding(0, UiKit.dp(this@TeacherHomeActivity, 10), 0, UiKit.dp(this@TeacherHomeActivity, 8))
        })
        if (subjects.isEmpty()) {
            container.addView(UiKit.emptyState(
                this, R.drawable.ic_subjects, "No subjects yet",
                "A supervisor must approve your application and assign subjects before you can publish lessons."
            ))
        } else {
            subjects.forEachIndexed { index, s ->
                val card = UiKit.card(this, LinearLayout.HORIZONTAL)
                card.gravity = Gravity.CENTER_VERTICAL
                card.isClickable = true
                val color = UiKit.subjectColor(this, s.name)
                val tint = UiKit.subjectTint(this, s.name)
                val badge = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        cornerRadius = UiKit.dp(this@TeacherHomeActivity, 14).toFloat()
                        setColor(tint)
                    }
                    layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@TeacherHomeActivity, 44), UiKit.dp(this@TeacherHomeActivity, 44))
                }
                badge.addView(UiKit.icon(this, UiKit.subjectIcon(s.name), 24, color))
                card.addView(badge)
                val col = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = UiKit.dp(this@TeacherHomeActivity, 12)
                    }
                }
                col.addView(UiKit.text(this, s.name, 16f, true, UiKit.ink(this)))
                col.addView(UiKit.text(this, s.description.ifBlank { "Manage lessons, materials, questions & gradebook" }, 12f, false, UiKit.inkSecondary(this)))
                card.addView(col)
                card.addView(UiKit.icon(this, R.drawable.ic_chevron_right, 20, UiKit.inkSecondary(this)))
                card.setOnClickListener {
                    startActivity(Intent(this, TeacherMaterialsActivity::class.java).apply {
                        putExtra("subject_id", s.id)
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    finish()
                }
                container.addView(card)
                LumoraMotion.entranceView(card, index)
            }
        }

        container.addView(UiKit.minorLabel(this, "Studio shortcuts").apply {
            setPadding(0, UiKit.dp(this@TeacherHomeActivity, 10), 0, UiKit.dp(this@TeacherHomeActivity, 8))
        })
        val actions = listOf(
            Triple("Lessons & Materials", R.drawable.ic_lesson, "Markdown lessons & resources") to TeacherMaterialsActivity::class.java,
            Triple("Question Bank", R.drawable.ic_quiz, "Write, edit & preview questions") to TeacherQuestionsActivity::class.java,
            Triple("Assignments", R.drawable.ic_clipboard, "Post tasks and subject notices") to TeacherAssignmentsActivity::class.java,
            Triple("Gradebook", R.drawable.ic_award, "Student progress & support flags") to TeacherGradebookActivity::class.java
        )
        actions.chunked(2).forEachIndexed { rowIndex, pair ->
            val row = UiKit.row(this)
            row.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiKit.dp(this@TeacherHomeActivity, 10)
            }
            pair.forEachIndexed { i, (data, cls) ->
                val (label, iconRes, sub) = data
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundResource(UiKit.cardBgRes(this@TeacherHomeActivity))
                    setPadding(UiKit.dp(this@TeacherHomeActivity, 14), UiKit.dp(this@TeacherHomeActivity, 14), UiKit.dp(this@TeacherHomeActivity, 14), UiKit.dp(this@TeacherHomeActivity, 14))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (i == 0) marginEnd = UiKit.dp(this@TeacherHomeActivity, 5) else marginStart = UiKit.dp(this@TeacherHomeActivity, 5)
                    }
                    minimumHeight = UiKit.dp(this@TeacherHomeActivity, 128)
                    isClickable = true
                    isFocusable = true
                }
                val iconWrap = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        cornerRadius = UiKit.dp(this@TeacherHomeActivity, 10).toFloat()
                        setColor(UiKit.primaryContainer(this@TeacherHomeActivity))
                    }
                    layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@TeacherHomeActivity, 38), UiKit.dp(this@TeacherHomeActivity, 38))
                }
                iconWrap.addView(UiKit.icon(this, iconRes, 20, UiKit.primary(this)))
                card.addView(iconWrap)
                card.addView(UiKit.text(this, label, 13f, true, UiKit.ink(this)).apply {
                    setPadding(0, UiKit.dp(this@TeacherHomeActivity, 10), 0, 0)
                })
                card.addView(UiKit.text(this, sub, 11f, false, UiKit.inkSecondary(this)).apply {
                    maxLines = 2
                    setPadding(0, UiKit.dp(this@TeacherHomeActivity, 2), 0, 0)
                })
                LumoraMotion.bindPressScale(card, 0.98f)
                card.setOnClickListener {
                    startActivity(Intent(this, cls).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP })
                    finish()
                }
                row.addView(card)
                LumoraMotion.entranceView(card, rowIndex * 2 + i)
            }
            container.addView(row)
        }
        container.addView(UiKit.text(this, "Question bank reference count: $questionsBankSize bundled / synced questions", 11f, false, UiKit.inkSecondary(this)).apply {
            setPadding(0, UiKit.dp(this@TeacherHomeActivity, 6), 0, 0)
        })
    }
}
