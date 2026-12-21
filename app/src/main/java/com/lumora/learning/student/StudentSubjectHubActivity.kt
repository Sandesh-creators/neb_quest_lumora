package com.lumora.learning.student

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.*
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.LocalProgress
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.cache.SyncManager
import com.lumora.learning.data.supabase.*
import com.lumora.learning.reader.MaterialReaderActivity
import org.json.JSONArray
import org.json.JSONObject

class StudentSubjectHubActivity : BaseActivity() {
    private lateinit var tts: SpeechHelper
    private lateinit var subject: Subject
    private var lessons: List<Lesson> = emptyList()
    private var materialsByLesson: Map<String, List<StudyMaterial>> = emptyMap()
    private var allMaterials: List<StudyMaterial> = emptyList()
    private var progressMap: Map<String, LocalProgress> = emptyMap()
    private var announcements: List<Announcement> = emptyList()
    private var assignments: JSONArray = JSONArray()
    private var currentTab = "lessons"
    private var loaded = false
    private val tabButtons = mapOf(
        "lessons" to R.id.tab_lessons,
        "materials" to R.id.tab_materials,
        "quizzes" to R.id.tab_quizzes,
        "assignments" to R.id.tab_assignments,
        "notices" to R.id.tab_notices
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_subject_hub)
        tts = SpeechHelper(this)
        applyAccessibility()

        val slug = intent.getStringExtra("subject_slug") ?: intent.getStringExtra("subject_name") ?: "physics"
        val name = intent.getStringExtra("subject_name") ?: intent.getStringExtra("subject_slug") ?: "Physics"
        val id = intent.getStringExtra("subject_id")
        subject = OfflineStore.findSubject(this, slug)
            ?: OfflineStore.findSubject(this, name)
            ?: Subject(id ?: "local-${slug.lowercase()}", slug.lowercase(), name, "#3B82F6", "", true)

        findViewById<TextView>(R.id.tv_subject_title).text = subject.name
        findViewById<TextView>(R.id.tv_subject_desc).text = subject.description.ifBlank { "Lessons, materials, quizzes & notices" }

