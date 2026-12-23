package com.lumora.learning.teacher

import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.*
import org.json.JSONObject

/**
 * Teacher — Lessons & Materials:
 * Markdown Studio entry points, AI PDF->Markdown draft conversion with status chips,
 * lesson CRUD, material uploads, and quick-create actions.
 */
class TeacherMaterialsActivity : TeacherBaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private var selectedSubject: Subject? = null
    private var lessons: List<Lesson> = emptyList()
    private var selectedLesson: Lesson? = null
    private var materials: List<StudyMaterial> = emptyList()

    private var pendingUri: Uri? = null
    private var pendingFileName: String = ""
    private var pendingMime: String = ""
    private var pendingDialogFileNameView: TextView? = null
    private var quickCreateExpanded = false
    private val convertingIds = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Lessons & Materials", "Craft lessons, Markdown notes & study resources")
        addQuickCreate()
        loadSubjects()
    }

    override fun onResume() {
        super.onResume()
        if (selectedSubject != null) reloadLessons()
    }

    private fun loadSubjects() {
        runAsync({
            val list = TeacherData.assignedSubjects(this)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                subjects = list
                if (list.isEmpty()) {
                    val c = contentContainer()
                    c.removeAllViews()
                    c.addView(UiKit.emptyState(this, R.drawable.ic_subjects, "No subjects assigned yet", "Ask your supervisor to assign subjects to your account, then pull to refresh."))
                    return@runOnUiThread
                }
                if (selectedSubject == null || subjects.none { it.id == selectedSubject?.id }) selectedSubject = list.first()
                reloadLessons()
            }
        })
    }

    /** Expandable quick-create card: New Lesson, New Markdown, Upload Material, Add Question. */
    private fun addQuickCreate() {
        val c = contentContainer()
        c.removeAllViews()
        val toggle = UiKit.card(this)
        val head = UiKit.row(this)
        val icon = UiKit.icon(this, R.drawable.ic_plus, 22, UiKit.primary(this))
        head.addView(icon)
        val title = UiKit.text(this, "Quick create", 16f, true, UiKit.ink(this))
        title.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@TeacherMaterialsActivity, 10) }
        head.addView(title)
        val chevron = UiKit.icon(this, R.drawable.ic_chevron_down, 22, UiKit.inkSecondary(this))
        head.addView(chevron)
        toggle.addView(head)
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = UiKit.dp(this@TeacherMaterialsActivity, 12)
            }
            visibility = if (quickCreateExpanded) View.VISIBLE else View.GONE
        }
        fun quickBtn(label: String, iconRes: Int, primary: Boolean, onClick: () -> Unit): LinearLayout {
            val btn = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(UiKit.dp(this@TeacherMaterialsActivity, 6), UiKit.dp(this@TeacherMaterialsActivity, 10), UiKit.dp(this@TeacherMaterialsActivity, 6), UiKit.dp(this@TeacherMaterialsActivity, 10))
                setBackgroundResource(if (primary) R.drawable.bg_card_tonal else R.drawable.bg_card_outlined)
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = UiKit.dp(this@TeacherMaterialsActivity, 6) }
                contentDescription = label
            }
            btn.addView(UiKit.icon(this, iconRes, 24, UiKit.primary(this)))
            val tv = UiKit.text(this, label, 11.5f, true, UiKit.ink(this)).apply { gravity = Gravity.CENTER }
            btn.addView(tv)
            btn.setOnClickListener { LumoraMotion.bindPressScale(btn); onClick() }
            return btn
        }
        actions.addView(quickBtn("+ Lesson", R.drawable.ic_lesson, true) {
            if (selectedSubject == null) toast("No subject assigned yet") else showLessonDialog(null)
        })
        actions.addView(quickBtn("+ Markdown", R.drawable.ic_markdown, false) {
            val s = selectedSubject
            if (s == null) toast("No subject assigned yet") else openMarkdownStudio(s, selectedLesson, preferMaterial = true)
        })
        actions.addView(quickBtn("+ Material", R.drawable.ic_upload, false) {
            val s = selectedSubject
            if (s == null) toast("No subject assigned yet")
            else if (selectedLesson == null) toast("Select a lesson below first")
            else showMaterialDialog(s, selectedLesson!!)
        })
        actions.addView(quickBtn("+ Question", R.drawable.ic_quiz, false) {
            startActivity(Intent(this, TeacherQuestionsActivity::class.java))
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).marginEnd = 0
        })
        toggle.addView(actions)
        toggle.setOnClickListener {
            quickCreateExpanded = !quickCreateExpanded
            actions.visibility = if (quickCreateExpanded) View.VISIBLE else View.GONE
            chevron.setImageResource(if (quickCreateExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down)
            if (quickCreateExpanded) LumoraMotion.entranceView(actions)
        }
        LumoraMotion.bindPressScale(toggle, 0.99f)
        c.addView(toggle)
    }

    private fun buildSubjectSelector(c: LinearLayout) {
        val header = UiKit.row(this)
        header.addView(UiKit.minorLabel(this, "Assigned subject").apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val refresh = UiKit.chip(this, "↻ Refresh", UiKit.primaryContainer(this), UiKit.onPrimaryContainer(this))
        refresh.isClickable = true
        refresh.setOnClickListener { loadSubjects(); toast("Refreshing…") }
        header.addView(refresh)
        c.addView(header)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = UiKit.dp(this@TeacherMaterialsActivity, 8)
                bottomMargin = UiKit.dp(this@TeacherMaterialsActivity, 12)
            }
        }
        if (subjects.size <= 4) {
            subjects.forEach { s ->
                val pill = UiKit.pill(this, s.name, s.id == selectedSubject?.id)
                pill.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, UiKit.dp(this, 48)).apply {
                    marginEnd = UiKit.dp(this@TeacherMaterialsActivity, 8)
                }
                pill.setOnClickListener {
                    if (selectedSubject?.id != s.id) {
                        selectedSubject = s
                        selectedLesson = null
                        materials = emptyList()
                        reloadLessons()
                    }
                }
                row.addView(pill)
            }
        } else {
            val spinner = Spinner(this)
            spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, subjects.map { it.name })
            spinner.setSelection(subjects.indexOfFirst { it.id == selectedSubject?.id }.coerceAtLeast(0))
            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (selectedSubject?.id != subjects[position].id) {
                        selectedSubject = subjects[position]
                        selectedLesson = null
                        materials = emptyList()
                        reloadLessons()
                    }
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
            row.addView(spinner, LinearLayout.LayoutParams(0, UiKit.dp(this, 48), 1f))
        }
        c.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        })
    }

    private fun reloadLessons() {
        val subject = selectedSubject ?: return
        runAsync({
            val loaded: List<Lesson> = if (TeacherData.isRemoteReady(this) && !subject.id.startsWith("local-")) {
                SupabaseRepository.fetchLessonsForSubjectAll(subject.id).getOrNull()
                    ?: OfflineStore.lessons(this, subject)
            } else {
                OfflineStore.lessons(this, subject)
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                lessons = loaded
                if (selectedLesson != null) {
                    selectedLesson = lessons.firstOrNull { it.id == selectedLesson?.id }
                    if (selectedLesson != null) loadMaterialsFor(selectedLesson!!)
                }
                renderLessons()
            }
        })
    }

    private fun loadMaterialsFor(lesson: Lesson) {
        val subject = selectedSubject ?: return
        runAsync({
            val list = if (TeacherData.isRemoteReady(this) && !lesson.id.startsWith("local-")) {
                SupabaseRepository.fetchMaterialsForLesson(lesson.id).getOrNull()
                    ?: OfflineStore.materials(this, subject, lesson.id)
            } else {
                OfflineStore.materials(this, subject, lesson.id)
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (selectedLesson?.id == lesson.id) {
                    materials = list
                    renderLessons()
                }
            }
        })
    }

    private fun renderLessons() {
        val c = contentContainer()
        c.removeAllViews()
        addQuickCreate()
        val holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        buildSubjectSelector(holder)
        c.addView(holder)

        val lessonsHeader = UiKit.row(this)
        lessonsHeader.addView(UiKit.text(this, "Lessons", 19f, true, UiKit.ink(this)).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val newBtn = UiKit.smallButton(this, "+ New Lesson", true)
        newBtn.setOnClickListener { showLessonDialog(null) }
        lessonsHeader.addView(newBtn)
        c.addView(lessonsHeader)
        c.addView(UiKit.space(this, 8))

        if (lessons.isEmpty()) {
            c.addView(UiKit.emptyState(this, R.drawable.ic_lesson, "No lessons yet", "Create the first chapter for ${selectedSubject?.name ?: "this subject"} to start publishing notes and materials."))
            return
        }

        lessons.forEachIndexed { index, lesson ->
            val card = UiKit.card(this)
            val top = UiKit.row(this)
            val title = UiKit.text(this, lesson.chapterTitle, 17f, true, UiKit.ink(this))
            title.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            top.addView(title)
            val pubChip = UiKit.chip(
                this,
                if (lesson.isPublished) "Published" else "Draft",
                if (lesson.isPublished) successContainer() else UiKit.tonal(this),
                if (lesson.isPublished) UiKit.success(this) else UiKit.inkSecondary(this)
            )
            top.addView(pubChip)
            card.addView(top)

            if (lesson.summary.isNotBlank()) {
                card.addView(UiKit.text(this, lesson.summary, 13f, false, UiKit.inkSecondary(this)).apply {
                    setPadding(0, UiKit.dp(this@TeacherMaterialsActivity, 4), 0, 0)
                })
            }
            val meta = "Order ${lesson.orderIndex} · ${lesson.difficulty} · ${lesson.estimatedMinutes} min · ${lesson.keyConcepts.size} concepts"
            card.addView(UiKit.text(this, meta, 12f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@TeacherMaterialsActivity, 4), 0, UiKit.dp(this@TeacherMaterialsActivity, 10))
            })

            val row1 = UiKit.row(this)
            val studio = UiKit.smallButton(this, "Markdown Studio", true)
            studio.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = UiKit.dp(this@TeacherMaterialsActivity, 6) }
            studio.setOnClickListener { selectedSubject?.let { openMarkdownStudio(it, lesson, preferMaterial = false) } }
            row1.addView(studio)
            val matsBtn = UiKit.smallButton(this, if (selectedLesson?.id == lesson.id) "Materials ✓" else "Materials", false)
            matsBtn.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            matsBtn.setOnClickListener { selectLesson(lesson) }
            row1.addView(matsBtn)
            card.addView(row1)

            val row2 = UiKit.row(this).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = UiKit.dp(this@TeacherMaterialsActivity, 6)
                }
            }
            val edit = UiKit.smallButton(this, "Edit", false)
            edit.setOnClickListener { showLessonDialog(lesson) }
            row2.addView(edit)
            val pub = UiKit.smallButton(this, if (lesson.isPublished) "Unpublish" else "Publish", false)
            pub.setOnClickListener { togglePublish(lesson) }
            row2.addView(pub)
            val del = UiKit.smallButton(this, "Delete", false)
            del.setOnClickListener { confirmDeleteLesson(lesson) }
            row2.addView(del)
            card.addView(row2)

            c.addView(card)
            LumoraMotion.entranceView(card, index)
        }

        val sel = selectedLesson
        if (sel != null) {
            c.addView(UiKit.space(this, 12))
            val matHeader = UiKit.row(this)
            matHeader.addView(UiKit.text(this, "Study Materials", 19f, true, UiKit.ink(this)).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            val refresh = UiKit.chip(this, "↻ Status", UiKit.tonal(this), UiKit.inkSecondary(this))
            refresh.isClickable = true
            refresh.setOnClickListener { loadMaterialsFor(sel) }
            matHeader.addView(refresh)
            c.addView(matHeader)
            c.addView(UiKit.text(this, sel.chapterTitle, 13f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@TeacherMaterialsActivity, 2), 0, UiKit.dp(this@TeacherMaterialsActivity, 10))
            })

            val actions = UiKit.row(this)
            val addMat = UiKit.smallButton(this, "+ Upload Material", true)
            addMat.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = UiKit.dp(this@TeacherMaterialsActivity, 6) }
            addMat.setOnClickListener { selectedSubject?.let { showMaterialDialog(it, sel) } }
            actions.addView(addMat)
            val newMd = UiKit.smallButton(this, "+ Markdown", false)
            newMd.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            newMd.setOnClickListener { selectedSubject?.let { openMarkdownStudio(it, sel, preferMaterial = true) } }
            actions.addView(newMd)
            c.addView(actions)
            c.addView(UiKit.space(this, 12))

            if (materials.isEmpty()) {
                c.addView(UiKit.emptyState(this, R.drawable.ic_folder, "No materials yet", "Attach PDFs, images, links or Markdown notes to this lesson."))
            } else {
                materials.forEach { m -> c.addView(buildMaterialCard(m)) }
            }
        }
    }

    private fun buildMaterialCard(m: StudyMaterial): View {
        val mc = UiKit.card(this)
        val top = UiKit.row(this)
        val title = UiKit.text(this, "${if (m.isRequired) "★ " else ""}${m.title}", 15f, true, UiKit.ink(this))
        title.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        top.addView(title)
        val typeChip = UiKit.chip(this, m.materialType.uppercase(), UiKit.subjectTint(this, selectedSubject?.name ?: ""), UiKit.subjectColor(this, selectedSubject?.name ?: ""))
        top.addView(typeChip)
        mc.addView(top)

        val info = buildString {
            append(if (m.isRequired) "Required" else "Optional")
            if (m.fileSizeBytes > 0) append(" · ${formatSize(m.fileSizeBytes)}")
            if (!m.isPublished) append(" · Not published")
            if (m.storagePath.isNotBlank()) append(" · uploaded file")
            if (m.externalUrl.isNotBlank()) append(" · link")
        }
        mc.addView(UiKit.text(this, info, 12f, false, UiKit.inkSecondary(this)).apply {
            setPadding(0, UiKit.dp(this@TeacherMaterialsActivity, 4), 0, 0)
        })

        // AI conversion status chip
        if (m.materialType == "pdf" || m.materialType == "document") {
            val status = when (m.conversionStatus) {
                "queued" -> "Queued"
                "processing" -> "Processing…"
                "needs_review" -> "Needs Review"
                "approved" -> "Approved"
                "failed" -> "Failed"
                else -> "Not Converted"
            }
            val statusColor = when (m.conversionStatus) {
                "approved" -> Triple(UiKit.success(this), successContainer(), "✓ $status")
                "needs_review" -> Triple(UiKit.warning(this), warningContainer(), "● $status")
                "failed" -> Triple(UiKit.danger(this), dangerContainer(), "! $status")
                "queued", "processing" -> Triple(UiKit.primary(this), UiKit.primaryContainer(this), "◔ $status")
                else -> Triple(UiKit.inkSecondary(this), UiKit.tonal(this), "○ $status")
            }
            val chipRow = UiKit.row(this).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = UiKit.dp(this@TeacherMaterialsActivity, 8)
                }
            }
            chipRow.addView(UiKit.chip(this, statusColor.third, statusColor.second, statusColor.first))
            if (m.conversionStatus == "failed" && m.conversionError.isNotBlank()) {
                val err = UiKit.text(this, m.conversionError, 11f, false, UiKit.danger(this)).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@TeacherMaterialsActivity, 8) }
                    maxLines = 2
                }
                chipRow.addView(err)
            }
            mc.addView(chipRow)
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = UiKit.dp(this@TeacherMaterialsActivity, 10)
            }
        }
        val subject = selectedSubject
        val lesson = selectedLesson
        if (subject != null && lesson != null) {
            val isMarkdown = m.materialType == "markdown"
            val isAiDraft = m.sourceMaterialId != null && m.conversionStatus == "needs_review"
            if (isMarkdown) {
                val studioBtn = UiKit.smallButton(this, if (isAiDraft) "Review Draft in Studio" else "Edit in Studio", true)
                studioBtn.setOnClickListener { openMarkdownStudioForMaterial(subject, lesson, m) }
                btnRow.addView(studioBtn)
                if (isAiDraft) {
                    val pubChip = UiKit.chip(this, "Needs Approval", warningContainer(), UiKit.warning(this))
                    btnRow.addView(pubChip)
                }
            }
            if (m.materialType == "pdf" || m.materialType == "document") {
                val busy = convertingIds.contains(m.id) || m.conversionStatus == "queued" || m.conversionStatus == "processing"
                val canConvert = !busy && m.storagePath.isNotBlank() && m.conversionStatus != "approved"
                if (canConvert) {
                    val convert = UiKit.smallButton(
                        this,
                        if (m.conversionStatus == "failed") "Retry AI Conversion" else if (m.conversionStatus == "needs_review") "Re-run AI Draft" else "Convert to Markdown (AI Draft)",
                        false
                    )
                    convert.setOnClickListener { startAiConversion(m) }
                    btnRow.addView(convert)
                }
                if (m.conversionStatus == "needs_review" || m.conversionStatus == "approved") {
                    val openDraft = UiKit.smallButton(this, if (m.conversionStatus == "needs_review") "Open AI Draft" else "View Markdown", false)
                    openDraft.setOnClickListener { openDraftForSource(m) }
                    btnRow.addView(openDraft)
                }
            }
        }
        val delBtn = UiKit.smallButton(this, "Delete", false)
        delBtn.setOnClickListener { deleteMaterial(m) }
        btnRow.addView(delBtn)
        mc.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(btnRow)
        })
        return mc
    }

    // ---------------- Markdown Studio navigation ----------------
    private fun openMarkdownStudio(subject: Subject, lesson: Lesson?, preferMaterial: Boolean) {
        val i = Intent(this, MarkdownEditorActivity::class.java).apply {
            putExtra("subject_id", subject.id)
            putExtra("subject_name", subject.name)
            putExtra("lesson_id", lesson?.id ?: "")
            putExtra("lesson_title", lesson?.chapterTitle ?: "")
            putExtra("prefer_material", preferMaterial)
            if (lesson == null) putExtra("material_title", "New Markdown Notes")
        }
        startActivity(i)
    }

    private fun openMarkdownStudioForMaterial(subject: Subject, lesson: Lesson?, m: StudyMaterial) {
        val i = Intent(this, MarkdownEditorActivity::class.java).apply {
            putExtra("subject_id", subject.id)
            putExtra("subject_name", subject.name)
            putExtra("lesson_id", m.lessonId ?: lesson?.id ?: "")
            putExtra("lesson_title", lesson?.chapterTitle ?: "")
            putExtra("material_id", m.id)
            putExtra("material_title", m.title)
            putExtra("initial_markdown", m.noteText)
            putExtra("storage_path", m.convertedMdPath.ifBlank { m.storagePath })
            putExtra("conversion_status", m.conversionStatus)
            putExtra("source_material_id", m.sourceMaterialId ?: "")
            putExtra("is_published", m.isPublished)
            putExtra("prefer_material", true)
        }
        startActivity(i)
    }

    private fun openDraftForSource(source: StudyMaterial) {
        val subject = selectedSubject ?: return
        val lesson = selectedLesson
        val draft = materials.firstOrNull { it.sourceMaterialId == source.id }
            ?: materials.firstOrNull { it.materialType == "markdown" && source.convertedMdPath.isNotBlank() && (it.convertedMdPath == source.convertedMdPath || it.storagePath == source.convertedMdPath) }
        if (draft != null) {
            openMarkdownStudioForMaterial(subject, lesson, draft)
            return
        }
        // Fetch materials from remote then retry
        val lessonId = source.lessonId
        if (lessonId.isNullOrBlank()) {
            toast("Draft not found in this lesson")
            return
        }
        runAsync({
            val list = if (TeacherData.isRemoteReady(this)) {
                SupabaseRepository.fetchMaterialsForLesson(lessonId).getOrNull() ?: emptyList()
            } else emptyList()
            val found = list.firstOrNull { it.sourceMaterialId == source.id }
                ?: list.firstOrNull { it.materialType == "markdown" && it.convertedMdPath == source.convertedMdPath && source.convertedMdPath.isNotBlank() }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (found != null) {
                    materials = list
                    renderLessons()
                    openMarkdownStudioForMaterial(subject, lesson, found)
                } else {
                    toast("AI draft not found yet. Tap ↻ Status to refresh.")
                }
            }
        })
    }

    // ---------------- AI conversion ----------------
    private fun startAiConversion(m: StudyMaterial) {
        if (!TeacherData.isRemoteReady(this)) {
            toast("Connect to the internet to start AI conversion")
            return
        }
        convertingIds.add(m.id)
        renderLessons()
        val payload = JSONObject().put("material_id", m.id)
        val token = PreferencesManager.getAccessToken() ?: ""
        runAsync({
            val res = SupabaseClient.invokeFunction("convert-to-markdown", payload, token)
            val body = res.json()
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                convertingIds.remove(m.id)
                when {
                    res.ok && (body?.optBoolean("ok") == true) -> {
                        toast(body.optString("message", "AI draft created — ready for review"))
                        selectedLesson?.let { loadMaterialsFor(it) }
                    }
                    res.code == 501 -> {
                        val msg = body?.optString("message")?.takeIf { it.isNotBlank() }
                            ?: "AI conversion is not configured on the server yet."
                        showAiNotConfigured(msg)
                        selectedLesson?.let { loadMaterialsFor(it) }
                    }
                    else -> {
                        val msg = body?.optString("error")?.takeIf { it.isNotBlank() }
                            ?: body?.optString("message")?.takeIf { it.isNotBlank() }
                            ?: "Conversion failed (HTTP ${res.code})"
                        toast(msg)
                        selectedLesson?.let { loadMaterialsFor(it) }
                    }
                }
            }
        })
    }

    private fun showAiNotConfigured(message: String) {
        styledDialog()
            .setTitle("AI conversion not configured")
            .setMessage("$message\n\nNo API keys are stored in the app. A supervisor can configure the server-side provider using AI_CONVERSION_SETUP.md. The original PDF is unchanged.")
            .setPositiveButton("Got it", null)
            .show()
    }

    // ---------------- lesson / material CRUD ----------------
    private fun selectLesson(lesson: Lesson) {
        selectedLesson = lesson
        runAsync({
            val list = if (TeacherData.isRemoteReady(this) && !lesson.id.startsWith("local-")) {
                SupabaseRepository.fetchMaterialsForLesson(lesson.id).getOrNull()
                    ?: OfflineStore.materials(this, selectedSubject!!, lesson.id)
            } else {
                OfflineStore.materials(this, selectedSubject!!, lesson.id)
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                materials = list
                renderLessons()
            }
        })
    }

    private fun showLessonDialog(existing: Lesson?) {
        val subject = selectedSubject ?: return
        if (!TeacherData.isRemoteReady(this)) {
            toast("Connect to Supabase to create or edit lessons")
            return
        }
        val dialogView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@TeacherMaterialsActivity, 20), UiKit.dp(this@TeacherMaterialsActivity, 8), UiKit.dp(this@TeacherMaterialsActivity, 20), 0)
        }
        fun edit(hint: String, initial: String = "", multiline: Boolean = false) = EditText(this).apply {
            this.hint = hint
            setText(initial)
            if (multiline) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minHeight = UiKit.dp(this@TeacherMaterialsActivity, 48)
        }
        val etTitle = edit("Chapter title", existing?.chapterTitle ?: "")
        val etSummary = edit("Short description / summary", existing?.summary ?: "")
        val etContent = edit("Lesson content (Markdown)", existing?.contentMarkdown ?: "", true)
        val etMinutes = edit("Estimated minutes", (existing?.estimatedMinutes ?: 20).toString())
        val etOrder = edit("Order index", (existing?.orderIndex ?: lessons.size).toString())
        val spDifficulty = Spinner(this).apply {
            adapter = ArrayAdapter(this@TeacherMaterialsActivity, android.R.layout.simple_spinner_dropdown_item, listOf("beginner", "intermediate", "advanced"))
            setSelection(listOf("beginner", "intermediate", "advanced").indexOf(existing?.difficulty ?: "beginner").coerceAtLeast(0))
        }
        val cbPublished = CheckBox(this).apply { text = "Published (visible to students)"; isChecked = existing?.isPublished ?: true }
        listOf(etTitle, etSummary, etContent, etMinutes, etOrder, spDifficulty, cbPublished).forEach { dialogView.addView(it) }

        styledDialog()
            .setTitle(if (existing == null) "New Lesson" else "Edit Lesson")
            .setView(ScrollView(this).apply { addView(dialogView) })
            .setPositiveButton("Save") { _, _ ->
                val title = etTitle.text.toString().trim()
                if (title.isBlank()) { toast("Chapter title is required"); return@setPositiveButton }
                val content = etContent.text.toString().trim()
                val l = Lesson(
                    id = existing?.id ?: "",
                    subjectId = subject.id,
                    chapterTitle = title,
                    summary = etSummary.text.toString().trim(),
                    contentMarkdown = content,
                    keyConcepts = existing?.keyConcepts ?: content.lines().filter { it.contains("•") || it.contains("-") }.map { it.trim().removePrefix("•").removePrefix("-").trim() }.filter { it.isNotBlank() }.take(8),
                    examples = existing?.examples ?: emptyList(),
                    orderIndex = etOrder.text.toString().toIntOrNull() ?: lessons.size,
                    isPublished = cbPublished.isChecked,
                    estimatedMinutes = etMinutes.text.toString().toIntOrNull() ?: 20,
                    difficulty = spDifficulty.selectedItem.toString()
                )
                runAsync({
                    val res = SupabaseRepository.upsertLesson(l)
                    runOnUiThread {
                        toast(if (res.isSuccess) "Lesson saved" else "Save failed: ${res.exceptionOrNull()?.message ?: "unknown error"}")
                        reloadLessons()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun togglePublish(lesson: Lesson) {
        if (!TeacherData.isRemoteReady(this)) { toast("Connect to Supabase to publish lessons"); return }
        val updated = lesson.copy(isPublished = !lesson.isPublished)
        runAsync({
            val res = SupabaseRepository.upsertLesson(updated)
            runOnUiThread {
                toast(if (res.isSuccess) if (updated.isPublished) "Lesson published" else "Lesson unpublished" else "Update failed: ${res.exceptionOrNull()?.message}")
                reloadLessons()
            }
        })
    }

    private fun confirmDeleteLesson(lesson: Lesson) {
        if (!TeacherData.isRemoteReady(this)) { toast("Connect to Supabase to delete lessons"); return }
        styledDialog()
            .setTitle("Delete lesson?")
            .setMessage("Delete \"${lesson.chapterTitle}\" and its materials? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                runAsync({
                    val r = SupabaseClient.deleteWhere("lessons", "id=eq.${lesson.id}", PreferencesManager.getAccessToken() ?: "")
                    runOnUiThread {
                        toast(if (r.ok) "Lesson deleted" else "Delete failed")
                        if (selectedLesson?.id == lesson.id) { selectedLesson = null; materials = emptyList() }
                        reloadLessons()
                    }
                })
            }
            .setNegativeButton("Cancel", null).show()
    }

    private fun showMaterialDialog(subject: Subject, lesson: Lesson) {
        if (!TeacherData.isRemoteReady(this)) { toast("Connect to Supabase to add materials"); return }
        pendingUri = null; pendingFileName = ""; pendingMime = ""
        val dialogView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@TeacherMaterialsActivity, 20), UiKit.dp(this@TeacherMaterialsActivity, 8), UiKit.dp(this@TeacherMaterialsActivity, 20), 0)
        }
        fun edit(hint: String, multiline: Boolean = false) = EditText(this).apply {
            this.hint = hint
            if (multiline) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minHeight = UiKit.dp(this@TeacherMaterialsActivity, 48)
        }
        val etTitle = edit("Material title")
        val types = listOf("pdf", "image", "document", "link", "note", "markdown")
        val spType = Spinner(this).apply {
            adapter = ArrayAdapter(this@TeacherMaterialsActivity, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val etUrl = edit("External URL (for link or fallback)")
        val etNote = edit("Note / Markdown text", true)
        val tvFile = TextView(this).apply {
            text = "No file chosen"
            setTextColor(UiKit.inkSecondary(this@TeacherMaterialsActivity))
            minHeight = UiKit.dp(this@TeacherMaterialsActivity, 48)
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        pendingDialogFileNameView = tvFile
        val btnChoose = UiKit.outlineButton(this, "Choose file (PDF / image / doc)")
        btnChoose.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            startActivityForResult(intent, REQ_PICK_FILE)
        }
        val cbRequired = CheckBox(this).apply { text = "Required before unlocking Knowledge Check" }
        listOf(etTitle, spType, etUrl, etNote, tvFile, btnChoose, cbRequired).forEach { dialogView.addView(it) }

        styledDialog()
            .setTitle("Add Study Material")
            .setView(ScrollView(this).apply { addView(dialogView) })
            .setPositiveButton("Save") { _, _ ->
                val title = etTitle.text.toString().trim()
                if (title.isBlank()) { toast("Title is required"); return@setPositiveButton }
                val type = spType.selectedItem.toString()
                val url = etUrl.text.toString().trim()
                val note = etNote.text.toString().trim()
                val required = cbRequired.isChecked
                val uri = pendingUri
                val fileName = pendingFileName.ifBlank { "file_${System.currentTimeMillis()}" }
                val mime = pendingMime.ifBlank { "application/octet-stream" }

                runAsync({
                    var storagePath = ""
                    var size = 0L
                    if (uri != null && type != "link" && type != "note") {
                        try {
                            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            if (bytes == null || bytes.isEmpty()) {
                                runOnUiThread { toast("Could not read chosen file") }
                                return@runAsync
                            }
                            size = bytes.size.toLong()
                            val safe = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                            val path = "${subject.id}/${lesson.id}/${System.currentTimeMillis()}_$safe"
                            val up = SupabaseClient.upload("study-materials", path, bytes, mime, PreferencesManager.getAccessToken() ?: "")
                            if (!up.ok) {
                                runOnUiThread { toast("Upload failed: ${up.body.take(160)}") }
                                return@runAsync
                            }
                            storagePath = path
                        } catch (e: Exception) {
                            runOnUiThread { toast("Upload error: ${e.message}") }
                            return@runAsync
                        }
                    } else if (type == "note" || type == "markdown") {
                        size = note.toByteArray().size.toLong()
                    }
                    val res = SupabaseRepository.createMaterial(StudyMaterial(
                        id = "", lessonId = lesson.id, subjectId = subject.id,
                        title = title, materialType = type, storagePath = storagePath,
                        externalUrl = url, noteText = note, isRequired = required, fileSizeBytes = size,
                        conversionStatus = if (type == "markdown") "none" else "none"
                    ))
                    runOnUiThread {
                        toast(if (res.isSuccess) "Material added" else "Failed: ${res.exceptionOrNull()?.message ?: "unknown error"}")
                        if (res.isSuccess) selectLesson(lesson)
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .setOnDismissListener { pendingDialogFileNameView = null; pendingUri = null }
            .show()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK_FILE && resultCode == RESULT_OK && data?.data != null) {
            val uri = data.data!!
            pendingUri = uri
            pendingMime = contentResolver.getType(uri) ?: "application/octet-stream"
            pendingFileName = queryDisplayName(uri) ?: uri.lastPathSegment ?: "upload_file"
            pendingDialogFileNameView?.text = "Selected: $pendingFileName"
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        var name: String? = null
        try {
            val cursor: Cursor? = contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val idx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = it.getString(idx)
                }
            }
        } catch (_: Exception) {}
        return name
    }

    private fun deleteMaterial(m: StudyMaterial) {
        if (!TeacherData.isRemoteReady(this)) { toast("Connect to Supabase to delete materials"); return }
        runAsync({
            val token = PreferencesManager.getAccessToken() ?: ""
            SupabaseClient.deleteWhere("study_materials", "id=eq.${m.id}", token)
            if (m.storagePath.isNotBlank()) {
                try { SupabaseClient.deleteStorageObject("study-materials", m.storagePath, token) } catch (_: Exception) {}
            }
            runOnUiThread {
                toast("Material deleted")
                selectedLesson?.let { selectLesson(it) }
            }
        })
    }

    private fun formatSize(bytes: Long): String = when {
        bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> String.format("%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }

    private fun successContainer(): Int = try { androidx.core.content.ContextCompat.getColor(this, R.color.success_container) } catch (_: Exception) { UiKit.tonal(this) }
    private fun warningContainer(): Int = try { androidx.core.content.ContextCompat.getColor(this, R.color.warning_container) } catch (_: Exception) { UiKit.tonal(this) }
    private fun dangerContainer(): Int = try { androidx.core.content.ContextCompat.getColor(this, R.color.danger_container) } catch (_: Exception) { UiKit.tonal(this) }

    companion object { private const val REQ_PICK_FILE = 4101 }
}
