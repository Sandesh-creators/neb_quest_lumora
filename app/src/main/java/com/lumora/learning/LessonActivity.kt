package com.lumora.learning

import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.lumora.learning.common.AccessibilityStyler
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.MaterialDownloadPill
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.DownloadManager
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Lesson
import com.lumora.learning.data.supabase.StudyMaterial
import com.lumora.learning.reader.MarkdownRenderer
import com.lumora.learning.reader.MarkdownStyle
import com.lumora.learning.reader.MarkdownViewerActivity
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
    private var examplesExpanded = false
    private var lastUnlockedState: Boolean? = null
    private val handler = Handler(Looper.getMainLooper())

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
        findViewById<View>(R.id.btn_examples_toggle).setOnClickListener { toggleExamples() }

        ReaderControls.bind(this, window.decorView, tts, { buildReadableText() })
        loadLesson()
    }

    private fun loadLesson() {
        runAsync({
            val subject = OfflineStore.findSubject(this, subjectName) ?: OfflineStore.builtInSubjects().first()
            val lessons = OfflineStore.lessons(this, subject)
            val found = lessons.firstOrNull { it.id == lessonId }
                ?: lessons.firstOrNull { it.chapterTitle == requestedTitle }
                ?: lessons.firstOrNull()
            val mats = if (found != null) {
                OfflineStore.materials(this, subject, found.id)
                    .filter { it.isPublished && it.conversionStatus != "needs_review" }
            } else emptyList()
            val prog = if (found != null) OfflineStore.getProgressFor(this, found.id) else null
            // Smart default: auto-cache lightweight lesson markdown + quiz JSON, never large PDFs/images.
            if (found != null) {
                try {
                    val quizJson = OfflineStore.quizJsonForSubject(this, subject)
                    DownloadManager.autoCacheLesson(this, subject.id, found, quizJson)
                } catch (_: Exception) {}
            }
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
            // Recompute the persisted unlock flag (lesson read = quiz unlocked)
            val shouldUnlock = readCompleted
            if (p != null && p.unlockedQuiz != shouldUnlock && (readCompleted || completedMaterials.isNotEmpty())) {
                OfflineStore.saveProgress(this, lessonId!!, readCompleted, completedMaterials, shouldUnlock, subjectId)
            }
            updateGateUi(animate = false)
            renderMaterials()
        }
    }

    private fun renderLesson() {
        val l = lesson
        val title = l?.chapterTitle ?: requestedTitle ?: "$subjectName Lesson"
        findViewById<TextView>(R.id.tv_lesson_title).text = title
        findViewById<TextView>(R.id.tv_lesson_subtitle).text =
            "$subjectName · ${l?.estimatedMinutes ?: 20} min · ${l?.difficulty ?: "beginner"}"

        // Subject hero
        val subjectColor = UiKit.subjectColor(this, subjectName)
        val subjectIcon = findViewById<ImageView>(R.id.iv_lesson_subject)
        subjectIcon.setImageResource(UiKit.subjectIcon(subjectName))
        subjectIcon.imageTintList = android.content.res.ColorStateList.valueOf(subjectColor)
        findViewById<TextView>(R.id.tv_lesson_hero_label).text = "$subjectName · Lesson Notes"
        val cached = l != null && DownloadManager.lessonMarkdown(this, l.id) != null
        findViewById<TextView>(R.id.tv_lesson_hero_sub).text = if (cached) "Saved offline · read anytime" else "Auto-cached for offline reading"

        val markdown = resolveMarkdown(l)
        renderMarkdown(markdown)
        renderKeyConcepts(l)
        renderFormula(l, markdown)
        renderExamples(l)
        renderMaterials()
        updateGateUi(animate = false)
        tts.speak(title)

        // Enable "Mark Lesson Read" after meaningful time on screen (or immediately if reduced motion)
        markButtonUnlocked = false
        val btn = findViewById<Button>(R.id.btn_mark_read)
        btn.isEnabled = false
        btn.alpha = 0.55f
        btn.text = "Reading…"
        handler.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            markButtonUnlocked = true
            updateGateUi(animate = false)
        }, if (PreferencesManager.isReducedMotion()) 0L else 3000L)
    }

    private fun resolveMarkdown(l: Lesson?): String {
        if (l == null) {
            val chapter = LessonContent.getChapter(subjectName)
            return chapter?.let {
                "# ${it.chapter}\n\n${it.description}\n\n## Key Concepts\n${it.keyConcepts.joinToString("\n") { c -> "- $c" }}\n\n## Worked Examples\n${it.examples.joinToString("\n") { e -> "- $e" }}"
            } ?: "# $subjectName Lesson\n\nContent will appear once available."
        }
        val cachedMd = DownloadManager.lessonMarkdown(this, l.id)
        if (!cachedMd.isNullOrBlank()) return cachedMd
        if (l.contentMarkdown.isNotBlank()) {
            return if (l.summary.isNotBlank() && !l.contentMarkdown.startsWith(l.summary.take(24))) {
                "## Overview\n${l.summary}\n\n${l.contentMarkdown}"
            } else l.contentMarkdown
        }
        return buildString {
            if (l.summary.isNotBlank()) appendLine(l.summary).appendLine()
            if (l.keyConcepts.isNotEmpty()) {
                appendLine("## Key Concepts")
                l.keyConcepts.forEach { appendLine("- $it") }
                appendLine()
            }
            if (l.examples.isNotEmpty()) {
                appendLine("## Worked Examples")
                l.examples.forEach { appendLine("- $it") }
            }
        }.trim().ifBlank { "Content for this lesson will appear soon." }
    }

    private fun renderMarkdown(markdown: String) {
        val container = findViewById<LinearLayout>(R.id.container_lesson_content)
        container.removeAllViews()
        val tvFallback = findViewById<TextView>(R.id.tv_content)
        try {
            val subjectColor = UiKit.subjectColor(this, subjectName)
            val style = MarkdownStyle(
                baseSizeSp = 15f * PreferencesManager.getFontScale(),
                textColor = UiKit.ink(this),
                headingColor = UiKit.ink(this),
                mutedColor = UiKit.inkSecondary(this),
                accentColor = subjectColor,
                accentContainer = UiKit.subjectTint(this, subjectName),
                codeBg = UiKit.tonal(this),
                cardBg = UiKit.cardBgColor(this),
                dividerColor = UiKit.hairline(this),
                lineSpacingMult = 1.4f * PreferencesManager.getLineSpacing(),
                letterSpacing = PreferencesManager.getLetterSpacing(),
                fontFamily = PreferencesManager.getFontFamily()
            )
            MarkdownRenderer.render(this, container, markdown, style)
            if (container.childCount == 0) {
                tvFallback.visibility = View.VISIBLE
                tvFallback.text = markdown
            } else {
                tvFallback.visibility = View.GONE
            }
        } catch (_: Exception) {
            tvFallback.visibility = View.VISIBLE
            tvFallback.text = markdown
        }
    }

    private fun renderKeyConcepts(l: Lesson?) {
        val card = findViewById<View>(R.id.card_key_concepts)
        val container = findViewById<LinearLayout>(R.id.container_key_concepts)
        container.removeAllViews()
        val concepts = l?.keyConcepts?.takeIf { it.isNotEmpty() } ?: emptyList()
        if (concepts.isEmpty()) {
            card.visibility = View.GONE
            return
        }
        card.visibility = View.VISIBLE
        val accent = UiKit.subjectColor(this, subjectName)
        concepts.take(8).forEach { concept ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, UiKit.dp(this@LessonActivity, 4), 0, UiKit.dp(this@LessonActivity, 4))
            }
            val dot = UiKit.icon(this, R.drawable.ic_check, 18, accent)
            row.addView(dot)
            val tv = UiKit.text(this, concept, 14f, false, UiKit.ink(this)).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = UiKit.dp(this@LessonActivity, 10)
                }
                setLineSpacing(UiKit.dp(this@LessonActivity, 3).toFloat(), 1f)
            }
            row.addView(tv)
            container.addView(row)
        }
    }

    private fun extractFormula(l: Lesson?, markdown: String): String {
        val block = Regex("\\$\\$([\\s\\S]*?)\\$\\$").find(markdown)?.groupValues?.getOrNull(1)?.trim()
        if (!block.isNullOrBlank()) return block
        markdown.lines().firstOrNull { line ->
            val t = line.trim()
            t.length in 4..90 && t.contains("=") && !t.startsWith("-") && !t.startsWith("#") && !t.startsWith("|")
        }?.trim()?.removePrefix("- ")?.let { if (it.isNotBlank()) return it }
        l?.examples?.firstOrNull { it.contains("=") }?.trim()?.let { if (it.isNotBlank()) return it }
        return ""
    }

    private fun renderFormula(l: Lesson?, markdown: String) {
        val card = findViewById<View>(R.id.card_formula)
        val formula = extractFormula(l, markdown)
        if (formula.isBlank()) {
            card.visibility = View.GONE
        } else {
            card.visibility = View.VISIBLE
            findViewById<TextView>(R.id.tv_formula).text = formula
        }
    }

    private fun renderExamples(l: Lesson?) {
        val card = findViewById<View>(R.id.card_examples)
        val container = findViewById<LinearLayout>(R.id.container_examples)
        container.removeAllViews()
        val examples = l?.examples?.filter { it.isNotBlank() } ?: emptyList()
        if (examples.isEmpty()) {
            card.visibility = View.GONE
            return
        }
        card.visibility = View.VISIBLE
        val accent = UiKit.subjectColor(this, subjectName)
        val tint = UiKit.subjectTint(this, subjectName)
        examples.forEachIndexed { index, example ->
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                val bg = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@LessonActivity, 14).toFloat()
                    setColor(tint)
                }
                background = bg
                setPadding(UiKit.dp(this@LessonActivity, 12), UiKit.dp(this@LessonActivity, 10), UiKit.dp(this@LessonActivity, 12), UiKit.dp(this@LessonActivity, 10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = UiKit.dp(this@LessonActivity, 8)
                }
            }
            box.addView(UiKit.minorLabel(this, "Example ${index + 1}").apply {
                setTextColor(accent)
            })
            box.addView(UiKit.text(this, example, 14f, false, UiKit.ink(this)).apply {
                setPadding(0, UiKit.dp(this@LessonActivity, 4), 0, 0)
                setLineSpacing(UiKit.dp(this@LessonActivity, 3).toFloat(), 1f)
            })
            container.addView(box)
        }
        container.visibility = if (examplesExpanded) View.VISIBLE else View.GONE
        findViewById<TextView>(R.id.tv_examples_toggle).text = if (examplesExpanded) "Hide" else "Show ${examples.size}"
    }

    private fun toggleExamples() {
        examplesExpanded = !examplesExpanded
        val container = findViewById<LinearLayout>(R.id.container_examples)
        val label = findViewById<TextView>(R.id.tv_examples_toggle)
        label.text = if (examplesExpanded) "Hide" else "Show ${lesson?.examples?.size ?: 0}"
        if (examplesExpanded) {
            LumoraMotion.slideUpIn(container, 8, LumoraMotion.STANDARD)
            label.background = ContextCompat.getDrawable(this, R.drawable.bg_pill_selected)
            label.setTextColor(UiKit.onPrimary(this))
        } else {
            LumoraMotion.slideDownOut(container, 8, LumoraMotion.MICRO)
            label.background = ContextCompat.getDrawable(this, R.drawable.bg_card_tonal)
            label.setTextColor(UiKit.primary(this))
        }
    }

    private fun renderMaterials() {
        val container = findViewById<LinearLayout>(R.id.container_materials)
        container.removeAllViews()
        if (materials.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No study materials attached to this lesson."))
            return
        }
        val subjectColor = UiKit.subjectColor(this, subjectName)
        val subjectTint = UiKit.subjectTint(this, subjectName)
        materials.forEach { m ->
            val viewed = completedMaterials.contains(m.id)
            val card = UiKit.card(this)
            card.isClickable = true
            val top = UiKit.row(this)
            val title = UiKit.text(this, "${if (m.isRequired) "★ " else ""}${m.title}", 15f, true, UiKit.ink(this)).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            top.addView(title)
            top.addView(UiKit.chip(this, m.materialType.uppercase(), subjectTint, subjectColor))
            card.addView(top)

            val status = when {
                viewed -> "Viewed ✓"
                m.isRequired -> "Required · tap to open"
                else -> "Optional · tap to open"
            }
            card.addView(UiKit.text(this, status, 12f, false, if (viewed) UiKit.success(this) else UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@LessonActivity, 4), 0, UiKit.dp(this@LessonActivity, 8))
            })

            val footer = UiKit.row(this)
            footer.addView(UiKit.chip(
                this,
                if (m.materialType == "markdown" || m.materialType == "note") "Lightweight · auto-cached" else "On demand",
                UiKit.tonal(this), UiKit.inkSecondary(this)
            ))
            footer.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            if (m.materialType != "link") {
                val pill = MaterialDownloadPill(this)
                pill.bind(m, subjectId ?: "", lesson?.id ?: m.lessonId ?: "")
                footer.addView(pill)
            }
            card.addView(footer)
            card.setOnClickListener { openMaterial(m) }
            container.addView(card)
            AccessibilityStyler.applyToView(this, card)
        }
    }

    private fun updateGateUi(animate: Boolean) {
        val required = materials.filter { it.isRequired }
        val doneReq = required.count { completedMaterials.contains(it.id) }
        val materialsDone = doneReq == required.size
        // Knowledge check unlocks when the lesson has been marked read.
        // Required-material completion is tracked separately for the status text.
        val unlocked = readCompleted

        val gateStatus = findViewById<TextView>(R.id.tv_gate_status)
        gateStatus.text = if (unlocked) {
            "Knowledge Check unlocked · lesson read and required materials complete ($doneReq/${required.size})"
        } else {
            val parts = mutableListOf<String>()
            parts.add("Lesson read: ${if (readCompleted) "✓" else "—"}")
            parts.add("Required materials: $doneReq/${required.size}")
            if (!readCompleted) parts.add("Mark read to unlock")
            parts.joinToString(" · ")
        }
        gateStatus.setTextColor(if (unlocked) UiKit.success(this) else UiKit.inkSecondary(this))

        val btnRead = findViewById<Button>(R.id.btn_mark_read)
        btnRead.text = if (readCompleted) "Lesson marked read ✓" else "Mark Lesson Read"
        btnRead.isEnabled = markButtonUnlocked || readCompleted
        btnRead.alpha = if (btnRead.isEnabled) 1f else 0.55f

        val btnQuiz = findViewById<Button>(R.id.btn_knowledge_check)
        btnQuiz.isEnabled = unlocked
        btnQuiz.alpha = if (unlocked) 1f else 0.65f
        btnQuiz.text = if (unlocked) "Start Knowledge Check" else "Knowledge Check Locked"
        val fg = if (unlocked) UiKit.onPrimary(this) else UiKit.onPrimaryContainer(this)
        btnQuiz.setTextColor(fg)
        btnQuiz.setBackgroundResource(if (unlocked) R.drawable.btn_primary else R.drawable.btn_tonal)
        setCompoundTinted(btnQuiz, if (unlocked) R.drawable.ic_unlock else R.drawable.ic_lock, fg)

        if (animate && lastUnlockedState != null && lastUnlockedState != unlocked && unlocked) {
            LumoraMotion.pop(btnQuiz, 1.06f)
            gateStatus.setTextColor(UiKit.success(this))
        }
        lastUnlockedState = unlocked
    }

    private fun setCompoundTinted(button: Button, iconRes: Int, tint: Int) {
        try {
            val d: Drawable = DrawableCompat.wrap(ContextCompat.getDrawable(this, iconRes)!!.mutate())
            DrawableCompat.setTint(d, tint)
            val size = UiKit.dp(this, 18)
            d.setBounds(0, 0, size, size)
            button.setCompoundDrawables(d, null, null, null)
            button.compoundDrawablePadding = UiKit.dp(this, 6)
            button.gravity = Gravity.CENTER
        } catch (_: Exception) {}
    }

    private fun markRead() {
        if (lesson == null) return
        val requiredIds = materials.filter { it.isRequired }.map { it.id }.toSet()
        // Mark all required materials as completed when the lesson is marked read
        completedMaterials = completedMaterials + requiredIds
        readCompleted = true
        val unlocked = requiredIds.all { completedMaterials.contains(it) }
        OfflineStore.saveProgress(this, lesson!!.id, true, completedMaterials, unlocked, subjectId)
        tts.speak("Lesson marked as read")
        LumoraApp.showToast(this, "Lesson marked as read")
        updateGateUi(animate = true)
    }

    private fun openQuizIfUnlocked() {
        val l = lesson ?: return
        // Knowledge check unlocks when the lesson has been marked read.
        if (!readCompleted) {
            LumoraApp.showToast(this, "Mark the lesson as read to unlock the Knowledge Check")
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
        if (m.materialType.lowercase() == "markdown") {
            startActivity(MarkdownViewerActivity.intentForMaterial(
                this, m, subjectId ?: "", subjectName, lesson?.id ?: m.lessonId ?: ""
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
            putExtra("subject_id", subjectId ?: "")
            putExtra("lesson_id", lesson?.id ?: "")
            putExtra("is_required", m.isRequired)
            putExtra("subject_name", subjectName)
            putExtra("lesson_title", lesson?.chapterTitle ?: subjectName)
            putExtra("updated_at", m.updatedAt)
            putExtra("file_size_bytes", m.fileSizeBytes)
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
        val md = resolveMarkdown(l)
        val plain = try { MarkdownRenderer.stripMarkdown(md) } catch (_: Exception) { md }
        return if (plain.isNotBlank()) plain else l.chapterTitle
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        tts.shutdown()
    }
}