        findViewById<View>(R.id.btn_back).setOnClickListener { finish() }
        tabButtons.forEach { (key, idRes) ->
            findViewById<View>(idRes).setOnClickListener { currentTab = key; updateTabs(); renderTab() }
        }
        bindNav()
        updateTabs()
        reload()
    }

    override fun onResume() {
        super.onResume()
        if (loaded) {
            progressMap = OfflineStore.getProgress(this)
            renderTab()
        }
    }

    private fun bindNav() {
        findViewById<View>(R.id.nav_home).setOnClickListener {
            startActivity(Intent(this, StudentHomeActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP })
            finish()
        }
        findViewById<View>(R.id.nav_subjects).setOnClickListener {
            startActivity(Intent(this, StudentHomeActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP })
            finish()
        }
        findViewById<View>(R.id.nav_lessons).setOnClickListener {
            currentTab = "lessons"; updateTabs(); renderTab()
        }
        findViewById<View>(R.id.nav_games).setOnClickListener {
            startActivity(Intent(this, GameActivity::class.java).apply {
                putExtra("subject", subject.name); putExtra("subject_id", subject.id)
            })
        }
        findViewById<View>(R.id.nav_progress).setOnClickListener {
            startActivity(Intent(this, ProgressActivity::class.java))
        }
    }

    private fun updateTabs() {
        tabButtons.forEach { (key, idRes) ->
            val b = findViewById<Button>(idRes)
            val selected = key == currentTab
            b.setBackgroundResource(if (selected) R.drawable.btn_primary else R.drawable.btn_outline)
            b.setTextColor(if (selected) Color.WHITE else resources.getColor(R.color.accent_primary, theme))
        }
    }

    private fun reload() {
        val online = OfflineStore.isOnline(this) && SupabaseRepository.isConfigured()
        findViewById<TextView>(R.id.tv_hub_offline).visibility = if (online) View.GONE else View.VISIBLE
        runAsync({
            val l = OfflineStore.lessons(this, subject)
            val mats = mutableMapOf<String, List<StudyMaterial>>()
            val all = mutableListOf<StudyMaterial>()
            l.forEach { lesson ->
                val m = OfflineStore.materials(this, subject, lesson.id)
                mats[lesson.id] = m
                all.addAll(m)
            }
            val prog = OfflineStore.getProgress(this)
            val anns = OfflineStore.announcements(this, subject.id)
            var assigns = JSONArray()
            if (online && !subject.id.startsWith("local-")) {
                SupabaseRepository.fetchAssignmentsForSubject(subject.id).getOrNull()?.let { assigns = it }
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                lessons = l
                materialsByLesson = mats
                allMaterials = all
                progressMap = prog
                announcements = anns
                assignments = assigns
                loaded = true
                renderTab()
                updateSummary()
            }
        })
    }

    private fun isUnlocked(lesson: Lesson): Boolean {
        val p = progressMap[lesson.id] ?: return false
        val required = materialsByLesson[lesson.id].orEmpty().filter { it.isRequired }
        return p.readCompleted && required.all { p.materialIds.contains(it.id) }
    }

    private fun updateSummary() {
        val totalRequired = allMaterials.count { it.isRequired }
        val viewed = allMaterials.count { it.isRequired && progressMap.values.any { p -> p.materialIds.contains(it.id) } }
        val readCount = lessons.count { progressMap[it.id]?.readCompleted == true }
        findViewById<TextView>(R.id.tv_progress_summary).text =
            "Lessons read: $readCount/${lessons.size} · Required materials: $viewed/$totalRequired"
    }

    private fun renderTab() {
        val container = findViewById<LinearLayout>(R.id.container_content)
        container.removeAllViews()
        when (currentTab) {
            "lessons" -> renderLessons(container)
            "materials" -> renderMaterials(container)
            "quizzes" -> renderQuizzes(container)
            "assignments" -> renderAssignments(container)
            "notices" -> renderNotices(container)
        }
        updateSummary()
    }

    private fun renderLessons(container: LinearLayout) {
        if (lessons.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No lessons published for ${subject.name} yet."))
            return
        }
        lessons.forEach { lesson ->
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, lesson.chapterTitle, 17f, true, resources.getColor(R.color.text_primary_light, theme)))
            if (lesson.summary.isNotBlank()) card.addView(UiKit.text(this, lesson.summary, 13f, false, resources.getColor(R.color.text_secondary_light, theme)))
            val p = progressMap[lesson.id]
            val status = when {
                isUnlocked(lesson) -> "✅ Lesson read + materials done · Knowledge Check unlocked"
                p?.readCompleted == true -> "📖 Lesson read · complete required materials to unlock quiz"
                else -> "🔒 Not completed yet"
            }
            val statusTv = UiKit.text(this, status, 12f, true, resources.getColor(if (isUnlocked(lesson)) R.color.accent_success else R.color.accent_warning, theme))
            card.addView(UiKit.space(this, 4))
            card.addView(statusTv)
            card.addView(UiKit.text(this, "${lesson.estimatedMinutes} min · ${lesson.difficulty} · ${lesson.keyConcepts.size} key concepts", 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
            card.addView(UiKit.space(this, 8))

            val row = UiKit.row(this)
            val openBtn = UiKit.smallButton(this, "Open Lesson", true)
            openBtn.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = UiKit.dp(this@StudentSubjectHubActivity, 6) }
            openBtn.setOnClickListener { openLesson(lesson) }
            row.addView(openBtn)

            val quizBtn = UiKit.smallButton(this, if (isUnlocked(lesson)) "Knowledge Check" else "Locked 🔒", isUnlocked(lesson))
            quizBtn.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            quizBtn.isEnabled = isUnlocked(lesson)
            quizBtn.setOnClickListener { openQuiz(lesson) }
            row.addView(quizBtn)
            card.addView(row)
            container.addView(card)
        }
    }

    private fun renderMaterials(container: LinearLayout) {
        if (allMaterials.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No study materials uploaded for ${subject.name} yet."))
            return
        }
        allMaterials.forEach { m ->
            val viewed = progressMap.values.any { it.materialIds.contains(m.id) }
            val card = UiKit.card(this)
            card.isClickable = true
            val title = "${if (m.isRequired) "★ " else ""}${m.title}"
            card.addView(UiKit.text(this, title, 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            val badge = buildString {
                append("${m.materialType.uppercase()} · ${if (m.isRequired) "Required" else "Optional"} · ")
                append(if (viewed) "Viewed ✅" else "Not viewed")
                if (m.materialType != "link" && m.materialType != "note") append(" · Offline cache available")
            }
            card.addView(UiKit.text(this, badge, 11f, false, resources.getColor(if (viewed) R.color.accent_success else R.color.text_secondary_light, theme)))
            card.setOnClickListener { openMaterial(m) }
            container.addView(card)
        }
    }

    private fun renderQuizzes(container: LinearLayout) {
        container.addView(UiKit.text(this, "Knowledge Checks & Practice", 16f, true, resources.getColor(R.color.text_primary_light, theme)))
        container.addView(UiKit.emptyText(this, "Questions and options are shuffled every round. Knowledge Checks unlock after completing the lesson and required study materials."))
        lessons.forEach { lesson ->
            val unlocked = isUnlocked(lesson)
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, "${lesson.chapterTitle} — Knowledge Check", 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            val p = progressMap[lesson.id]
            val required = materialsByLesson[lesson.id].orEmpty().count { it.isRequired }
            val done = materialsByLesson[lesson.id].orEmpty().count { it.isRequired && p?.materialIds?.contains(it.id) == true }
            card.addView(UiKit.text(this, if (unlocked) "Unlocked · tap to start" else "Locked · lesson ${if (p?.readCompleted == true) "read ✓" else "not read"} · materials $done/$required", 12f, false, resources.getColor(if (unlocked) R.color.accent_success else R.color.text_secondary_light, theme)))
            val btn = UiKit.smallButton(this, if (unlocked) "Start Knowledge Check" else "Locked 🔒", unlocked)
            btn.isEnabled = unlocked
            btn.setOnClickListener { openQuiz(lesson) }
            card.addView(UiKit.space(this, 6))
            card.addView(btn)
            container.addView(card)
        }
    }

    private fun renderAssignments(container: LinearLayout) {
        if (assignments.length() == 0) {
            container.addView(UiKit.emptyText(this, "No assignments posted for ${subject.name} yet."))
            return
        }
        for (i in 0 until assignments.length()) {
            val o = assignments.getJSONObject(i)
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, o.optString("title"), 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            val instr = o.optString("instructions")
            if (instr.isNotBlank()) card.addView(UiKit.text(this, instr, 13f, false, resources.getColor(R.color.text_secondary_light, theme)))
            val due = o.optString("due_at", "")
            card.addView(UiKit.text(this, if (due.isNotBlank()) "Due: ${due.take(10)}" else "No due date", 11f, false, resources.getColor(R.color.accent_warning, theme)))
            val id = o.optString("id")
            val btn = UiKit.smallButton(this, "Submit", true)
            btn.setOnClickListener { promptSubmit(id) }
            card.addView(UiKit.space(this, 6))
            card.addView(btn)
            container.addView(card)
        }
    }

    private fun renderNotices(container: LinearLayout) {
        if (announcements.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No notices for ${subject.name} yet."))
            return
        }
        announcements.forEach { a ->
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, a.title, 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            card.addView(UiKit.text(this, a.body, 13f, false, resources.getColor(R.color.text_secondary_light, theme)))
            if (a.createdAt.isNotBlank()) card.addView(UiKit.text(this, a.createdAt.take(10), 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
            container.addView(card)
        }
    }

    private fun openLesson(lesson: Lesson) {
        tts.speak(lesson.chapterTitle)
        startActivity(Intent(this, LessonActivity::class.java).apply {
            putExtra("subject", subject.name)
            putExtra("subject_id", subject.id)
            putExtra("lesson_id", lesson.id)
            putExtra("lesson", lesson.chapterTitle)
            putExtra("chapter_title", lesson.chapterTitle)
        })
    }

    private fun openQuiz(lesson: Lesson) {
        startActivity(Intent(this, QuizActivity::class.java).apply {
            putExtra("subject", subject.name)
            putExtra("subject_id", subject.id)
            putExtra("lesson_id", lesson.id)
            putExtra("lesson", lesson.chapterTitle)
        })
    }

    private fun openMaterial(m: StudyMaterial) {
        startActivity(Intent(this, MaterialReaderActivity::class.java).apply {
            putExtra("material_id", m.id)
            putExtra("material_title", m.title)
            putExtra("material_type", m.materialType)
            putExtra("note_text", m.noteText)
            putExtra("external_url", m.externalUrl)
            putExtra("storage_path", m.storagePath)
            putExtra("subject_id", subject.id)
            putExtra("lesson_id", m.lessonId ?: "")
            putExtra("is_required", m.isRequired)
            putExtra("subject_name", subject.name)
            putExtra("lesson_title", lessons.firstOrNull { it.id == m.lessonId }?.chapterTitle ?: subject.name)
        })
    }

    private fun promptSubmit(assignmentId: String) {
        val input = EditText(this).apply {
            hint = "Add a note for your teacher (optional)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minHeight = UiKit.dp(this@StudentSubjectHubActivity, 48)
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@StudentSubjectHubActivity, 16), UiKit.dp(this@StudentSubjectHubActivity, 8), UiKit.dp(this@StudentSubjectHubActivity, 16), 0)
        }
        container.addView(input)
        AlertDialog.Builder(this)
            .setTitle("Submit Assignment")
            .setView(container)
            .setPositiveButton("Submit") { _, _ ->
                val note = input.text.toString().trim()
                if (!SupabaseRepository.isConfigured() || !OfflineStore.isOnline(this)) {
                    toast("Offline: connect to submit assignments")
                    return@setPositiveButton
                }
                runAsync({
                    val res = SupabaseRepository.submitAssignment(assignmentId, note)
                    runOnUiThread { toast(if (res.isSuccess) "Assignment submitted" else "Submit failed: ${res.exceptionOrNull()?.message}") }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun toast(msg: String) = LumoraApp.showToast(this, msg)

    override fun onDestroy() {
        super.onDestroy()
        tts.shutdown()
    }
}
