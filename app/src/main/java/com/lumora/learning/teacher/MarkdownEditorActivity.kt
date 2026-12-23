package com.lumora.learning.teacher

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.AccessibilityStyler
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.DownloadManager
import com.lumora.learning.data.cache.LocalCache
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Lesson
import com.lumora.learning.data.supabase.StudyMaterial
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository
import com.lumora.learning.reader.MarkdownRenderer
import com.lumora.learning.reader.MarkdownStyle
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Teacher Markdown Studio:
 * Edit / Preview / Split modes, quick-format toolbar above the keyboard, .md import,
 * readability hints, and Save Draft / Save & Publish to lesson notes and/or standalone
 * markdown study materials. AI conversion drafts show a Needs Review badge and can be
 * verified then approved (never auto-published).
 */
class MarkdownEditorActivity : TeacherBaseActivity() {

    private var subjectId = ""
    private var subjectName = ""
    private var lessonId = ""
    private var lessonTitle = ""
    private var materialId = ""
    private var sourceMaterialId = ""
    private var conversionStatus = "none"
    private var initialMarkdown = ""
    private var initialTitle = ""
    private var storagePathExtra = ""
    private var initialPublished = true
    private val handler = Handler(Looper.getMainLooper())
    private var mode = "edit"
    private var currentLesson: Lesson? = null

    private lateinit var etMarkdown: EditText
    private lateinit var etTitle: EditText
    private lateinit var editorPane: LinearLayout
    private lateinit var previewPane: LinearLayout
    private lateinit var splitRoot: LinearLayout
    private lateinit var containerPreview: LinearLayout
    private lateinit var tabEdit: TextView
    private lateinit var tabPreview: TextView
    private lateinit var tabSplit: TextView
    private lateinit var switchLesson: SwitchCompat
    private lateinit var switchMaterial: SwitchCompat
    private lateinit var switchPublish: SwitchCompat
    private lateinit var readabilityChip: TextView
    private lateinit var badge: TextView

    private val previewRunnable = Runnable { renderPreview() }
    private val readabilityRunnable = Runnable { updateReadability() }

