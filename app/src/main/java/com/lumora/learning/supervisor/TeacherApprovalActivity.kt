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

class TeacherApprovalActivity : SupervisorBaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private var teachers: List<Profile> = emptyList()
    private var assignedMap: Map<String, List<String>> = emptyMap()
    private var filter = "pending"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Teacher Applications", "Approve, reject, suspend & assign subjects")
        loadData()
    }

    private fun loadData() {
        val c = contentContainer()
        c.removeAllViews()
        if (!SupabaseRepository.isConfigured() || !OfflineStore.isOnline(this)) {
            c.addView(UiKit.emptyText(this, "Connect to Supabase to review teacher applications."))
            return
        }
        c.addView(UiKit.emptyText(this, "Loading teacher applications…"))
        runAsync({
            val subs = SupabaseRepository.fetchAllSubjects().getOrNull().orEmpty()
            val apps = SupabaseRepository.fetchTeacherApplications(filter).getOrNull().orEmpty()
            val assigned = mutableMapOf<String, List<String>>()
            for (t in apps) {
                assigned[t.id] = SupabaseRepository.fetchTeacherSubjects(t.id).getOrNull().orEmpty()
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                subjects = subs
                teachers = apps
                assignedMap = assigned
                render()
            }
        })
    }

    private fun render() {
        val c = contentContainer()
        c.removeAllViews()
        c.addView(UiKit.text(this, "Filter by status", 13f, true, resources.getColor(R.color.text_primary_light, theme)))
        val statuses = listOf("pending", "approved", "rejected", "suspended")
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, statuses)
        spinner.setSelection(statuses.indexOf(filter).coerceAtLeast(0))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (filter != statuses[position]) { filter = statuses[position]; loadData() }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        c.addView(spinner)
        c.addView(UiKit.space(this, 8))

        val pendingCount = if (filter == "pending") teachers.size else null
        if (pendingCount != null) {
            c.addView(UiKit.text(this, "⏳ Pending queue: ${teachers.size} application(s)", 15f, true, resources.getColor(R.color.accent_warning, theme)))
            c.addView(UiKit.space(this, 6))
        }
        if (teachers.isEmpty()) {
            c.addView(UiKit.emptyText(this, "No $filter teacher applications."))
            return
        }
        teachers.forEach { t ->
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, t.fullName.ifBlank { "(No name provided)" }, 16f, true, resources.getColor(R.color.text_primary_light, theme)))
            card.addView(UiKit.text(this, "${t.email} · status: ${t.approvalStatus}", 12f, false, resources.getColor(R.color.text_secondary_light, theme)))
            if (t.qualifications.isNotBlank()) card.addView(UiKit.text(this, "Qualifications/notes: ${t.qualifications}", 12f, false, resources.getColor(R.color.text_secondary_light, theme)))
            if (t.rejectionReason.isNotBlank()) card.addView(UiKit.text(this, "Reason: ${t.rejectionReason}", 12f, false, resources.getColor(R.color.accent_warning, theme)))
            val reqNames = t.requestedSubjects.mapNotNull { id -> subjects.firstOrNull { it.id == id }?.name }
            if (reqNames.isNotEmpty()) card.addView(UiKit.text(this, "Requested subjects: ${reqNames.joinToString(", ")}", 12f, false, resources.getColor(R.color.accent_secondary, theme)))
            val assignedNames = assignedMap[t.id].orEmpty().mapNotNull { id -> subjects.firstOrNull { it.id == id }?.name }
            if (assignedNames.isNotEmpty()) card.addView(UiKit.text(this, "Assigned subjects: ${assignedNames.joinToString(", ")}", 12f, true, resources.getColor(R.color.accent_success, theme)))
            card.addView(UiKit.space(this, 8))

            when (t.approvalStatus) {
                "pending" -> {
                    val row = UiKit.row(this)
                    val approve = UiKit.smallButton(this, "✓ Approve", true)
                    approve.setOnClickListener { showApproveDialog(t) }
                    row.addView(approve)
                    val reject = UiKit.smallButton(this, "✕ Reject", false)
                    reject.setOnClickListener { showRejectDialog(t) }
                    row.addView(reject)
                    card.addView(row)
                }
                "approved" -> {
                    val row = UiKit.row(this)
                    val manage = UiKit.smallButton(this, "Manage Subjects", true)
                    manage.setOnClickListener { showApproveDialog(t, isManage = true) }
                    row.addView(manage)
                    val suspend = UiKit.smallButton(this, "Suspend", false)
                    suspend.setOnClickListener { showSuspendDialog(t) }
                    row.addView(suspend)
                    val revoke = UiKit.smallButton(this, "Revoke", false)
                    revoke.setOnClickListener { showRejectDialog(t) }
                    row.addView(revoke)
                    card.addView(row)
                }
                "rejected", "suspended" -> {
                    val row = UiKit.row(this)
                    val approve = UiKit.smallButton(this, "Approve & Assign", true)
                    approve.setOnClickListener { showApproveDialog(t) }
                    row.addView(approve)
                    val reject = UiKit.smallButton(this, "Reject", false)
                    reject.setOnClickListener { showRejectDialog(t) }
                    row.addView(reject)
                    card.addView(row)
                }
            }
            c.addView(card)
        }
    }

    private fun showApproveDialog(t: Profile, isManage: Boolean = false) {
        if (subjects.isEmpty()) { toast("Create subjects first in Subjects & Assignments"); return }
        val names = subjects.map { it.name }.toTypedArray()
        val currentlyAssigned = assignedMap[t.id].orEmpty().toSet()
        val preselected = if (isManage) currentlyAssigned else (currentlyAssigned + t.requestedSubjects).filter { it in subjects.map { s -> s.id } }.toSet()
        val checked = BooleanArray(subjects.size) { subjects[it].id in preselected }
        AlertDialog.Builder(this)
            .setTitle(if (isManage) "Manage subjects for ${t.fullName}" else "Approve ${t.fullName} & assign subjects")
            .setMultiChoiceItems(names, checked) { _, which, isChecked -> checked[which] = isChecked }
            .setPositiveButton(if (isManage) "Save Assignments" else "Approve") { _, _ ->
                val selectedIds = subjects.indices.filter { checked[it] }.map { subjects[it].id }.toSet()
                runAsync({
                    var ok = true
                    var err = ""
                    if (!isManage) {
                        val res = SupabaseRepository.setTeacherApproval(t.id, "approved", "")
                        if (res.isFailure) { ok = false; err = res.exceptionOrNull()?.message ?: "" }
                    }
                    if (ok) {
                        val toAdd = selectedIds - currentlyAssigned
                        val toRemove = currentlyAssigned - selectedIds
                        for (sid in toAdd) {
                            val r = SupabaseRepository.assignTeacherSubject(t.id, sid)
                            if (r.isFailure) { ok = false; err = r.exceptionOrNull()?.message ?: "" }
                        }
                        for (sid in toRemove) {
                            SupabaseRepository.removeTeacherSubject(t.id, sid)
                        }
                    }
                    runOnUiThread {
                        toast(if (ok) "Teacher approved & subjects updated" else "Failed: $err")
                        filter = "approved"
                        loadData()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showRejectDialog(t: Profile) {
        val input = EditText(this).apply {
            hint = "Rejection reason (optional)"
            minHeight = UiKit.dp(this@TeacherApprovalActivity, 48)
        }
        val wrap = FrameLayout(this).apply {
            setPadding(UiKit.dp(this@TeacherApprovalActivity, 20), UiKit.dp(this@TeacherApprovalActivity, 8), UiKit.dp(this@TeacherApprovalActivity, 20), 0)
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle("Reject ${t.fullName}")
            .setView(wrap)
            .setPositiveButton("Reject") { _, _ ->
                val reason = input.text.toString().trim()
                runAsync({
                    val res = SupabaseRepository.setTeacherApproval(t.id, "rejected", reason)
                    runOnUiThread {
                        toast(if (res.isSuccess) "Application rejected" else "Failed: ${res.exceptionOrNull()?.message}")
                        loadData()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showSuspendDialog(t: Profile) {
        val input = EditText(this).apply { hint = "Suspension reason (optional)"; minHeight = UiKit.dp(this@TeacherApprovalActivity, 48) }
        val wrap = FrameLayout(this).apply {
            setPadding(UiKit.dp(this@TeacherApprovalActivity, 20), UiKit.dp(this@TeacherApprovalActivity, 8), UiKit.dp(this@TeacherApprovalActivity, 20), 0)
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle("Suspend ${t.fullName}")
            .setView(wrap)
            .setPositiveButton("Suspend") { _, _ ->
                val reason = input.text.toString().trim()
                runAsync({
                    val res = SupabaseRepository.setTeacherApproval(t.id, "suspended", reason)
                    runOnUiThread {
                        toast(if (res.isSuccess) "Teacher suspended" else "Failed: ${res.exceptionOrNull()?.message}")
                        loadData()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
