package com.lumora.learning.student

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.*
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.DownloadUi
import com.lumora.learning.common.LessonBundleToggle
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.MaterialDownloadPill
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.DownloadManager
import com.lumora.learning.data.cache.LocalProgress
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.*
import com.lumora.learning.reader.MarkdownViewerActivity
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
    private var quizJson: String = "[]"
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
        try {
            val sc = UiKit.subjectColor(this, subject.name)
            findViewById<TextView>(R.id.tv_subject_title).setTextColor(sc)
        } catch (_: Exception) {}

        findViewById<View>(R.id.btn_back).setOnClickListener { finish() }
        tabButtons.forEach { (key, idRes) ->
            findViewById<View>(idRes).setOnClickListener { selectTab(key) }
        }
        findViewById<View>(R.id.btn_hub_downloads).setOnClickListener {
            startActivity(Intent(this, DownloadManagerActivity::class.java))
        }
        bindNav()
        updateTabs()
        reload()
        highlightNav()
    }

    override fun onResume() {
        super.onResume()
        if (loaded) {
            progressMap = OfflineStore.getProgress(this)
            renderTab()
        }
        highlightNav()
    }

    /** Highlight the Subjects tab on the student dock. */
    private fun highlightNav() {
        val tv = android.util.TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true)
        val activeInk = UiKit.onPrimaryContainer(this)
        val inactiveInk = UiKit.inkSecondary(this)
        val items = listOf(
            Pair(R.id.nav_home, R.id.nav_home_icon),
            Pair(R.id.nav_subjects, R.id.nav_subjects_icon),
            Pair(R.id.nav_lessons, R.id.nav_lessons_icon),
            Pair(R.id.nav_games, R.id.nav_games_icon),
            Pair(R.id.nav_progress, R.id.nav_progress_icon)
        )
        items.forEach { (id, iconId) ->
            val v = findViewById<View>(id) ?: return@forEach
            val active = id == R.id.nav_subjects
            if (active) v.setBackgroundResource(R.drawable.bg_student_nav_active)
            else if (tv.resourceId != 0) v.setBackgroundResource(tv.resourceId) else v.background = null
            findViewById<ImageView>(iconId)?.imageTintList = ColorStateList.valueOf(if (active) activeInk else inactiveInk)
        }
    }

    private fun selectTab(key: String) {
        if (currentTab == key) return
        currentTab = key
        val container = findViewById<LinearLayout>(R.id.container_content)
        if (!isReducedMotion()) {
            TransitionManager.beginDelayedTransition(container, AutoTransition().apply {
                duration = LumoraMotion.MICRO
            })
        }
        updateTabs()
        renderTab()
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
            selectTab("lessons")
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
            val b = findViewById<TextView>(idRes)
            val selected = key == currentTab
            b.setTextColor(if (selected) UiKit.onPrimary(this) else UiKit.ink(this))
            b.setBackgroundResource(if (selected) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
            b.alpha = if (selected) 1f else 0.86f
        }
    }

    private fun reload() {
        val online = OfflineStore.isOnline(this) && SupabaseRepository.isConfigured()
        setOfflineBanner(!online, animate = false)
        runAsync({
            val l = OfflineStore.lessons(this, subject)
            val mats = mutableMapOf<String, List<StudyMaterial>>()
            val all = mutableListOf<StudyMaterial>()
            l.forEach { lesson ->
                val m = OfflineStore.materials(this, subject, lesson.id)
                    .filter { it.isPublished && it.conversionStatus != "needs_review" }
                mats[lesson.id] = m
                all.addAll(m)
            }
            val prog = OfflineStore.getProgress(this)
            val anns = OfflineStore.announcements(this, subject.id)
            val qJson = OfflineStore.quizJsonForSubject(this, subject)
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
                quizJson = qJson
                loaded = true
                renderTab()
                updateSummary()
            }
        })
    }

    private fun setOfflineBanner(show: Boolean, animate: Boolean) {
        val banner = findViewById<View>(R.id.tv_hub_offline) ?: return
        if (show) {
            banner.visibility = View.VISIBLE
            if (animate && !LumoraMotion.reduced(this)) {
                banner.translationY = -UiKit.dp(this, 24).toFloat()
                banner.alpha = 0f
                banner.animate().translationY(0f).alpha(1f).setDuration(LumoraMotion.STANDARD)
                    .setInterpolator(LumoraMotion.entrance()).start()
            }
        } else banner.visibility = View.GONE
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
        val offlineCount = DownloadManager.getAll(this).count { it.subjectId == subject.id && it.status == "ready" }
        findViewById<TextView>(R.id.tv_progress_summary).text =
            "Read: $readCount/${lessons.size} · Required materials: $viewed/$totalRequired · Offline: $offlineCount item(s)"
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
            container.addView(UiKit.emptyState(this, R.drawable.ic_lesson, "No lessons yet", "No lessons published for ${subject.name} yet. Check back soon."))
            return
        }
        lessons.forEachIndexed { index, lesson ->
            val card = UiKit.card(this)
            val top = UiKit.row(this)
            val title = UiKit.text(this, lesson.chapterTitle, 17f, true, UiKit.ink(this))
            title.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            top.addView(title)
            val unlocked = isUnlocked(lesson)
            val gateChip = UiKit.chip(
                this,
                if (unlocked) "Unlocked" else "Locked",
                if (unlocked) successContainer() else UiKit.tonal(this),
                if (unlocked) UiKit.success(this) else UiKit.inkSecondary(this)
            )
            top.addView(gateChip)
            card.addView(top)

            if (lesson.summary.isNotBlank()) {
                card.addView(UiKit.text(this, lesson.summary, 13f, false, UiKit.inkSecondary(this)).apply {
                    setPadding(0, UiKit.dp(this@StudentSubjectHubActivity, 4), 0, 0)
                })
            }
            val p = progressMap[lesson.id]
            val status = when {
                unlocked -> "Lesson read + required materials complete · Knowledge Check ready"
                p?.readCompleted == true -> "Lesson read · finish required materials to unlock quiz"
                else -> "Not completed yet · open the lesson to begin"
            }
            card.addView(UiKit.text(this, status, 12f, true, if (unlocked) UiKit.success(this) else UiKit.warning(this)).apply {
                setPadding(0, UiKit.dp(this@StudentSubjectHubActivity, 6), 0, 0)
            })
            card.addView(UiKit.text(this, "${lesson.estimatedMinutes} min · ${lesson.difficulty} · ${lesson.keyConcepts.size} key concepts", 12f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@StudentSubjectHubActivity, 2), 0, UiKit.dp(this@StudentSubjectHubActivity, 8))
            })

            // Per-lesson offline bundle toggle
            val mats = materialsByLesson[lesson.id].orEmpty()
            val bundle = LessonBundleToggle(this)
            val required = mats.filter { it.isRequired }
            val reqSize = required.sumOf { it.fileSizeBytes.coerceAtLeast(0) }
            bundle.bind(lesson, subject.id, mats, quizJson) {
                updateSummary()
            }
            val bundleLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiKit.dp(this@StudentSubjectHubActivity, 8)
            }
            bundle.layoutParams = bundleLp
            card.addView(bundle)

            val row = UiKit.row(this)
            val openBtn = UiKit.smallButton(this, "Open Lesson", true)
            openBtn.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = UiKit.dp(this@StudentSubjectHubActivity, 6) }
            openBtn.setOnClickListener { openLesson(lesson) }
            row.addView(openBtn)

            val quizLocked = !unlocked
            val quizBtn = UiKit.smallButton(this, if (unlocked) "Knowledge Check" else "Locked", unlocked)
            quizBtn.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            quizBtn.isEnabled = !quizLocked
            quizBtn.setOnClickListener { openQuiz(lesson) }
            row.addView(quizBtn)
            card.addView(row)
            container.addView(card)
            LumoraMotion.entranceView(card, index)
        }
    }

    private fun renderMaterials(container: LinearLayout) {
        if (allMaterials.isEmpty()) {
            container.addView(UiKit.emptyState(this, R.drawable.ic_folder, "No materials yet", "No study materials uploaded for ${subject.name} yet."))
            return
        }
        container.addView(UiKit.text(this, "Tap a material to open it. Large files download only when you ask.", 12f, false, UiKit.inkSecondary(this)).apply {
            setPadding(0, 0, 0, UiKit.dp(this@StudentSubjectHubActivity, 8))
        })
        allMaterials.forEachIndexed { index, m ->
            val viewed = progressMap.values.any { it.materialIds.contains(m.id) }
            val card = UiKit.card(this)
            card.isClickable = true
            val top = UiKit.row(this)
            val title = UiKit.text(this, "${if (m.isRequired) "★ " else ""}${m.title}", 15f, true, UiKit.ink(this))
            title.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            top.addView(title)
            top.addView(UiKit.chip(this, m.materialType.uppercase(), UiKit.subjectTint(this, subject.name), UiKit.subjectColor(this, subject.name)))
            card.addView(top)

            val badge = buildString {
                append(if (m.isRequired) "Required" else "Optional")
                append(if (viewed) " · Viewed ✓" else " · Not viewed")
            }
            card.addView(UiKit.text(this, badge, 12f, false, if (viewed) UiKit.success(this) else UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@StudentSubjectHubActivity, 4), 0, UiKit.dp(this@StudentSubjectHubActivity, 8))
            })
            val footer = UiKit.row(this)
            val offlineChip = UiKit.chip(this, if (m.materialType == "markdown" || m.materialType == "note") "Lightweight · auto-cached" else "On demand", UiKit.tonal(this), UiKit.inkSecondary(this))
            footer.addView(offlineChip)
            val spacer = View(this)
            footer.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))
            if (m.materialType != "link") {
                val pill = MaterialDownloadPill(this)
                pill.bind(m, subject.id, m.lessonId ?: "")
                footer.addView(pill)
            }
            card.addView(footer)
            card.setOnClickListener { openMaterial(m) }
            container.addView(card)
            LumoraMotion.entranceView(card, index)
        }
    }

    private fun renderQuizzes(container: LinearLayout) {
        container.addView(UiKit.text(this, "Knowledge Checks & Practice", 18f, true, UiKit.ink(this)))
        container.addView(UiKit.text(this, "Questions and options are shuffled every round. Knowledge Checks unlock after completing the lesson and required study materials.", 12f, false, UiKit.inkSecondary(this)).apply {
            setPadding(0, UiKit.dp(this@StudentSubjectHubActivity, 4), 0, UiKit.dp(this@StudentSubjectHubActivity, 12))
        })
        if (lessons.isEmpty()) {
            container.addView(UiKit.emptyState(this, R.drawable.ic_quiz, "No quizzes yet", "Quizzes will appear once lessons are published."))
            return
        }
        lessons.forEachIndexed { index, lesson ->
            val unlocked = isUnlocked(lesson)
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, "${lesson.chapterTitle} — Knowledge Check", 15f, true, UiKit.ink(this)))
            val p = progressMap[lesson.id]
            val required = materialsByLesson[lesson.id].orEmpty().count { it.isRequired }
            val done = materialsByLesson[lesson.id].orEmpty().count { it.isRequired && p?.materialIds?.contains(it.id) == true }
            val sub = if (unlocked) "Unlocked · tap to start" else "Locked · lesson ${if (p?.readCompleted == true) "read ✓" else "not read"} · materials $done/$required"
            card.addView(UiKit.text(this, sub, 12f, false, if (unlocked) UiKit.success(this) else UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@StudentSubjectHubActivity, 4), 0, UiKit.dp(this@StudentSubjectHubActivity, 10))
            })
            val btn = UiKit.smallButton(this, if (unlocked) "Start Knowledge Check" else "Locked", unlocked)
            btn.isEnabled = unlocked
            btn.setOnClickListener { openQuiz(lesson) }
            card.addView(btn)
            container.addView(card)
            LumoraMotion.entranceView(card, index)
        }
    }

    private fun renderAssignments(container: LinearLayout) {
        if (assignments.length() == 0) {
            container.addView(UiKit.emptyState(this, R.drawable.ic_clipboard, "No assignments yet", "No assignments posted for ${subject.name} yet."))
            return
        }
        for (i in 0 until assignments.length()) {
            val o = assignments.getJSONObject(i)
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, o.optString("title"), 15f, true, UiKit.ink(this)))
            val instr = o.optString("instructions")
            if (instr.isNotBlank()) card.addView(UiKit.text(this, instr, 13f, false, UiKit.inkSecondary(this)))
            val due = o.optString("due_at", "")
            card.addView(UiKit.text(this, if (due.isNotBlank()) "Due: ${due.take(10)}" else "No due date", 12f, true, UiKit.warning(this)).apply {
                setPadding(0, UiKit.dp(this@StudentSubjectHubActivity, 6), 0, UiKit.dp(this@StudentSubjectHubActivity, 10))
            })
            val id = o.optString("id")
            val btn = UiKit.smallButton(this, "Submit", true)
            btn.setOnClickListener { promptSubmit(id) }
            card.addView(btn)
            container.addView(card)
            LumoraMotion.entranceView(card, i)
        }
    }

    private fun renderNotices(container: LinearLayout) {
        if (announcements.isEmpty()) {
            container.addView(UiKit.emptyState(this, R.drawable.ic_notifications, "No notices yet", "No notices for ${subject.name} yet."))
            return
        }
        announcements.forEachIndexed { i, a ->
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, a.title, 15f, true, UiKit.ink(this)))
            card.addView(UiKit.text(this, a.body, 13f, false, UiKit.inkSecondary(this)))
            if (a.createdAt.isNotBlank()) card.addView(UiKit.text(this, a.createdAt.take(10), 12f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@StudentSubjectHubActivity, 6), 0, 0)
            })
            container.addView(card)
            LumoraMotion.entranceView(card, i)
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
        if (m.materialType.lowercase() == "markdown") {
            startActivity(MarkdownViewerActivity.intentForMaterial(
                this, m, subject.id, subject.name, m.lessonId ?: lessons.firstOrNull { it.id == m.lessonId }?.id ?: ""
            ))
            return
        }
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
            putExtra("updated_at", m.updatedAt)
            putExtra("file_size_bytes", m.fileSizeBytes)
        })
    }

    private fun promptSubmit(assignmentId: String) {
        val input = EditText(this).apply {
            hint = "Add a note for your teacher (optional)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minHeight = UiKit.dp(this@StudentSubjectHubActivity, 48)
        }
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@StudentSubjectHubActivity, 16), UiKit.dp(this@StudentSubjectHubActivity, 8), UiKit.dp(this@StudentSubjectHubActivity, 16), 0)
        }
        c.addView(input)
        styledDialog()
            .setTitle("Submit Assignment")
            .setView(c)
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

    private fun successContainer(): Int = try { androidx.core.content.ContextCompat.getColor(this, R.color.success_container) } catch (_: Exception) { UiKit.tonal(this) }

    private fun toast(msg: String) = LumoraApp.showToast(this, msg)

    override fun onDestroy() {
        super.onDestroy()
        tts.shutdown()
    }
}