    private val isAiDraft get() = conversionStatus == "needs_review" || sourceMaterialId.isNotBlank()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_markdown_editor)

        subjectId = intent.getStringExtra("subject_id") ?: ""
        subjectName = intent.getStringExtra("subject_name") ?: ""
        lessonId = intent.getStringExtra("lesson_id") ?: ""
        lessonTitle = intent.getStringExtra("lesson_title") ?: ""
        materialId = intent.getStringExtra("material_id") ?: ""
        sourceMaterialId = intent.getStringExtra("source_material_id") ?: ""
        conversionStatus = intent.getStringExtra("conversion_status") ?: "none"
        initialMarkdown = intent.getStringExtra("initial_markdown") ?: ""
        initialTitle = intent.getStringExtra("material_title") ?: intent.getStringExtra("lesson_title") ?: ""
        storagePathExtra = intent.getStringExtra("storage_path") ?: ""
        initialPublished = intent.getBooleanExtra("is_published", !isAiDraft)
        val preferMaterial = intent.getBooleanExtra("prefer_material", false)

        etMarkdown = findViewById(R.id.et_markdown)
        etTitle = findViewById(R.id.et_editor_title)
        editorPane = findViewById(R.id.editor_pane)
        previewPane = findViewById(R.id.preview_pane)
        splitRoot = findViewById(R.id.split_root)
        containerPreview = findViewById(R.id.container_preview)
        tabEdit = findViewById(R.id.tab_edit)
        tabPreview = findViewById(R.id.tab_preview)
        tabSplit = findViewById(R.id.tab_split)
        switchLesson = findViewById(R.id.switch_save_lesson)
        switchMaterial = findViewById(R.id.switch_save_material)
        switchPublish = findViewById(R.id.switch_editor_publish)
        readabilityChip = findViewById(R.id.tv_readability_chip)
        badge = findViewById(R.id.tv_editor_badge)

        findViewById<View>(R.id.btn_editor_back).setOnClickListener { finish() }
        findViewById<View>(R.id.btn_editor_save_draft).setOnClickListener { save(publish = false) }
        findViewById<View>(R.id.btn_editor_publish).setOnClickListener { save(publish = true) }

        val subtitle = findViewById<TextView>(R.id.tv_editor_subtitle)
        subtitle.text = listOf(subjectName, lessonTitle).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Write, preview and publish beautiful notes" }

        // Target switches setup
        if (lessonId.isBlank()) {
            switchLesson.isChecked = false
            switchLesson.isEnabled = false
            switchLesson.alpha = 0.45f
            switchMaterial.isChecked = true
        } else if (materialId.isNotBlank()) {
            switchLesson.isChecked = false
            switchMaterial.isChecked = true
        } else if (preferMaterial) {
            switchLesson.isChecked = false
            switchMaterial.isChecked = true
        } else {
            switchLesson.isChecked = true
            switchMaterial.isChecked = false
        }
        switchPublish.isChecked = initialPublished
        switchPublish.setOnCheckedChangeListener { _, _ -> updateBadge() }
        switchLesson.setOnCheckedChangeListener { _, _ -> updateBadge() }
        switchMaterial.setOnCheckedChangeListener { _, _ -> updateBadge() }

        etTitle.setText(initialTitle)
        etMarkdown.setText(initialMarkdown)
        applyAccessibility()
        applyToolbar()
        updateBadge()
        updatePublishButtonLabel()
        updateReadability()

        etMarkdown.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                handler.removeCallbacks(readabilityRunnable)
                handler.postDelayed(readabilityRunnable, 180)
                if (mode != "edit") {
                    handler.removeCallbacks(previewRunnable)
                    if (LumoraMotion.reduced(this@MarkdownEditorActivity)) renderPreview()
                    else handler.postDelayed(previewRunnable, 320)
                }
            }
        })
        etTitle.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (mode != "edit") schedulePreview()
            }
        })

        tabEdit.setOnClickListener { selectMode("edit") }
        tabPreview.setOnClickListener { selectMode("preview") }
        tabSplit.setOnClickListener { selectMode("split") }
        editorPane.visibility = View.VISIBLE
        previewPane.visibility = View.GONE
        applyTabStyles()

        if (initialMarkdown.isBlank() && materialId.isNotBlank()) loadExistingMaterialText()
        if (initialMarkdown.isBlank() && lessonId.isNotBlank() && !preferMaterial) loadExistingLesson()
    }

    // ---------------- loading ----------------
    private fun loadExistingMaterialText() {
        val id = materialId
        val path = storagePathExtra
        runAsync({
            var text = try { DownloadManager.readText(this, id) ?: "" } catch (_: Exception) { "" }
            if (text.isBlank()) {
                val mats = try {
                    val subject = OfflineStore.subjects(this).firstOrNull { it.id == subjectId }
                    if (subject != null) OfflineStore.materials(this, subject, lessonId) else emptyList()
                } catch (_: Exception) { emptyList() }
                val mat = mats.firstOrNull { it.id == id }
                if (mat != null && mat.noteText.isNotBlank()) text = mat.noteText
            }
            if (text.isBlank() && path.isNotBlank() && TeacherData.isRemoteReady(this)) {
                val bytes = SupabaseClient.download("study-materials", path, PreferencesManager.getAccessToken() ?: "")
                if (bytes != null && bytes.isNotEmpty()) text = String(bytes)
            }
            if (text.isNotBlank()) {
                val loaded = text
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (etMarkdown.text.isNullOrBlank()) {
                        etMarkdown.setText(loaded)
                        initialMarkdown = loaded
                    }
                }
            }
        })
    }

    private fun loadExistingLesson() {
        val id = lessonId
        runAsync({
            val subject = OfflineStore.subjects(this).firstOrNull { it.id == subjectId }
            var found: Lesson? = null
            if (subject != null) found = OfflineStore.lessons(this, subject).firstOrNull { it.id == id }
            if (found == null && TeacherData.isRemoteReady(this) && subjectId.isNotBlank()) {
                found = SupabaseRepository.fetchLessonsForSubjectAll(subjectId).getOrNull()?.firstOrNull { it.id == id }
            }
            if (found != null) {
                val l = found
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    currentLesson = l
                    if (etTitle.text.isNullOrBlank()) etTitle.setText(l.chapterTitle)
                    if (etMarkdown.text.isNullOrBlank() && l.contentMarkdown.isNotBlank()) {
                        etMarkdown.setText(l.contentMarkdown)
                        initialMarkdown = l.contentMarkdown
                    }
                    switchPublish.isChecked = l.isPublished
                    updateBadge()
                }
            }
        })
    }

    // ---------------- tabs / preview ----------------
    private fun selectMode(newMode: String) {
        if (mode == newMode) return
        val oldMode = mode
        mode = newMode
        applyTabStyles()
        val wide = resources.configuration.smallestScreenWidthDp >= 600
        when (mode) {
            "edit" -> {
                splitRoot.orientation = LinearLayout.HORIZONTAL
                previewPane.visibility = View.GONE
                editorPane.visibility = View.VISIBLE
                setPaneWeight(editorPane, 1f)
                setPaneWeight(previewPane, 0f)
                fadeIn(editorPane)
            }
            "preview" -> {
                splitRoot.orientation = LinearLayout.HORIZONTAL
                editorPane.visibility = View.GONE
                previewPane.visibility = View.VISIBLE
                setPaneWeight(editorPane, 0f)
                setPaneWeight(previewPane, 1f)
                setPreviewMargin(horizontal = true, startDp = 0)
                renderPreview()
                fadeIn(previewPane)
            }
            "split" -> {
                splitRoot.orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
                editorPane.visibility = View.VISIBLE
                previewPane.visibility = View.VISIBLE
                setPaneWeight(editorPane, 1f)
                setPaneWeight(previewPane, 1f)
                setPreviewMargin(horizontal = wide, startDp = if (wide) 10 else 0, topDp = if (wide) 0 else 8)
                renderPreview()
                if (oldMode != "split") fadeIn(previewPane)
            }
        }
        if (mode == "split" && oldMode == "preview") fadeIn(editorPane)
    }

    private fun setPaneWeight(view: View, weight: Float) {
        val lp = (view.layoutParams as? LinearLayout.LayoutParams) ?: return
        if (splitRoot.orientation == LinearLayout.VERTICAL) {
            lp.width = LinearLayout.LayoutParams.MATCH_PARENT
            lp.height = 0
        } else {
            lp.width = 0
            lp.height = LinearLayout.LayoutParams.MATCH_PARENT
        }
        lp.weight = weight
        view.layoutParams = lp
    }

    private fun setPreviewMargin(horizontal: Boolean, startDp: Int, topDp: Int = 0) {
        val lp = (previewPane.layoutParams as? LinearLayout.LayoutParams) ?: return
        lp.marginStart = UiKit.dp(this, startDp)
        lp.topMargin = UiKit.dp(this, topDp)
        previewPane.layoutParams = lp
    }

    private fun fadeIn(view: View) {
        if (LumoraMotion.reduced(this)) {
            view.alpha = 1f
            return
        }
        view.alpha = 0f
        view.animate().alpha(1f).setDuration(200).setInterpolator(LumoraMotion.entrance()).start()
    }

    private fun applyTabStyles() {
        styleTab(tabEdit, mode == "edit")
        styleTab(tabPreview, mode == "preview")
        styleTab(tabSplit, mode == "split")
    }

    private fun styleTab(tab: TextView, selected: Boolean) {
        if (selected) {
            tab.setBackgroundResource(R.drawable.bg_pill_selected)
            tab.setTextColor(UiKit.onPrimary(this))
        } else {
            tab.setBackgroundResource(R.drawable.bg_pill_unselected)
            tab.setTextColor(UiKit.ink(this))
        }
    }

    private fun schedulePreview() {
        handler.removeCallbacks(previewRunnable)
        if (LumoraMotion.reduced(this)) renderPreview() else handler.postDelayed(previewRunnable, 300)
    }

    private fun renderPreview() {
        val md = etMarkdown.text?.toString().orEmpty()
        val height = containerPreview.height
        val style = MarkdownStyle(
            baseSizeSp = 14.5f,
            textColor = UiKit.ink(this),
            headingColor = UiKit.ink(this),
            mutedColor = UiKit.inkSecondary(this),
            accentColor = UiKit.primary(this),
            accentContainer = UiKit.primaryContainer(this),
            codeBg = UiKit.tonal(this),
            cardBg = UiKit.cardBgColor(this),
            dividerColor = UiKit.hairline(this),
            lineSpacingMult = 1.35f,
            fontFamily = PreferencesManager.getFontFamily(),
            maxWidthDp = 640
        )
        val holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (md.isBlank()) {
            holder.addView(UiKit.emptyState(this, R.drawable.ic_markdown, "Nothing to preview yet", "Start typing Markdown on the left and your formatted notes will appear here."))
            containerPreview.removeAllViews()
            containerPreview.addView(holder)
            return
        }
        MarkdownRenderer.render(this, holder, md, style)
        containerPreview.removeAllViews()
        containerPreview.addView(holder, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        if (height > 0) containerPreview.layoutParams = containerPreview.layoutParams.apply { this.height = LinearLayout.LayoutParams.WRAP_CONTENT }
    }

    // ---------------- quick-format toolbar ----------------
    private fun applyToolbar() {
        val bar = findViewById<LinearLayout>(R.id.toolbar_actions)
        bar.removeAllViews()
        data class Tool(val label: String, val desc: String, val action: () -> Unit)
        val tools = listOf(
            Tool("H1", "Heading 1") { prefixLine("# ") },
            Tool("H2", "Heading 2") { prefixLine("## ") },
            Tool("B", "Bold") { wrapSelection("**", "**", "bold text") },
            Tool("I", "Italic") { wrapSelection("*", "*", "italic text") },
            Tool("• List", "Bullet list") { prefixLine("- ") },
            Tool("1. List", "Numbered list") { prefixLine("1. ") },
            Tool("Quote", "Quote or callout") { prefixLine("> ") },
            Tool("∑ Formula", "Formula block") { insertFormula() },
            Tool("▦ Table", "Table template") { insertTable() },
            Tool("Link", "Insert link") { wrapSelection("[", "](https://)", "link text") },
            Tool("Image", "Insert image") { wrapSelection("![", "](https://)", "alt text") },
            Tool("Import .md", "Import Markdown file") { importMarkdownFile() }
        )
        tools.forEach { tool ->
            val tv = TextView(this).apply {
                text = tool.label
                textSize = 12f
                setTextColor(UiKit.ink(this@MarkdownEditorActivity))
                setTypeface(androidx.core.content.res.ResourcesCompat.getFont(this@MarkdownEditorActivity, R.font.lexend_semibold))
                setPadding(UiKit.dp(this@MarkdownEditorActivity, 12), 0, UiKit.dp(this@MarkdownEditorActivity, 12), 0)
                minHeight = UiKit.dp(this@MarkdownEditorActivity, 48)
                minWidth = UiKit.dp(this@MarkdownEditorActivity, 48)
                gravity = Gravity.CENTER
                setBackgroundResource(R.drawable.bg_pill_unselected)
                isClickable = true
                isFocusable = true
                contentDescription = tool.desc
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, UiKit.dp(this@MarkdownEditorActivity, 48)
                ).apply { marginEnd = UiKit.dp(this@MarkdownEditorActivity, 6) }
                setOnClickListener {
                    LumoraMotion.bindPressScale(this, 0.95f)
                    tool.action()
                }
                AccessibilityStyler.applyToView(this@MarkdownEditorActivity, this)
            }
            bar.addView(tv)
        }
    }

    private fun prefixLine(prefix: String) {
        val editable = etMarkdown.text ?: return
        val selStart = etMarkdown.selectionStart.coerceAtLeast(0).coerceAtMost(editable.length)
        var lineStart = selStart
        while (lineStart > 0 && editable[lineStart - 1] != '\n') lineStart--
        val lineEnd = editable.indexOf('\n', selStart).let { if (it < 0) editable.length else it }
        val currentLine = editable.subSequence(lineStart, lineEnd).toString()
        val already = currentLine.startsWith(prefix) || (prefix.startsWith("#") && currentLine.startsWith("#"))
        if (already) {
            val existingPrefix = Regex("^(#{1,6}\\s+|[-*>]\\s+|\\d+[.)]\\s+)").find(currentLine)?.value ?: prefix
            editable.delete(lineStart, lineStart + existingPrefix.length)
        } else {
            editable.insert(lineStart, prefix)
        }
        etMarkdown.setSelection((etMarkdown.selectionStart).coerceIn(0, editable.length))
    }

    private fun wrapSelection(prefix: String, suffix: String, placeholder: String) {
        val editable = etMarkdown.text ?: return
        val start = etMarkdown.selectionStart.coerceAtLeast(0).coerceAtMost(editable.length)
        val end = etMarkdown.selectionEnd.coerceAtLeast(0).coerceAtMost(editable.length)
        val selStart = minOf(start, end)
        val selEnd = maxOf(start, end)
        val selected = editable.subSequence(selStart, selEnd).toString()
        if (selected.isEmpty()) {
            val insert = prefix + placeholder + suffix
            editable.insert(selStart, insert)
            etMarkdown.setSelection(selStart + prefix.length + placeholder.length)
        } else {
            editable.replace(selStart, selEnd, prefix + selected + suffix)
            etMarkdown.setSelection(selStart + prefix.length + selected.length)
        }
    }

    private fun insertFormula() {
        val editable = etMarkdown.text ?: return
        val start = etMarkdown.selectionStart.coerceAtLeast(0).coerceAtMost(editable.length)
        val end = etMarkdown.selectionEnd.coerceAtLeast(0).coerceAtMost(editable.length)
        val selStart = minOf(start, end); val selEnd = maxOf(start, end)
        val selected = editable.subSequence(selStart, selEnd).toString().ifBlank { "E = mc^2" }
        val before = if (selStart > 0 && editable[selStart - 1] != '\n') "\n" else ""
        val block = "${before}$$\n$selected\n$$\n"
        editable.replace(selStart, selEnd, block)
        etMarkdown.setSelection(selStart + before.length + 3)
    }

    private fun insertTable() {
        val editable = etMarkdown.text ?: return
        val pos = etMarkdown.selectionStart.coerceAtLeast(0).coerceAtMost(editable.length)
        val before = if (pos > 0 && editable[pos - 1] != '\n') "\n\n" else ""
        val table = "| Concept | Explanation |\n| --- | --- |\n|  |  |\n\n"
        editable.insert(pos, before + table)
        etMarkdown.setSelection(pos + before.length + 2)
    }

    private fun importMarkdownFile() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/markdown", "text/x-markdown", "text/plain"))
            }
            startActivityForResult(intent, REQ_IMPORT_MD)
        } catch (_: Exception) {
            LumoraApp.showToast(this, "No file picker available")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_IMPORT_MD && resultCode == RESULT_OK && data?.data != null) {
            val uri = data.data!!
            val name = queryDisplayName(uri) ?: uri.lastPathSegment ?: "imported.md"
            runAsync({
                val text = try {
                    contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                } catch (_: Exception) { "" }
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (text.isBlank()) {
                        LumoraApp.showToast(this, "Could not read that Markdown file")
                        return@runOnUiThread
                    }
                    etMarkdown.setText(text)
                    if (etTitle.text.isNullOrBlank()) {
                        etTitle.setText(name.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim())
                    }
                    LumoraApp.showToast(this, "Imported ${name.replaceFirstChar { it.uppercase() }}")
                    if (mode != "edit") schedulePreview()
                }
            })
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        var name: String? = null
        try {
            contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = c.getString(idx)
                }
            }
        } catch (_: Exception) {}
        return name
    }

    // ---------------- readability ----------------
    private data class Readability(val longParagraphs: Int, val words: Int, val minutes: Int)

    private fun analyze(markdown: String): Readability {
        var words = 0
        var longParas = 0
        val blocks = markdown.replace("\r\n", "\n").split(Regex("\\n\\s*\\n"))
        blocks.forEach { block ->
            val trimmed = block.trim()
            if (trimmed.isEmpty()) return@forEach
            val lines = trimmed.lines().map { it.trim() }
            val structural = lines.any {
                it.startsWith("#") || it.startsWith("- ") || it.startsWith("* ") || it.startsWith("+ ") ||
                    Regex("^\\d+[.)]\\s+").containsMatchIn(it) || it.startsWith(">") ||
                    it.startsWith("|") || it.startsWith("$$") || it.startsWith("```") ||
                    it.startsWith("![") || Regex("^(-{3,}|\\*{3,}|_{3,})$").matches(it)
            }
            val text = lines.joinToString(" ").replace(Regex("[#*>\\-`|$]+"), " ").trim()
            val count = text.split(Regex("\\s+")).count { it.isNotBlank() }
            words += count
            if (!structural && count > 80) longParas++
        }
        return Readability(longParas, words, maxOf(1, (words + 199) / 200))
    }

    private fun updateReadability() {
        val md = etMarkdown.text?.toString().orEmpty()
        val r = analyze(md)
        readabilityChip.text = if (r.longParagraphs > 0) {
            "Readability: ${r.longParagraphs} long paragraph(s) — break up with headings or bullets"
        } else {
            "Readable · ${r.words} word(s) · ~${r.minutes} min read"
        }
        val warnBg = try { androidx.core.content.ContextCompat.getColor(this, R.color.warning_container) } catch (_: Exception) { UiKit.tonal(this) }
        val warnFg = UiKit.warning(this)
        if (r.longParagraphs > 0) {
            readabilityChip.setTextColor(warnFg)
            readabilityChip.background = pillBg(warnBg)
        } else {
            readabilityChip.setTextColor(UiKit.inkSecondary(this))
            readabilityChip.background = pillBg(UiKit.tonal(this))
        }
    }

    private fun pillBg(color: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = UiKit.dp(this@MarkdownEditorActivity, 28).toFloat()
        setColor(color)
    }

    // ---------------- badges / labels ----------------
    private fun updateBadge() {
        val status = conversionStatus
        val (text, bg, fg) = when {
            isAiDraft && switchPublish.isChecked.not() && status == "needs_review" -> Triple("Needs review", warningBg(), UiKit.warning(this))
            isAiDraft && status == "needs_review" && switchPublish.isChecked -> Triple("Needs review", warningBg(), UiKit.warning(this))
            status == "approved" -> Triple("Approved", successBg(), UiKit.success(this))
            switchPublish.isChecked -> Triple("Published", successBg(), UiKit.success(this))
            else -> Triple("Draft", UiKit.tonal(this), UiKit.inkSecondary(this))
        }
        badge.visibility = if (text.isBlank()) View.GONE else View.VISIBLE
        badge.text = text.uppercase()
        badge.setTextColor(fg)
        badge.background = pillBg(bg)
        updatePublishButtonLabel()
    }

    private fun warningBg(): Int = try { androidx.core.content.ContextCompat.getColor(this, R.color.warning_container) } catch (_: Exception) { UiKit.tonal(this) }
    private fun successBg(): Int = try { androidx.core.content.ContextCompat.getColor(this, R.color.success_container) } catch (_: Exception) { UiKit.tonal(this) }

    private fun updatePublishButtonLabel() {
        val btn = findViewById<Button>(R.id.btn_editor_publish)
        btn.text = if (isAiDraft && conversionStatus == "needs_review") "Approve & Publish" else "Save & Publish"
    }

    // ---------------- save / publish ----------------
    private fun save(publish: Boolean) {
        val markdown = etMarkdown.text?.toString().orEmpty().trim()
        if (markdown.isBlank()) {
            LumoraApp.showToast(this, "Write some notes before saving")
            return
        }
        val title = etTitle.text?.toString().orEmpty().trim().ifBlank {
            lessonTitle.ifBlank { if (materialId.isNotBlank()) "Untitled notes" else "Lesson notes" }
        }
        val wantLesson = switchLesson.isChecked && lessonId.isNotBlank()
        val wantMaterial = switchMaterial.isChecked || !wantLesson
        if (!wantLesson && !wantMaterial) {
            LumoraApp.showToast(this, "Choose where to save: lesson notes, a standalone .md, or both")
            return
        }
        val published = publish && (switchPublish.isChecked || isAiDraft)
        val approveAi = publish && isAiDraft
        val aiConversionOut = if (approveAi) "approved" else if (conversionStatus == "needs_review") "needs_review" else "none"

        val btnDraft = findViewById<Button>(R.id.btn_editor_save_draft)
        val btnPublish = findViewById<Button>(R.id.btn_editor_publish)
        btnDraft.isEnabled = false; btnPublish.isEnabled = false

        val remote = TeacherData.isRemoteReady(this) && SupabaseRepository.isConfigured() && !subjectId.startsWith("local-")
        val sId = subjectId
        val lId = lessonId
        val mId = materialId
        val srcId = sourceMaterialId
        val subjName = subjectName

        runAsync({
            var errorMsg: String? = null
            var newMaterialId = mId
            try {
                if (remote) {
                    val token = PreferencesManager.getAccessToken() ?: ""
                    if (wantMaterial) {
                        val bytes = markdown.toByteArray(Charsets.UTF_8)
                        val safe = title.replace(Regex("[^A-Za-z0-9._-]"), "_").take(48).ifBlank { "notes" }
                        val path = "$sId/${lId.ifBlank { "standalone" }}/${System.currentTimeMillis()}_$safe.md"
                        val up = SupabaseClient.upload("study-materials", path, bytes, "text/markdown", token)
                        if (!up.ok) throw IllegalStateException("Upload failed: ${up.body.take(140)}")
                        if (mId.isNotBlank()) {
                            val payload = JSONObject().apply {
                                put("title", title)
                                put("note_text", markdown)
                                put("storage_path", path)
                                put("file_size_bytes", bytes.size.toLong())
                                put("is_published", published)
                                put("converted_md_path", path)
                                put("conversion_status", aiConversionOut)
                                if (srcId.isNotBlank()) put("source_material_id", srcId)
                            }
                            SupabaseRepository.updateMaterial(mId, payload).getOrThrow()
                        } else {
                            val mat = StudyMaterial(
                                id = "", lessonId = lId.ifBlank { null }, subjectId = sId,
                                title = title, materialType = "markdown", storagePath = path,
                                noteText = markdown, isRequired = false, fileSizeBytes = bytes.size.toLong(),
                                isPublished = published, convertedMdPath = path,
                                conversionStatus = aiConversionOut,
                                sourceMaterialId = srcId.takeIf { it.isNotBlank() }
                            )
                            newMaterialId = SupabaseRepository.createMaterialReturningId(mat).getOrThrow()
                        }
                    }
                    if (wantLesson) {
                        val existing = currentLesson ?: run {
                            val fromRemote = if (sId.isNotBlank()) SupabaseRepository.fetchLessonsForSubjectAll(sId).getOrNull()?.firstOrNull { it.id == lId } else null
                            fromRemote ?: OfflineStore.subjects(this).firstOrNull { it.id == sId }?.let { subj ->
                                OfflineStore.lessons(this, subj).firstOrNull { it.id == lId }
                            }
                        }
                        val lesson = if (existing != null) existing.copy(
                            chapterTitle = title,
                            contentMarkdown = markdown,
                            isPublished = published
                        ) else Lesson(
                            id = lId, subjectId = sId, chapterTitle = title,
                            contentMarkdown = markdown, isPublished = published
                        )
                        SupabaseRepository.upsertLesson(lesson).getOrThrow()
                        updateLessonCache(lesson)
                    }
                    if (srcId.isNotBlank()) {
                        val srcPayload = JSONObject().apply {
                            put("conversion_status", if (approveAi) "approved" else "needs_review")
                            if (approveAi) put("conversion_error", "")
                        }
                        SupabaseRepository.updateMaterial(srcId, srcPayload)
                    }
                } else {
                    // Offline/local save: keep working against local cache so the app stays usable.
                    if (wantLesson && lId.isNotBlank() && sId.isNotBlank()) {
                        val existing = currentLesson ?: OfflineStore.subjects(this).firstOrNull { it.id == sId }?.let { subj ->
                            OfflineStore.lessons(this, subj).firstOrNull { it.id == lId }
                        }
                        val lesson = (existing ?: Lesson(id = lId, subjectId = sId, chapterTitle = title)).copy(
                            chapterTitle = title, contentMarkdown = markdown, isPublished = published
                        )
                        updateLessonCache(lesson)
                    }
                    if (wantMaterial && lId.isNotBlank()) {
                        updateMaterialCache(
                            materialId = mId.ifBlank { "local-md-${System.currentTimeMillis()}" },
                            lessonId = lId, subjectId = sId, title = title, markdown = markdown,
                            isPublished = published, conversionStatus = aiConversionOut,
                            sourceMaterialId = srcId.takeIf { it.isNotBlank() }
                        )
                    }
                    LocalCache.write(this, "md_draft_${mId.ifBlank { lId.ifBlank { "notes" } }}", markdown)
                }
            } catch (e: Exception) {
                errorMsg = e.message ?: "Save failed"
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                btnDraft.isEnabled = true; btnPublish.isEnabled = true
                if (errorMsg != null) {
                    LumoraApp.showToast(this, errorMsg!!)
                } else {
                    val msg = when {
                        !remote -> "Saved locally (offline). Connect to publish."
                        approveAi -> "Approved and published"
                        published -> "Published"
                        else -> "Draft saved"
                    }
                    LumoraApp.showToast(this, msg)
                    val result = Intent().apply {
                        putExtra("saved", true)
                        putExtra("published", published)
                        putExtra("material_id", newMaterialId)
                        putExtra("title", title)
                        putExtra("markdown", markdown)
                        putExtra("approved", approveAi)
                    }
                    setResult(RESULT_OK, result)
                    finish()
                }
            }
        })
    }

    private fun updateLessonCache(lesson: Lesson) {
        try {
            val existing = LocalCache.getLessons(this, lesson.subjectId)
            val arr = JSONArray()
            var replaced = false
            if (existing != null) {
                for (i in 0 until existing.length()) {
                    val o = existing.optJSONObject(i) ?: continue
                    if (o.optString("id") == lesson.id) {
                        arr.put(OfflineStore.lessonToJson(lesson)); replaced = true
                    } else arr.put(o)
                }
            }
            if (!replaced) arr.put(OfflineStore.lessonToJson(lesson))
            LocalCache.cacheLessons(this, lesson.subjectId, arr.toString())
        } catch (_: Exception) {}
    }

    private fun updateMaterialCache(
        materialId: String, lessonId: String, subjectId: String, title: String,
        markdown: String, isPublished: Boolean, conversionStatus: String, sourceMaterialId: String?
    ) {
        try {
            val existing = LocalCache.getMaterials(this, lessonId)
            val arr = JSONArray()
            var replaced = false
            val mat = StudyMaterial(
                id = materialId, lessonId = lessonId, subjectId = subjectId, title = title,
                materialType = "markdown", noteText = markdown, isPublished = isPublished,
                fileSizeBytes = markdown.toByteArray().size.toLong(), conversionStatus = conversionStatus,
                sourceMaterialId = sourceMaterialId
            )
            if (existing != null) {
                for (i in 0 until existing.length()) {
                    val o = existing.optJSONObject(i) ?: continue
                    if (o.optString("id") == materialId) {
                        arr.put(OfflineStore.materialToJson(mat)); replaced = true
                    } else arr.put(o)
                }
            }
            if (!replaced) arr.put(OfflineStore.materialToJson(mat))
            LocalCache.cacheMaterials(this, lessonId, arr.toString())
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }

    companion object {
        private const val REQ_IMPORT_MD = 4202
    }
}
