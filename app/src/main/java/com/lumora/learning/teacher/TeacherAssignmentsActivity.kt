package com.lumora.learning.teacher

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.LumoraMotion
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
                    contentContainer().addView(UiKit.emptyState(
                        this, R.drawable.ic_clipboard, "No assigned subjects",
                        "A supervisor assigns subjects to approved teachers before you can post assignments."
                    ))
                    return@runOnUiThread
                }
                if (selectedSubject == null) selectedSubject = list.first()
                render()
                reload()
            }
        })
    }

    private fun render() {
        val c = contentContainer()
        c.removeAllViews()

        c.addView(UiKit.minorLabel(this, "ASSIGNED SUBJECT"))
        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        subjects.forEach { s ->
            val selected = s.id == selectedSubject?.id
            val color = UiKit.subjectColor(this, s.name)
            val tint = UiKit.subjectTint(this, s.name)
            val chip = TextView(this).apply {
                text = s.name
                textSize = 13f
                gravity = Gravity.CENTER
                minHeight = UiKit.dp(this@TeacherAssignmentsActivity, 44)
                setPadding(UiKit.dp(this@TeacherAssignmentsActivity, 12), UiKit.dp(this@TeacherAssignmentsActivity, 8), UiKit.dp(this@TeacherAssignmentsActivity, 12), UiKit.dp(this@TeacherAssignmentsActivity, 8))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = UiKit.dp(this@TeacherAssignmentsActivity, 6)
                }
                setTextColor(if (selected) UiKit.onPrimary(this@TeacherAssignmentsActivity) else color)
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@TeacherAssignmentsActivity, 22).toFloat()
                    setColor(if (selected) UiKit.primary(this@TeacherAssignmentsActivity) else tint)
                }
                setOnClickListener {
                    if (selectedSubject?.id != s.id) {
                        selectedSubject = s
                        LumoraMotion.pop(this, 1.05f)
                        render()
                        reload()
                    }
                }
                try { typeface = androidx.core.content.res.ResourcesCompat.getFont(this@TeacherAssignmentsActivity, R.font.lexend_semibold) } catch (_: Exception) {}
            }
            chipRow.addView(chip)
        }
        c.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chipRow)
        })
        c.addView(UiKit.space(this, 12))

        val row = UiKit.row(this)
        val newAssign = UiKit.primaryButton(this, "+ New Assignment")
        newAssign.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = UiKit.dp(this@TeacherAssignmentsActivity, 4) }
        LumoraMotion.bindPressScale(newAssign)
        newAssign.setOnClickListener { showAssignmentDialog() }
        row.addView(newAssign)
        val newNotice = UiKit.outlineButton(this, "+ Post Notice")
        newNotice.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@TeacherAssignmentsActivity, 4) }
        LumoraMotion.bindPressScale(newNotice)
        newNotice.setOnClickListener { showNoticeDialog() }
        row.addView(newNotice)
        c.addView(row)
        c.addView(UiKit.space(this, 16))

        c.addView(UiKit.text(this, "Assignments (${assignments.length()})", 18f, true, UiKit.ink(this)))
        c.addView(UiKit.space(this, 8))
        if (assignments.length() == 0) {
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_clipboard, "No assignments yet",
                "Post a task for ${selectedSubject?.name ?: "this subject"} with clear instructions and an optional due date."
            ))
        } else {
            for (i in 0 until assignments.length()) {
                val o = assignments.getJSONObject(i)
                val card = UiKit.card(this)
                val top = UiKit.row(this)
                top.gravity = Gravity.CENTER_VERTICAL
                val iconWrap = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        cornerRadius = UiKit.dp(this@TeacherAssignmentsActivity, 12).toFloat()
                        setColor(UiKit.primaryContainer(this@TeacherAssignmentsActivity))
                    }
                    layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@TeacherAssignmentsActivity, 36), UiKit.dp(this@TeacherAssignmentsActivity, 36))
                }
                iconWrap.addView(UiKit.icon(this, R.drawable.ic_clipboard, 18, UiKit.primary(this)))
                top.addView(iconWrap)
                val titleCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@TeacherAssignmentsActivity, 10) }
                }
                titleCol.addView(UiKit.text(this, o.optString("title"), 15f, true, UiKit.ink(this)))
                val due = o.optString("due_at", "")
                titleCol.addView(UiKit.text(
                    this,
                    if (due.isNotBlank()) "Due ${due.take(10)}" else "No due date",
                    11f, false, if (due.isNotBlank()) UiKit.warning(this) else UiKit.inkSecondary(this)
                ))
                top.addView(titleCol)
                card.addView(top)
                val instr = o.optString("instructions")
                if (instr.isNotBlank()) {
                    card.addView(UiKit.text(this, instr, 13f, false, UiKit.inkSecondary(this)).apply {
                        setPadding(0, UiKit.dp(this@TeacherAssignmentsActivity, 10), 0, 0)
                    })
                }
                card.addView(UiKit.space(this, 8))
                val del = UiKit.smallButton(this, "Delete", false)
                del.setOnClickListener { confirmDeleteAssignment(o.optString("id")) }
                card.addView(del)
                c.addView(card)
                LumoraMotion.entranceView(card, i)
            }
        }

        c.addView(UiKit.space(this, 18))
        c.addView(UiKit.text(this, "Subject Notices (${announcements.size})", 18f, true, UiKit.ink(this)))
        c.addView(UiKit.space(this, 8))
        if (announcements.isEmpty()) {
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_notifications, "No notices yet",
                "Post a notice to keep students informed about ${selectedSubject?.name ?: "this subject"}."
            ))
        } else {
            announcements.forEachIndexed { index, a ->
                val card = UiKit.card(this)
                val top = UiKit.row(this)
                top.gravity = Gravity.CENTER_VERTICAL
                val iconWrap = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        cornerRadius = UiKit.dp(this@TeacherAssignmentsActivity, 12).toFloat()
                        setColor(UiKit.subjectTint(this@TeacherAssignmentsActivity, selectedSubject?.name ?: ""))
                    }
                    layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@TeacherAssignmentsActivity, 36), UiKit.dp(this@TeacherAssignmentsActivity, 36))
                }
                iconWrap.addView(UiKit.icon(this, R.drawable.ic_notifications, 18, UiKit.subjectColor(this, selectedSubject?.name ?: "")))
                top.addView(iconWrap)
                val titleCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@TeacherAssignmentsActivity, 10) }
                }
                titleCol.addView(UiKit.text(this, a.title, 15f, true, UiKit.ink(this)))
                if (a.createdAt.isNotBlank()) {
                    titleCol.addView(UiKit.text(this, a.createdAt.take(10), 11f, false, UiKit.inkSecondary(this)))
                }
                top.addView(titleCol)
                card.addView(top)
                if (a.body.isNotBlank()) {
                    card.addView(UiKit.text(this, a.body, 13f, false, UiKit.inkSecondary(this)).apply {
                        setPadding(0, UiKit.dp(this@TeacherAssignmentsActivity, 10), 0, 0)
                    })
                }
                c.addView(card)
                LumoraMotion.entranceView(card, index)
            }
        }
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

    private fun updateListOnly() {
        // Re-render everything below the subject chooser for fresh assignments/notices
        val c = contentContainer()
        while (c.childCount > 2) c.removeViewAt(c.childCount - 1)
        render()
    }

    private fun styledInput(hint: String, multiline: Boolean = false): EditText = EditText(this).apply {
        this.hint = hint
        if (multiline) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        setBackgroundResource(R.drawable.bg_input)
        setPadding(UiKit.dp(this@TeacherAssignmentsActivity, 12), UiKit.dp(this@TeacherAssignmentsActivity, 10), UiKit.dp(this@TeacherAssignmentsActivity, 12), UiKit.dp(this@TeacherAssignmentsActivity, 10))
        minHeight = UiKit.dp(this@TeacherAssignmentsActivity, if (multiline) 100 else 48)
        setTextColor(UiKit.ink(this@TeacherAssignmentsActivity))
        setHintTextColor(UiKit.inkSecondary(this@TeacherAssignmentsActivity))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = UiKit.dp(this@TeacherAssignmentsActivity, 10)
        }
    }

    private fun showAssignmentDialog() {
        val subject = selectedSubject ?: return
        if (!TeacherData.isRemoteReady(this) || subject.id.startsWith("local-")) { toast("Connect to Supabase to post assignments"); return }
        val view = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@TeacherAssignmentsActivity, 20), UiKit.dp(this@TeacherAssignmentsActivity, 8), UiKit.dp(this@TeacherAssignmentsActivity, 20), 0)
        }
        val etTitle = styledInput("Assignment title")
        val etInstr = styledInput("Instructions", true)
        val etDue = styledInput("Due date (YYYY-MM-DD, optional)")
        listOf(etTitle, etInstr, etDue).forEach { view.addView(it) }
        styledDialog()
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
        val view = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@TeacherAssignmentsActivity, 20), UiKit.dp(this@TeacherAssignmentsActivity, 8), UiKit.dp(this@TeacherAssignmentsActivity, 20), 0)
        }
        val etTitle = styledInput("Notice title")
        val etBody = styledInput("Message to students", true)
        listOf(etTitle, etBody).forEach { view.addView(it) }
        styledDialog()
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
