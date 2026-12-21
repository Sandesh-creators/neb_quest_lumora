package com.lumora.learning.teacher

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Announcement
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository
import org.json.JSONArray

class TeacherAssignmentsActivity : TeacherBaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private var selectedSubject: Subject? = null
    private var assignments: JSONArray = JSONArray()
    private var announcements: List<Announcement> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Assignments & Notices", "Post tasks and announcements for your subjects")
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
                    contentContainer().addView(UiKit.emptyText(this, "No subjects assigned yet."))
                    return@runOnUiThread
                }
                if (selectedSubject == null) selectedSubject = list.first()
                buildScreen()
                reload()
            }
        })
    }

    private fun buildScreen() {
        val c = contentContainer()
        c.removeAllViews()
        c.addView(UiKit.text(this, "Assigned subject", 13f, true, resources.getColor(R.color.text_primary_light, theme)))
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, subjects.map { it.name })
        spinner.setSelection(subjects.indexOfFirst { it.id == selectedSubject?.id }.coerceAtLeast(0))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (selectedSubject?.id != subjects[position].id) {
                    selectedSubject = subjects[position]
                    reload()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        c.addView(spinner)
        c.addView(UiKit.space(this, 8))

        val row = UiKit.row(this)
        val newAssign = UiKit.primaryButton(this, "+ New Assignment")
        newAssign.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = UiKit.dp(this@TeacherAssignmentsActivity, 4) }
        newAssign.setOnClickListener { showAssignmentDialog() }
        row.addView(newAssign)
        val newNotice = UiKit.outlineButton(this, "+ Post Notice")
        newNotice.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@TeacherAssignmentsActivity, 4) }
        newNotice.setOnClickListener { showNoticeDialog() }
        row.addView(newNotice)
        c.addView(row)
        c.addView(UiKit.space(this, 8))
    }

    private fun reload() {
        val subject = selectedSubject ?: return
        runAsync({
            var assigns = JSONArray()
            var anns: List<Announcement> = emptyList()
            if (TeacherData.isRemoteReady(this) && !subject.id.startsWith("local-")) {
                assigns = SupabaseRepository.fetchAssignmentsForSubject(subject.id).getOrNull() ?: JSONArray()
                anns = SupabaseRepository.fetchAnnouncements(subject.id).getOrNull().orEmpty()
            } else {
                anns = OfflineStore.announcements(this, subject.id)
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                assignments = assigns
                announcements = anns
                render()
            }
        })
    }

    private fun render() {
        val c = contentContainer()
        buildScreen()
        c.addView(UiKit.text(this, "Assignments (${assignments.length()})", 17f, true, resources.getColor(R.color.text_primary_light, theme)))
        if (assignments.length() == 0) {
            c.addView(UiKit.emptyText(this, "No assignments posted for ${selectedSubject?.name} yet."))
        } else {
            for (i in 0 until assignments.length()) {
                val o = assignments.getJSONObject(i)
                val card = UiKit.card(this)
                card.addView(UiKit.text(this, o.optString("title"), 15f, true, resources.getColor(R.color.text_primary_light, theme)))
                val instr = o.optString("instructions")
                if (instr.isNotBlank()) card.addView(UiKit.text(this, instr, 13f, false, resources.getColor(R.color.text_secondary_light, theme)))
                val due = o.optString("due_at", "")
                card.addView(UiKit.text(this, if (due.isNotBlank()) "Due: ${due.take(10)}" else "No due date", 11f, false, resources.getColor(R.color.accent_warning, theme)))
                val id = o.optString("id")
                val del = UiKit.smallButton(this, "Delete", false)
                del.setOnClickListener { confirmDeleteAssignment(id) }
                card.addView(UiKit.space(this, 4))
                card.addView(del)
                c.addView(card)
            }
        }

        c.addView(UiKit.space(this, 10))
        c.addView(UiKit.text(this, "Subject Notices (${announcements.size})", 17f, true, resources.getColor(R.color.text_primary_light, theme)))
        if (announcements.isEmpty()) {
            c.addView(UiKit.emptyText(this, "No notices posted yet."))
        } else {
            announcements.forEach { a ->
                val card = UiKit.card(this)
                card.addView(UiKit.text(this, a.title, 15f, true, resources.getColor(R.color.text_primary_light, theme)))
                card.addView(UiKit.text(this, a.body, 13f, false, resources.getColor(R.color.text_secondary_light, theme)))
                if (a.createdAt.isNotBlank()) card.addView(UiKit.text(this, a.createdAt.take(10), 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
                c.addView(card)
            }
        }
    }

    private fun showAssignmentDialog() {
        val subject = selectedSubject ?: return
        if (!TeacherData.isRemoteReady(this) || subject.id.startsWith("local-")) { toast("Connect to Supabase to post assignments"); return }
        val view = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(UiKit.dp(this@TeacherAssignmentsActivity, 20), UiKit.dp(this@TeacherAssignmentsActivity, 8), UiKit.dp(this@TeacherAssignmentsActivity, 20), 0) }
        val etTitle = EditText(this).apply { hint = "Assignment title"; minHeight = UiKit.dp(this@TeacherAssignmentsActivity, 48) }
        val etInstr = EditText(this).apply { hint = "Instructions"; minHeight = UiKit.dp(this@TeacherAssignmentsActivity, 80); inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE }
        val etDue = EditText(this).apply { hint = "Due date (YYYY-MM-DD, optional)"; minHeight = UiKit.dp(this@TeacherAssignmentsActivity, 48) }
        listOf(etTitle, etInstr, etDue).forEach { view.addView(it) }
        AlertDialog.Builder(this)
            .setTitle("New Assignment")
            .setView(ScrollView(this).apply { addView(view) })
            .setPositiveButton("Post") { _, _ ->
                val title = etTitle.text.toString().trim()
                if (title.isBlank()) { toast("Title required"); return@setPositiveButton }
                val dueRaw = etDue.text.toString().trim()
                val dueAt = if (dueRaw.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) "${dueRaw}T23:59:00+00:00" else dueRaw.ifBlank { null }
                runAsync({
                    val res = SupabaseRepository.createAssignment(subject.id, title, etInstr.text.toString().trim(), dueAt)
                    runOnUiThread {
                        toast(if (res.isSuccess) "Assignment posted" else "Failed: ${res.exceptionOrNull()?.message}")
                        reload()
                    }
                })
            }
            .setNegativeButton("Cancel", null).show()
    }

    private fun showNoticeDialog() {
        val subject = selectedSubject ?: return
        if (!TeacherData.isRemoteReady(this) || subject.id.startsWith("local-")) { toast("Connect to Supabase to post notices"); return }
        val view = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(UiKit.dp(this@TeacherAssignmentsActivity, 20), UiKit.dp(this@TeacherAssignmentsActivity, 8), UiKit.dp(this@TeacherAssignmentsActivity, 20), 0) }
        val etTitle = EditText(this).apply { hint = "Notice title"; minHeight = UiKit.dp(this@TeacherAssignmentsActivity, 48) }
        val etBody = EditText(this).apply { hint = "Message to students"; minHeight = UiKit.dp(this@TeacherAssignmentsActivity, 100); inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE }
        listOf(etTitle, etBody).forEach { view.addView(it) }
        AlertDialog.Builder(this)
            .setTitle("Post Subject Notice")
            .setView(ScrollView(this).apply { addView(view) })
            .setPositiveButton("Post") { _, _ ->
                val title = etTitle.text.toString().trim()
                if (title.isBlank()) { toast("Title required"); return@setPositiveButton }
                runAsync({
                    val res = SupabaseRepository.postAnnouncement(title, etBody.text.toString().trim(), subject.id)
                    runOnUiThread {
                        toast(if (res.isSuccess) "Notice posted" else "Failed: ${res.exceptionOrNull()?.message}")
                        reload()
                    }
                })
            }
            .setNegativeButton("Cancel", null).show()
    }

    private fun confirmDeleteAssignment(id: String) {
        if (!TeacherData.isRemoteReady(this) || selectedSubject?.id?.startsWith("local-") == true) { toast("Connect to Supabase to delete assignments"); return }
        runAsync({
            val r = SupabaseClient.deleteWhere("assignments", "id=eq.$id", PreferencesManager.getAccessToken() ?: "")
            runOnUiThread {
                toast(if (r.ok) "Assignment deleted" else "Delete failed")
                reload()
            }
        })
    }
}
