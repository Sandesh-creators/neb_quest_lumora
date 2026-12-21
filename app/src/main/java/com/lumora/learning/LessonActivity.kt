package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Lesson
import com.lumora.learning.data.supabase.StudyMaterial
import com.lumora.learning.reader.MaterialReaderActivity
import com.lumora.learning.reader.ReaderControls

class LessonActivity : BaseActivity() {

    private lateinit var tts: SpeechHelper
    private var subjectName = "Physics"
    private var subjectId: String? = null
    private var lessonId: String? = null
    private var requestedTitle: String? = null
    private var lesson: Lesson? = null
    private var materials: List<StudyMaterial> = emptyList()
    private var readCompleted = false
    private var completedMaterials: Set<String> = emptySet()
    private var markButtonUnlocked = false
    private var handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lesson)
        tts = SpeechHelper(this)
        applyAccessibility()

        subjectName = intent.getStringExtra("subject") ?: "Physics"
        subjectId = intent.getStringExtra("subject_id")
        lessonId = intent.getStringExtra("lesson_id")
        requestedTitle = intent.getStringExtra("lesson") ?: intent.getStringExtra("chapter_title")

        findViewById<View>(R.id.btn_back).setOnClickListener { tts.stop(); finish() }
        findViewById<View>(R.id.btn_lesson_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.btn_knowledge_check).setOnClickListener { openQuizIfUnlocked() }
        findViewById<View>(R.id.btn_mark_read).setOnClickListener { markRead() }

        ReaderControls.bind(this, window.decorView, tts) { buildReadableText() }
        loadLesson()
    }

    private fun loadLesson() {
        runAsync({
            val subject = OfflineStore.findSubject(this, subjectName) ?: OfflineStore.builtInSubjects().first()
            val lessons = OfflineStore.lessons(this, subject)
            val found = lessons.firstOrNull { it.id == lessonId }
                ?: lessons.firstOrNull { it.chapterTitle == requestedTitle }
                ?: lessons.firstOrNull()
            val mats = if (found != null) OfflineStore.materials(this, subject, found.id) else emptyList()
            val prog = if (found != null) OfflineStore.getProgressFor(this, found.id) else null
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                lesson = found
                materials = mats
                readCompleted = prog?.readCompleted ?: false
                completedMaterials = prog?.materialIds ?: emptySet()
                if (found != null) {
                    if (subjectId == null) subjectId = subject.id
                    lessonId = found.id
                }
                renderLesson()
            }
        })
    }

    override fun onResume() {
        super.onResume()
        if (lessonId != null) {
            val p = OfflineStore.getProgressFor(this, lessonId!!)
            if (p != null) {
                readCompleted = p.readCompleted
                completedMaterials = p.materialIds
            }
            // Recompute the persisted unlock flag (e.g. student opened the last required material after marking read)
            val requiredIds = materials.filter { it.isRequired }.map { it.id }.toSet()
            val shouldUnlock = readCompleted && requiredIds.all { completedMaterials.contains(it) }
            if (p != null && p.unlockedQuiz != shouldUnlock && (readCompleted || completedMaterials.isNotEmpty())) {
                OfflineStore.saveProgress(this, lessonId!!, readCompleted, completedMaterials, shouldUnlock, subjectId)
            }
            updateGateUi()
            renderMaterials()
        }
    }

    private fun renderLesson() {
        val l = lesson
        val title = l?.chapterTitle ?: requestedTitle ?: "$subjectName Lesson"
        findViewById<TextView>(R.id.tv_lesson_title).text = title
        findViewById<TextView>(R.id.tv_lesson_subtitle).text = "$subjectName · ${l?.estimatedMinutes ?: 20} min · ${l?.difficulty ?: "beginner"}"
        findViewById<TextView>(R.id.tv_content).text = buildReadableText()
        renderMaterials()
        updateGateUi()
        tts.speak(title)

        // Enable "Mark Lesson Read" after meaningful time on screen (or immediately if reduced motion)
        markButtonUnlocked = false
        val btn = findViewById<Button>(R.id.btn_mark_read)
        btn.isEnabled = false
        btn.alpha = 0.55f
        btn.text = "Read the lesson… (Mark Read unlocks shortly)"
        handler.postDelayed({
            markButtonUnlocked = true
            updateGateUi()
        }, 3000)
    }

    private fun renderMaterials() {
        val container = findViewById<LinearLayout>(R.id.container_materials)
        container.removeAllViews()
        if (materials.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No study materials attached to this lesson."))
            return
        }
        materials.forEach { m ->
            val viewed = completedMaterials.contains(m.id)
            val card = UiKit.card(this)
            card.isClickable = true
            card.addView(UiKit.text(this, "${if (m.isRequired) "★ " else ""}${m.title}", 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            val typeLabel = m.materialType.uppercase()
            val status = when {
                viewed -> "Viewed ✅"
                m.isRequired -> "Required · tap to open"
                else -> "Optional · tap to open"
            }
            card.addView(UiKit.text(this, "$typeLabel · $status", 12f, false, resources.getColor(if (viewed) R.color.accent_success else R.color.text_secondary_light, theme)))
            card.setOnClickListener { openMaterial(m) }
            container.addView(card)
        }
    }

    private fun updateGateUi() {
        val required = materials.filter { it.isRequired }
        val doneReq = required.count { completedMaterials.contains(it.id) }
        val materialsDone = doneReq == required.size
        val unlocked = readCompleted && materialsDone

        val gateStatus = findViewById<TextView>(R.id.tv_gate_status)
        gateStatus.text = if (unlocked) {
            "✅ Knowledge Check unlocked — lesson read and required materials complete ($doneReq/${required.size})."
        } else {
            buildString {
                append("🔒 Knowledge Check locked · Lesson read: ${if (readCompleted) "✓" else "✗"} · ")
                append("Required materials: $doneReq/${required.size}")
                if (required.isNotEmpty()) {
                    append("\nOpen and mark read: ")
                    append(required.filter { !completedMaterials.contains(it.id) }.joinToString(", ") { it.title })
                }
                if (!readCompleted) append("\nFinish reading and tap \"Mark Lesson Read\".")
            }
        }
        gateStatus.setTextColor(resources.getColor(if (unlocked) R.color.accent_success else R.color.accent_warning, theme))

        val btnRead = findViewById<Button>(R.id.btn_mark_read)
        btnRead.text = if (readCompleted) "Lesson marked read ✓" else "Mark Lesson Read"
        btnRead.isEnabled = markButtonUnlocked || readCompleted
        btnRead.alpha = if (btnRead.isEnabled) 1f else 0.55f

        val btnQuiz = findViewById<Button>(R.id.btn_knowledge_check)
        btnQuiz.isEnabled = unlocked
        btnQuiz.alpha = if (unlocked) 1f else 0.5f
        btnQuiz.text = if (unlocked) "Take Knowledge Check" else "Knowledge Check Locked 🔒"
    }

    private fun markRead() {
        if (lesson == null) return
        val requiredIds = materials.filter { it.isRequired }.map { it.id }.toSet()
        val unlocked = requiredIds.all { completedMaterials.contains(it) }
        readCompleted = true
        OfflineStore.saveProgress(this, lesson!!.id, true, completedMaterials, unlocked, subjectId)
        tts.speak("Lesson marked as read")
        LumoraApp.showToast(this, "Lesson marked as read")
        updateGateUi()
    }

    private fun openQuizIfUnlocked() {
        val l = lesson ?: return
        val required = materials.filter { it.isRequired }.map { it.id }.toSet()
        if (!readCompleted || !required.all { completedMaterials.contains(it) }) {
            LumoraApp.showToast(this, "Complete the lesson and required materials first")
            return
        }
        startActivity(Intent(this, QuizActivity::class.java).apply {
            putExtra("subject", subjectName)
            putExtra("subject_id", subjectId)
            putExtra("lesson_id", l.id)
            putExtra("lesson", l.chapterTitle)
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
            putExtra("subject_id", subjectId ?: "")
            putExtra("lesson_id", lesson?.id ?: "")
            putExtra("is_required", m.isRequired)
            putExtra("subject_name", subjectName)
            putExtra("lesson_title", lesson?.chapterTitle ?: subjectName)
        })
    }

    private fun buildReadableText(): String {
        val l = lesson
        if (l == null) {
            val chapter = LessonContent.getChapter(subjectName)
            return chapter?.let {
                "${it.chapter}\n\n${it.description}\n\nKEY CONCEPTS\n${it.keyConcepts.joinToString("\n") { c -> "• $c" }}\n\nEXAMPLES\n${it.examples.joinToString("\n") { e -> "• $e" }}"
            } ?: "$subjectName Lesson\n\nContent will appear once available."
        }
        return buildString {
            if (l.contentMarkdown.isNotBlank()) {
                if (l.summary.isNotBlank() && !l.contentMarkdown.startsWith(l.summary.take(24))) {
                    appendLine(l.summary); appendLine()
                }
                append(l.contentMarkdown)
            } else {
                if (l.summary.isNotBlank()) { appendLine(l.summary); appendLine() }
                if (l.keyConcepts.isNotEmpty()) {
                    appendLine("KEY CONCEPTS")
                    l.keyConcepts.forEach { appendLine("• $it") }
                    appendLine()
                }
                if (l.examples.isNotEmpty()) {
                    appendLine("WORKED EXAMPLES")
                    l.examples.forEach { appendLine("• $it") }
                }
            }
        }.trim()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        tts.shutdown()
    }
}
