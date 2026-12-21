package com.lumora.learning.supervisor

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.R
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Profile
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseRepository

class SupervisorSubjectsActivity : SupervisorBaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private var approvedTeachers: List<Profile> = emptyList()
    private var teacherSubjectPairs: List<Pair<String, String>> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Subjects & Assignments", "Create, edit, archive subjects & assign teachers")
        loadData()
    }

    private fun remoteReady() = SupabaseRepository.isConfigured() && OfflineStore.isOnline(this)

    private fun loadData() {
        val c = contentContainer()
        c.removeAllViews()
        if (!remoteReady()) {
            c.addView(UiKit.emptyText(this, "Connect to Supabase to manage subjects and teacher assignments."))
            return
        }
        c.addView(UiKit.emptyText(this, "Loading subjects…"))
        runAsync({
            val subs = SupabaseRepository.fetchAllSubjects().getOrNull().orEmpty()
            val allProfiles = SupabaseRepository.fetchAllProfiles().getOrNull().orEmpty()
            val teachers = allProfiles.filter { it.role == "teacher" && it.approvalStatus == "approved" }
            val pairs = SupabaseRepository.fetchAllTeacherSubjects().getOrNull().orEmpty()
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                subjects = subs
                approvedTeachers = teachers
                teacherSubjectPairs = pairs
                render()
            }
        })
    }

    private fun render() {
        val c = contentContainer()
        c.removeAllViews()
        val add = UiKit.primaryButton(this, "+ New Subject")
        add.setOnClickListener { showSubjectDialog(null) }
        c.addView(add)
        c.addView(UiKit.space(this, 10))
        if (subjects.isEmpty()) {
            c.addView(UiKit.emptyText(this, "No subjects yet. Create Physics, Mathematics, Chemistry, Biology or any new subject."))
            return
        }
        subjects.forEach { s ->
            val card = UiKit.card(this)
            val titleRow = UiKit.row(this)
            val dot = TextView(this).apply {
                text = "●"
                textSize = 20f
                try { setTextColor(android.graphics.Color.parseColor(s.colorHex)) } catch (_: Exception) {}
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@SupervisorSubjectsActivity, 28), LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            titleRow.addView(dot)
            val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            titleCol.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            titleCol.addView(UiKit.text(this, s.name, 16f, true, resources.getColor(R.color.text_primary_light, theme)))
            titleCol.addView(UiKit.text(this, "slug: ${s.slug} · ${if (s.isActive) "Active ✅" else "Archived"} · ${s.colorHex}", 11f, false, resources.getColor(if (s.isActive) R.color.accent_success else R.color.accent_warning, theme)))
            titleRow.addView(titleCol)
            card.addView(titleRow)
            if (s.description.isNotBlank()) card.addView(UiKit.text(this, s.description, 12f, false, resources.getColor(R.color.text_secondary_light, theme)))

            val assignedTeachers = teacherSubjectPairs.filter { it.second == s.id }.map { it.first }
            val assignedNames = assignedTeachers.mapNotNull { tid -> approvedTeachers.firstOrNull { it.id == tid }?.fullName }
            card.addView(UiKit.text(this, "Assigned teachers: ${assignedNames.joinToString(", ").ifBlank { "None" }}", 12f, false, resources.getColor(R.color.accent_secondary, theme)))
            card.addView(UiKit.space(this, 8))

            val row = UiKit.row(this)
            val edit = UiKit.smallButton(this, "Edit", false)
            edit.setOnClickListener { showSubjectDialog(s) }
            row.addView(edit)
            val archive = UiKit.smallButton(this, if (s.isActive) "Archive" else "Activate", true)
            archive.setOnClickListener {
                runAsync({
                    val res = SupabaseRepository.upsertSubject(s.copy(isActive = !s.isActive))
                    runOnUiThread {
                        toast(if (res.isSuccess) if (!s.isActive) "Subject activated" else "Subject archived" else "Failed: ${res.exceptionOrNull()?.message}")
                        loadData()
                    }
                })
            }
            row.addView(archive)
            val assign = UiKit.smallButton(this, "Assign Teachers", false)
            assign.setOnClickListener { showAssignTeachersDialog(s) }
            row.addView(assign)
            card.addView(row)
            c.addView(card)
        }
    }

    private fun showSubjectDialog(existing: Subject?) {
        if (!remoteReady()) { toast("Connect to Supabase first"); return }
        val view = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(UiKit.dp(this@SupervisorSubjectsActivity, 20), UiKit.dp(this@SupervisorSubjectsActivity, 8), UiKit.dp(this@SupervisorSubjectsActivity, 20), 0) }
        fun edit(hint: String, initial: String = "", multiline: Boolean = false) = EditText(this).apply {
            this.hint = hint; setText(initial)
            if (multiline) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minHeight = UiKit.dp(this@SupervisorSubjectsActivity, 48)
        }
        val etName = edit("Subject name (e.g., Biology)", existing?.name ?: "")
        val etSlug = edit("Slug (e.g., biology)", existing?.slug ?: "")
        val etColor = edit("Color hex (e.g., #10B981)", existing?.colorHex ?: "#3B82F6")
        val etDesc = edit("Description (chapter overview)", existing?.description ?: "", true)
        val cbActive = CheckBox(this).apply { text = "Active (visible to students)"; isChecked = existing?.isActive ?: true }
        listOf(etName, etSlug, etColor, etDesc, cbActive).forEach { view.addView(it) }
        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "New Subject" else "Edit Subject")
            .setView(ScrollView(this).apply { addView(view) })
            .setPositiveButton("Save") { _, _ ->
                val name = etName.text.toString().trim()
                val slug = etSlug.text.toString().trim().lowercase()
                if (name.isBlank() || slug.isBlank()) { toast("Name and slug are required"); return@setPositiveButton }
                val subject = Subject(
                    id = existing?.id ?: "",
                    slug = slug, name = name,
                    colorHex = etColor.text.toString().trim().ifBlank { "#3B82F6" },
                    description = etDesc.text.toString().trim(),
                    isActive = cbActive.isChecked
                )
                runAsync({
                    val res = SupabaseRepository.upsertSubject(subject)
                    runOnUiThread {
                        toast(if (res.isSuccess) "Subject saved" else "Save failed: ${res.exceptionOrNull()?.message}")
                        loadData()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showAssignTeachersDialog(subject: Subject) {
        if (!remoteReady()) { toast("Connect to Supabase first"); return }
        if (approvedTeachers.isEmpty()) { toast("No approved teachers yet. Approve teacher applications first."); return }
        val current = teacherSubjectPairs.filter { it.second == subject.id }.map { it.first }.toSet()
        val names = approvedTeachers.map { "${it.fullName.ifBlank { it.email }}" }.toTypedArray()
        val checked = BooleanArray(approvedTeachers.size) { approvedTeachers[it].id in current }
        AlertDialog.Builder(this)
            .setTitle("Assign teachers — ${subject.name}")
            .setMultiChoiceItems(names, checked) { _, which, isChecked -> checked[which] = isChecked }
            .setPositiveButton("Save") { _, _ ->
                val selected = approvedTeachers.indices.filter { checked[it] }.map { approvedTeachers[it].id }.toSet()
                val toAdd = selected - current
                val toRemove = current - selected
                runAsync({
                    var ok = true
                    var err = ""
                    for (tid in toAdd) {
                        val r = SupabaseRepository.assignTeacherSubject(tid, subject.id)
                        if (r.isFailure) { ok = false; err = r.exceptionOrNull()?.message ?: "" }
                    }
                    for (tid in toRemove) SupabaseRepository.removeTeacherSubject(tid, subject.id)
                    runOnUiThread {
                        toast(if (ok) "Teacher assignments saved" else "Failed: $err")
                        loadData()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
