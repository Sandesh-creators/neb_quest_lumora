package com.lumora.learning.supervisor

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.R
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Announcement
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseRepository

class SupervisorNoticesActivity : SupervisorBaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private var announcements: List<Announcement> = emptyList()
    private var questionCounts: Map<String, Int> = emptyMap()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Notices & Question Bank", "School-wide announcements and subject bank health")
        loadData()
    }

    private fun remoteReady() = SupabaseRepository.isConfigured() && OfflineStore.isOnline(this)

    private fun loadData() {
        val c = contentContainer()
        c.removeAllViews()
        if (!remoteReady()) {
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_cloud_off, "Connect to Supabase",
                "Manage school notices and inspect question bank health when you're online."
            ))
            return
        }
        c.addView(UiKit.emptyText(this, "Loading notices & question bank health…"))
        runAsync({
            val subs = SupabaseRepository.fetchAllSubjects().getOrNull().orEmpty()
            val anns = SupabaseRepository.fetchAnnouncements(null).getOrNull().orEmpty()
            val counts = mutableMapOf<String, Int>()
            subs.forEach { s ->
                counts[s.id] = SupabaseRepository.fetchQuestionsForSubject(s.id).getOrNull()?.size ?: 0
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                subjects = subs
                announcements = anns
                questionCounts = counts
                render()
            }
        })
    }

    private fun render() {
        val c = contentContainer()
        c.removeAllViews()

        val postBtn = UiKit.primaryButton(this, "+ Post School-Wide Notice")
        LumoraMotion.bindPressScale(postBtn)
        postBtn.setOnClickListener { showPostDialog() }
        c.addView(postBtn)
        c.addView(UiKit.space(this, 18))

        c.addView(UiKit.text(this, "Announcements (${announcements.size})", 18f, true, UiKit.ink(this)))
        c.addView(UiKit.space(this, 8))
        if (announcements.isEmpty()) {
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_notifications, "No announcements yet",
                "Post a school-wide notice so students and teachers see it on their home screens."
            ))
        } else {
            announcements.forEachIndexed { index, a ->
                val card = UiKit.card(this)
                val top = UiKit.row(this)
                top.gravity = Gravity.CENTER_VERTICAL
                val iconWrap = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        cornerRadius = UiKit.dp(this@SupervisorNoticesActivity, 12).toFloat()
                        setColor(UiKit.primaryContainer(this@SupervisorNoticesActivity))
                    }
                    layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@SupervisorNoticesActivity, 36), UiKit.dp(this@SupervisorNoticesActivity, 36))
                }
                iconWrap.addView(UiKit.icon(this, R.drawable.ic_notifications, 18, UiKit.primary(this)))
                top.addView(iconWrap)
                val titleCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@SupervisorNoticesActivity, 10) }
                }
                titleCol.addView(UiKit.text(this, a.title, 15f, true, UiKit.ink(this)))
                val scope = if (a.subjectId == null) "School-wide" else (subjects.firstOrNull { it.id == a.subjectId }?.name ?: "Subject")
                titleCol.addView(UiKit.text(this, "$scope · ${a.createdAt.take(10)}", 11f, false, UiKit.inkSecondary(this)))
                top.addView(titleCol)
                top.addView(UiKit.chip(
                    this, scope,
                    if (a.subjectId == null) UiKit.primaryContainer(this) else UiKit.tonal(this),
                    if (a.subjectId == null) UiKit.primary(this) else UiKit.inkSecondary(this)
                ))
                card.addView(top)
                if (a.body.isNotBlank()) {
                    card.addView(UiKit.text(this, a.body, 14f, false, UiKit.inkSecondary(this)).apply {
                        setPadding(0, UiKit.dp(this@SupervisorNoticesActivity, 10), 0, 0)
                    })
                }
                c.addView(card)
                LumoraMotion.entranceView(card, index)
            }
        }

        c.addView(UiKit.space(this, 18))
        c.addView(UiKit.text(this, "Question Bank Health", 18f, true, UiKit.ink(this)))
        c.addView(UiKit.space(this, 8))
        if (subjects.isEmpty()) {
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_quiz, "No subjects yet",
                "Create subjects in Subjects & Assignments to start building question banks."
            ))
        } else {
            val maxCount = (questionCounts.values.maxOrNull() ?: 0).coerceAtLeast(5)
            subjects.forEachIndexed { index, s ->
                val count = questionCounts[s.id] ?: 0
                val statusColor = when {
                    count == 0 -> UiKit.danger(this)
                    count < 5 -> UiKit.warning(this)
                    else -> UiKit.success(this)
                }
                val statusLabel = when {
                    count == 0 -> "Needs questions"
                    count < 5 -> "Low"
                    else -> "Healthy"
                }
                val card = UiKit.card(this)
                val top = UiKit.row(this)
                top.gravity = Gravity.CENTER_VERTICAL
                val color = UiKit.subjectColor(this, s.name)
                val tint = UiKit.subjectTint(this, s.name)
                val iconWrap = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        cornerRadius = UiKit.dp(this@SupervisorNoticesActivity, 12).toFloat()
                        setColor(tint)
                    }
                    layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@SupervisorNoticesActivity, 38), UiKit.dp(this@SupervisorNoticesActivity, 38))
                }
                iconWrap.addView(UiKit.icon(this, UiKit.subjectIcon(s.name), 20, color))
                top.addView(iconWrap)
                val col = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@SupervisorNoticesActivity, 10) }
                }
                col.addView(UiKit.text(this, s.name, 15f, true, UiKit.ink(this)))
                col.addView(UiKit.text(this, "$count question(s) in bank", 12f, false, UiKit.inkSecondary(this)))
                top.addView(col)
                top.addView(UiKit.chip(this, statusLabel, UiKit.tonal(this), statusColor))
                card.addView(top)
                val bar = UiKit.progressBar(this, maxCount, 0, statusColor)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.topMargin = UiKit.dp(this@SupervisorNoticesActivity, 10)
                bar.layoutParams = lp
                card.addView(bar)
                LumoraMotion.animateProgress(bar, count.coerceAtMost(maxCount))
                if (count < 5) {
                    card.addView(UiKit.text(
                        this,
                        if (count == 0) "Students can't take knowledge checks for this subject yet."
                        else "Add a few more questions so knowledge checks feel varied.",
                        12f, false, statusColor
                    ).apply { setPadding(0, UiKit.dp(this@SupervisorNoticesActivity, 8), 0, 0) })
                }
                c.addView(card)
                LumoraMotion.entranceView(card, index)
            }
        }
    }

    private fun showPostDialog() {
        val view = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@SupervisorNoticesActivity, 20), UiKit.dp(this@SupervisorNoticesActivity, 8), UiKit.dp(this@SupervisorNoticesActivity, 20), 0)
        }
        val etTitle = EditText(this).apply {
            hint = "Notice title"
            setBackgroundResource(R.drawable.bg_input)
            setPadding(UiKit.dp(this@SupervisorNoticesActivity, 12), UiKit.dp(this@SupervisorNoticesActivity, 10), UiKit.dp(this@SupervisorNoticesActivity, 12), UiKit.dp(this@SupervisorNoticesActivity, 10))
            minHeight = UiKit.dp(this@SupervisorNoticesActivity, 48)
            setTextColor(UiKit.ink(this@SupervisorNoticesActivity))
            setHintTextColor(UiKit.inkSecondary(this@SupervisorNoticesActivity))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = UiKit.dp(this@SupervisorNoticesActivity, 10) }
        }
        val etBody = EditText(this).apply {
            hint = "Message for all students & teachers"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setBackgroundResource(R.drawable.bg_input)
            setPadding(UiKit.dp(this@SupervisorNoticesActivity, 12), UiKit.dp(this@SupervisorNoticesActivity, 10), UiKit.dp(this@SupervisorNoticesActivity, 12), UiKit.dp(this@SupervisorNoticesActivity, 10))
            minHeight = UiKit.dp(this@SupervisorNoticesActivity, 100)
            setTextColor(UiKit.ink(this@SupervisorNoticesActivity))
            setHintTextColor(UiKit.inkSecondary(this@SupervisorNoticesActivity))
        }
        view.addView(etTitle)
        view.addView(etBody)
        styledDialog()
            .setTitle("School-Wide Announcement")
            .setView(android.widget.ScrollView(this).apply { addView(view) })
            .setPositiveButton("Post") { _, _ ->
                val title = etTitle.text.toString().trim()
                if (title.isBlank()) { toast("Title required"); return@setPositiveButton }
                runAsync({
                    val res = SupabaseRepository.postAnnouncement(title, etBody.text.toString().trim(), null)
                    runOnUiThread {
                        toast(if (res.isSuccess) "School-wide notice posted" else "Failed: ${res.exceptionOrNull()?.message}")
                        loadData()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
