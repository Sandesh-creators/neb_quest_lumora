package com.lumora.learning.teacher

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.RingView
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository
import org.json.JSONArray

class TeacherGradebookActivity : TeacherBaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private var selectedSubject: Subject? = null
    private var loadedSummary: List<StudentSummary> = emptyList()
    private var lessonsCount = 0

    data class StudentSummary(val name: String, val attempts: Int, val avgPercent: Int, val lessonsRead: Int)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Gradebook & Analytics", "Per-student progress for your assigned subjects")
        loadSubjects()
    }

    private fun loadSubjects() {
        runAsync({
            val list = TeacherData.assignedSubjects(this)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                subjects = list
                if (list.isEmpty()) {
                    contentContainer().removeAllViews()
                    contentContainer().addView(UiKit.emptyState(
                        this, R.drawable.ic_award, "No assigned subjects",
                        "A supervisor assigns subjects after approving your teacher account."
                    ))
                    return@runOnUiThread
                }
                if (selectedSubject == null) selectedSubject = list.first()
                render()
                loadGradebook()
            }
        })
    }

    private fun render() {
        val c = contentContainer()
        c.removeAllViews()

        c.addView(UiKit.minorLabel(this, "ASSIGNED SUBJECT"))
        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        subjects.forEachIndexed { index, s ->
            val selected = s.id == selectedSubject?.id
            val chip = TextView(this).apply {
                text = s.name
                textSize = 13f
                gravity = Gravity.CENTER
                minHeight = UiKit.dp(this@TeacherGradebookActivity, 44)
                setPadding(UiKit.dp(this@TeacherGradebookActivity, 12), UiKit.dp(this@TeacherGradebookActivity, 8), UiKit.dp(this@TeacherGradebookActivity, 12), UiKit.dp(this@TeacherGradebookActivity, 8))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = UiKit.dp(this@TeacherGradebookActivity, 6)
                }
                setOnClickListener {
                    if (selectedSubject?.id != s.id) {
                        selectedSubject = s
                        LumoraMotion.pop(this, 1.05f)
                        render()
                        loadGradebook()
                    }
                }
                try { typeface = androidx.core.content.res.ResourcesCompat.getFont(this@TeacherGradebookActivity, R.font.lexend_semibold) } catch (_: Exception) {}
            }
            val color = UiKit.subjectColor(this, s.name)
            val tint = UiKit.subjectTint(this, s.name)
            chip.setTextColor(if (selected) UiKit.onPrimary(this) else color)
            chip.background = GradientDrawable().apply {
                cornerRadius = UiKit.dp(this@TeacherGradebookActivity, 22).toFloat()
                if (selected) setColor(UiKit.primary(this@TeacherGradebookActivity)) else {
                    setColor(tint)
                }
            }
            chipRow.addView(chip)
        }
        val scroll = android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chipRow)
        }
        c.addView(scroll)
        c.addView(UiKit.space(this, 12))
    }

    private fun loadGradebook() {
        val subject = selectedSubject ?: return
        runAsync({
            val summaries = mutableListOf<StudentSummary>()
            var lessonCount = 0
            var remote = false
            if (TeacherData.isRemoteReady(this) && !subject.id.startsWith("local-")) {
                val token = PreferencesManager.getAccessToken() ?: ""
                val profiles = SupabaseRepository.fetchAllProfiles().getOrNull().orEmpty()
                val students = profiles.filter { it.role == "student" }
                val lessonsRes = SupabaseRepository.fetchLessonsForSubjectAll(subject.id)
                val lessons = lessonsRes.getOrNull().orEmpty()
                lessonCount = lessons.size
                val attemptsRes = SupabaseClient.select("quiz_attempts", "select=*&subject_id=eq.${subject.id}&order=created_at.desc&limit=300", token)
                val attempts = attemptsRes.jsonArray() ?: JSONArray()
                val progressRes = SupabaseClient.select("lesson_progress", "select=*&limit=500", token)
                val progress = progressRes.jsonArray() ?: JSONArray()
                val lessonIds = lessons.map { it.id }.toSet()

                val attemptByStudent = mutableMapOf<String, MutableList<Pair<Int, Int>>>()
                for (i in 0 until attempts.length()) {
                    val a = attempts.getJSONObject(i)
                    val sid = a.optString("student_id")
                    attemptByStudent.getOrPut(sid) { mutableListOf() }.add(a.optInt("score") to a.optInt("total_questions"))
                }
                val progressByStudent = mutableMapOf<String, Int>()
                for (i in 0 until progress.length()) {
                    val p = progress.getJSONObject(i)
                    if (p.optBoolean("read_completed") && lessonIds.contains(p.optString("lesson_id"))) {
                        val sid = p.optString("student_id")
                        progressByStudent[sid] = (progressByStudent[sid] ?: 0) + 1
                    }
                }
                val source = if (students.isNotEmpty()) students.map { it.id to (it.fullName.ifBlank { it.email }) } else attemptByStudent.keys.map { it to "Student ${it.take(6)}" }
                source.forEach { (sid, name) ->
                    val atts = attemptByStudent[sid].orEmpty()
                    val totalQ = atts.sumOf { it.second }
                    val score = atts.sumOf { it.first }
                    val avg = if (totalQ > 0) score * 100 / totalQ else 0
                    if (atts.isNotEmpty() || (progressByStudent[sid] ?: 0) > 0) {
                        summaries.add(StudentSummary(name, atts.size, avg, progressByStudent[sid] ?: 0))
                    }
                }
                remote = true
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                lessonsCount = lessonCount
                loadedSummary = summaries.sortedByDescending { it.avgPercent }
                renderSummary(remote)
            }
        })
    }

    private fun renderSummary(remote: Boolean) {
        val c = contentContainer()
        // remove anything below the subject chooser (keep header controls)
        while (c.childCount > 2) c.removeViewAt(c.childCount - 1)
        if (!remote) {
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_cloud_off, "Gradebook needs sync",
                "Connect to Supabase to load student progress. Cached subjects remain available offline."
            ))
            return
        }
        if (loadedSummary.isEmpty()) {
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_clipboard, "No activity yet",
                "No student activity recorded for ${selectedSubject?.name ?: "this subject"} yet. Once students read lessons and take checks, their progress appears here."
            ))
            return
        }
        val subjectName = selectedSubject?.name ?: ""
        val accent = UiKit.subjectColor(this, subjectName)
        val tint = UiKit.subjectTint(this, subjectName)
        val avg = loadedSummary.map { it.avgPercent }.average().toInt()
        val supportCount = loadedSummary.count { it.avgPercent < 50 && it.attempts > 0 }

        // Hero summary card with animated ring
        val hero = UiKit.card(this)
        val heroRow = UiKit.row(this)
        heroRow.gravity = Gravity.CENTER_VERTICAL
        val ring = RingView(this).apply {
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@TeacherGradebookActivity, 96), UiKit.dp(this@TeacherGradebookActivity, 96))
            setRingColors(UiKit.tonal(this@TeacherGradebookActivity), if (avg >= 70) UiKit.success(this@TeacherGradebookActivity) else if (avg >= 50) UiKit.warning(this@TeacherGradebookActivity) else UiKit.danger(this@TeacherGradebookActivity))
            setProgress(0f, animated = false)
        }
        heroRow.addView(ring)
        val heroCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@TeacherGradebookActivity, 16) }
        }
        heroCol.addView(UiKit.minorLabel(this, "CLASS AVERAGE"))
        val tvAvg = UiKit.text(this, "0%", 26f, true, UiKit.ink(this))
        heroCol.addView(tvAvg)
        heroCol.addView(UiKit.text(this, "${loadedSummary.size} active student(s) · $lessonsCount lesson(s)", 12f, false, UiKit.inkSecondary(this)))
        val flagRow = UiKit.row(this)
        flagRow.setPadding(0, UiKit.dp(this@TeacherGradebookActivity, 8), 0, 0)
        flagRow.addView(UiKit.chip(
            this,
            if (supportCount > 0) "! $supportCount need support" else "All steady",
            if (supportCount > 0) UiKit.primaryContainer(this) else tint,
            if (supportCount > 0) UiKit.warning(this) else accent
        ))
        heroCol.addView(flagRow)
        heroRow.addView(heroCol)
        hero.addView(heroRow)
        c.addView(hero)
        LumoraMotion.countUp(tvAvg, 0, avg, suffix = "%")
        ring.setProgress(avg.toFloat(), animated = !isReducedMotion())
        LumoraMotion.entranceView(hero, 0)

        c.addView(UiKit.space(this, 16))
        c.addView(UiKit.text(this, "Student roster", 18f, true, UiKit.ink(this)))
        c.addView(UiKit.space(this, 8))

        loadedSummary.forEachIndexed { index, s ->
            val card = UiKit.card(this)
            val top = UiKit.row(this)
            top.gravity = Gravity.CENTER_VERTICAL
            val avatar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(tint)
                }
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@TeacherGradebookActivity, 40), UiKit.dp(this@TeacherGradebookActivity, 40))
            }
            avatar.addView(UiKit.text(this, s.name.trim().take(1).uppercase().ifBlank { "S" }, 16f, true, accent).apply { gravity = Gravity.CENTER })
            top.addView(avatar)
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@TeacherGradebookActivity, 12) }
            }
            col.addView(UiKit.text(this, s.name, 15f, true, UiKit.ink(this)))
            col.addView(UiKit.text(this, "${s.attempts} attempt(s) · ${s.lessonsRead}/$lessonsCount lessons read", 12f, false, UiKit.inkSecondary(this)))
            top.addView(col)
            val statusColor = if (s.avgPercent >= 70) UiKit.success(this) else if (s.avgPercent >= 50) UiKit.warning(this) else UiKit.danger(this)
            top.addView(UiKit.chip(this, "${s.avgPercent}%", UiKit.tonal(this), statusColor))
            card.addView(top)

            val bar = UiKit.progressBar(this, 100, 0, statusColor)
            val barLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            barLp.topMargin = UiKit.dp(this@TeacherGradebookActivity, 12)
            bar.layoutParams = barLp
            card.addView(bar)
            LumoraMotion.animateProgress(bar, s.avgPercent)

            if (s.avgPercent < 50 && s.attempts > 0) {
                val flag = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = GradientDrawable().apply {
                        cornerRadius = UiKit.dp(this@TeacherGradebookActivity, 12).toFloat()
                        setColor(UiKit.primaryContainer(this@TeacherGradebookActivity))
                    }
                    setPadding(UiKit.dp(this@TeacherGradebookActivity, 10), UiKit.dp(this@TeacherGradebookActivity, 8), UiKit.dp(this@TeacherGradebookActivity, 10), UiKit.dp(this@TeacherGradebookActivity, 8))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        topMargin = UiKit.dp(this@TeacherGradebookActivity, 10)
                    }
                }
                flag.addView(UiKit.icon(this, R.drawable.ic_flag, 16, UiKit.warning(this)))
                flag.addView(UiKit.text(this, "Needs support — struggling with recent topics", 12f, true, UiKit.ink(this)).apply {
                    setPadding(UiKit.dp(this@TeacherGradebookActivity, 6), 0, 0, 0)
                })
                card.addView(flag)
            }
            c.addView(card)
            LumoraMotion.entranceView(card, index + 1)
        }
    }
}
