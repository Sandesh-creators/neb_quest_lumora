package com.lumora.learning.teacher

import android.content.Intent
import android.database.Cursor
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.supabase.*
import org.json.JSONObject

class TeacherMaterialsActivity : TeacherBaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private var selectedSubject: Subject? = null
    private var lessons: List<Lesson> = emptyList()
    private var selectedLesson: Lesson? = null
    private var materials: List<StudyMaterial> = emptyList()

    // pending upload state
    private var pendingUri: Uri? = null
    private var pendingFileName: String = ""
    private var pendingMime: String = ""
    private var pendingDialogFileNameView: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Lessons & Materials", "Create lessons, upload PDFs & study materials")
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
                    contentContainer().removeAllViews()
                    contentContainer().addView(UiKit.emptyText(this, "No subjects assigned by a supervisor yet. Ask your supervisor to assign subjects to your account."))
                    return@runOnUiThread
                }
                if (selectedSubject == null) selectedSubject = list.first()
                buildSubjectSelector()
                reloadLessons()
            }
        })
    }

    private val contentView: LinearLayout get() = contentContainer()

    private fun buildSubjectSelector() {
        val c = contentContainer()
        c.removeAllViews()
        val label = UiKit.text(this, "Assigned subject", 13f, true, resources.getColor(R.color.text_primary_light, theme))
        c.addView(label)
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, subjects.map { it.name })
        spinner.setSelection(subjects.indexOfFirst { it.id == selectedSubject?.id }.coerceAtLeast(0))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (selectedSubject?.id != subjects[position].id) {
                    selectedSubject = subjects[position]
                    selectedLesson = null
                    reloadLessons()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        c.addView(spinner)
        val addBtn = UiKit.primaryButton(this, "+ New Lesson")
        addBtn.setOnClickListener { showLessonDialog(null) }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.topMargin = UiKit.dp(this, 8)
        addBtn.layoutParams = lp
        c.addView(addBtn)
        c.addView(UiKit.space(this, 8))
        val lessonsHeader = UiKit.text(this, "Lessons", 17f, true, resources.getColor(R.color.text_primary_light, theme))
        c.addView(lessonsHeader)
    }

    private fun reloadLessons() {
        val subject = selectedSubject ?: return
        if (!TeacherData.isRemoteReady(this)) {
            // still allow viewing cached/fallback lessons
        }
        runAsync({
            val loaded: List<Lesson> = if (TeacherData.isRemoteReady(this) && !subject.id.startsWith("local-")) {
                SupabaseRepository.fetchLessonsForSubjectAll(subject.id).getOrNull()
                    ?: com.lumora.learning.data.cache.OfflineStore.lessons(this, subject)
            } else {
                com.lumora.learning.data.cache.OfflineStore.lessons(this, subject)
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                lessons = loaded
                if (selectedLesson != null) selectedLesson = lessons.firstOrNull { it.id == selectedLesson?.id }
                renderLessons()
            }
        })
    }

    private fun renderLessons() {
        val c = contentContainer()
        // remove everything after header marker (lessons list container) - rebuild whole view
        c.removeAllViews()
        buildSubjectSelector()
        c.addView(UiKit.space(this, 4))
        if (lessons.isEmpty()) {
            c.addView(UiKit.emptyText(this, "No lessons for ${selectedSubject?.name} yet. Tap \"+ New Lesson\" to create the first chapter."))
        } else {
            lessons.forEach { lesson ->
                val card = UiKit.card(this)
                card.addView(UiKit.text(this, lesson.chapterTitle, 16f, true, resources.getColor(R.color.text_primary_light, theme)))
                card.addView(UiKit.text(this,
                    "Order ${lesson.orderIndex} · ${lesson.difficulty} · ${lesson.estimatedMinutes} min · ${if (lesson.isPublished) "Published ✅" else "Draft"}",
                    11f, false, resources.getColor(if (lesson.isPublished) R.color.accent_success else R.color.accent_warning, theme)))
                if (lesson.summary.isNotBlank()) card.addView(UiKit.text(this, lesson.summary, 12f, false, resources.getColor(R.color.text_secondary_light, theme)))
                card.addView(UiKit.space(this, 8))

                val row = UiKit.row(this)
                val edit = UiKit.smallButton(this, "Edit", false)
                edit.setOnClickListener { showLessonDialog(lesson) }
                row.addView(edit)
                val pub = UiKit.smallButton(this, if (lesson.isPublished) "Unpublish" else "Publish", true)
                pub.setOnClickListener { togglePublish(lesson) }
                row.addView(pub)
                val mats = UiKit.smallButton(this, "Materials (${if (selectedLesson?.id == lesson.id) materials.size else "…"})", false)
                mats.setOnClickListener { selectLesson(lesson) }
                row.addView(mats)
                val del = UiKit.smallButton(this, "Delete", false)
                del.setOnClickListener { confirmDeleteLesson(lesson) }
                row.addView(del)
                card.addView(row)
                c.addView(card)
            }
        }

        // Selected lesson materials section
        val sel = selectedLesson
        if (sel != null) {
            c.addView(UiKit.space(this, 8))
            c.addView(UiKit.text(this, "Study Materials — ${sel.chapterTitle}", 16f, true, resources.getColor(R.color.text_primary_light, theme)))
            c.addView(UiKit.space(this, 4))
            val addMat = UiKit.primaryButton(this, "+ Add Material (PDF, link, note…)")
            addMat.setOnClickListener { showMaterialDialog(sel) }
            c.addView(addMat)
            c.addView(UiKit.space(this, 8))
            if (materials.isEmpty()) {
                c.addView(UiKit.emptyText(this, "No materials attached to this lesson yet."))
            } else {
                materials.forEach { m ->
                    val mc = UiKit.card(this)
                    mc.addView(UiKit.text(this, "${if (m.isRequired) "★ " else ""}${m.title}", 15f, true, resources.getColor(R.color.text_primary_light, theme)))
                    val info = "${m.materialType.uppercase()} · ${if (m.isRequired) "Required" else "Optional"}${if (m.storagePath.isNotBlank()) " · uploaded file" else ""}${if (m.externalUrl.isNotBlank()) " · link" else ""}"
                    mc.addView(UiKit.text(this, info, 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
                    val delBtn = UiKit.smallButton(this, "Delete Material", false)
                    delBtn.setOnClickListener { deleteMaterial(m) }
                    mc.addView(UiKit.space(this, 4))
                    mc.addView(delBtn)
                    c.addView(mc)
                }
            }
        }
    }

    private fun selectLesson(lesson: Lesson) {
        selectedLesson = lesson
        runAsync({
            val list = if (TeacherData.isRemoteReady(this) && !lesson.id.startsWith("local-")) {
                SupabaseRepository.fetchMaterialsForLesson(lesson.id).getOrNull()
                    ?: com.lumora.learning.data.cache.OfflineStore.materials(this, selectedSubject!!, lesson.id)
            } else {
                com.lumora.learning.data.cache.OfflineStore.materials(this, selectedSubject!!, lesson.id)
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
        val etContent = edit("Lesson content (key concepts, formulas, examples)", existing?.contentMarkdown ?: "", true)
        val etMinutes = edit("Estimated minutes", (existing?.estimatedMinutes ?: 20).toString())
        val etOrder = edit("Order index", (existing?.orderIndex ?: (lessons.size)).toString())
        val spDifficulty = Spinner(this).apply {
            adapter = ArrayAdapter(this@TeacherMaterialsActivity, android.R.layout.simple_spinner_dropdown_item, listOf("beginner", "intermediate", "advanced"))
            setSelection(listOf("beginner", "intermediate", "advanced").indexOf(existing?.difficulty ?: "beginner").coerceAtLeast(0))
        }
        val cbPublished = CheckBox(this).apply { text = "Published (visible to students)"; isChecked = existing?.isPublished ?: true }
        listOf(etTitle, etSummary, etContent, etMinutes, etOrder, spDifficulty, cbPublished).forEach { dialogView.addView(it) }

        AlertDialog.Builder(this)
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
        AlertDialog.Builder(this)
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

    private fun showMaterialDialog(lesson: Lesson) {
        val subject = selectedSubject ?: return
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
        val types = listOf("pdf", "image", "document", "link", "note")
        val spType = Spinner(this).apply {
            adapter = ArrayAdapter(this@TeacherMaterialsActivity, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val etUrl = edit("External URL (for link or fallback)")
        val etNote = edit("Note text (for note materials)", true)
        val tvFile = TextView(this).apply {
            text = "No file chosen"
            setTextColor(resources.getColor(R.color.text_secondary_light, theme))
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

        AlertDialog.Builder(this)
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
                    }
                    val res = SupabaseRepository.createMaterial(StudyMaterial(
                        id = "", lessonId = lesson.id, subjectId = subject.id,
                        title = title, materialType = type, storagePath = storagePath,
                        externalUrl = url, noteText = note, isRequired = required, fileSizeBytes = size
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
            if (m.storagePath.isNotBlank()) {
                SupabaseClient.deleteWhere("study_materials", "id=eq.${m.id}", token)
                try { SupabaseClient.deleteStorageObject("study-materials", m.storagePath, token) } catch (_: Exception) {}
            } else {
                SupabaseClient.deleteWhere("study_materials", "id=eq.${m.id}", token)
            }
            runOnUiThread {
                toast("Material deleted")
                selectedLesson?.let { selectLesson(it) }
            }
        })
    }

    companion object { private const val REQ_PICK_FILE = 4101 }
}
