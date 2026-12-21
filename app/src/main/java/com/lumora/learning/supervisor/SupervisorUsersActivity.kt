package com.lumora.learning.supervisor

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Profile
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository

class SupervisorUsersActivity : SupervisorBaseActivity() {

    private var allProfiles: List<Profile> = emptyList()
    private var filter = "all"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Users & Roles", "Browse students, teachers & supervisors; manage roles")
        loadUsers()
    }

    private fun remoteReady() = SupabaseRepository.isConfigured() && OfflineStore.isOnline(this)

    private fun loadUsers() {
        val c = contentContainer()
        c.removeAllViews()
        if (!remoteReady()) {
            c.addView(UiKit.emptyText(this, "Connect to Supabase to browse users."))
            return
        }
        c.addView(UiKit.emptyText(this, "Loading users…"))
        runAsync({
            val list = SupabaseRepository.fetchAllProfiles().getOrNull().orEmpty()
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                allProfiles = list
                render()
            }
        })
    }

    private fun render() {
        val c = contentContainer()
        c.removeAllViews()
        c.addView(UiKit.text(this, "Filter by role", 13f, true, resources.getColor(R.color.text_primary_light, theme)))
        val filters = listOf("all", "student", "teacher", "supervisor")
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, filters)
        spinner.setSelection(filters.indexOf(filter).coerceAtLeast(0))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (filter != filters[position]) { filter = filters[position]; render() }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        c.addView(spinner)
        c.addView(UiKit.space(this, 8))

        val filtered = if (filter == "all") allProfiles else allProfiles.filter { it.role == filter }
        c.addView(UiKit.text(this, "${filtered.size} user(s)", 13f, true, resources.getColor(R.color.text_secondary_light, theme)))
        c.addView(UiKit.space(this, 6))
        if (filtered.isEmpty()) {
            c.addView(UiKit.emptyText(this, "No users in this category."))
            return
        }
        filtered.forEach { p ->
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, p.fullName.ifBlank { "(No name)" }, 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            card.addView(UiKit.text(this, "${p.email} · ${p.role} · ${p.approvalStatus}", 12f, false, resources.getColor(R.color.text_secondary_light, theme)))
            if (p.gradeLevel.isNotBlank()) card.addView(UiKit.text(this, "Grade: ${p.gradeLevel}", 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
            if (p.qualifications.isNotBlank()) card.addView(UiKit.text(this, "Notes: ${p.qualifications.take(120)}", 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
            card.addView(UiKit.space(this, 8))
            val row = UiKit.row(this)
            val roleBtn = UiKit.smallButton(this, "Change Role", false)
            roleBtn.setOnClickListener { showRoleDialog(p) }
            row.addView(roleBtn)
            val statusBtn = UiKit.smallButton(this, "Set Status", false)
            statusBtn.setOnClickListener { showStatusDialog(p) }
            row.addView(statusBtn)
            val actBtn = UiKit.smallButton(this, "Activity", true)
            actBtn.setOnClickListener { showActivity(p) }
            row.addView(actBtn)
            card.addView(row)
            c.addView(card)
        }
    }

    private fun showRoleDialog(p: Profile) {
        val roles = listOf("student", "teacher", "supervisor")
        AlertDialog.Builder(this)
            .setTitle("Change role — ${p.fullName.ifBlank { p.email }}")
            .setSingleChoiceItems(roles.toTypedArray(), roles.indexOf(p.role).coerceAtLeast(0)) { dialog, which ->
                val newRole = roles[which]
                runAsync({
                    val res = SupabaseRepository.updateProfileRole(p.id, newRole)
                    runOnUiThread {
                        dialog.dismiss()
                        toast(if (res.isSuccess) "Role updated to $newRole" else "Update failed: ${res.exceptionOrNull()?.message}")
                        loadUsers()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showStatusDialog(p: Profile) {
        val statuses = listOf("approved", "pending", "rejected", "suspended")
        AlertDialog.Builder(this)
            .setTitle("Set approval status — ${p.fullName.ifBlank { p.email }}")
            .setSingleChoiceItems(statuses.toTypedArray(), statuses.indexOf(p.approvalStatus).coerceAtLeast(0)) { dialog, which ->
                val status = statuses[which]
                runAsync({
                    val res = SupabaseRepository.setTeacherApproval(p.id, status, "")
                    runOnUiThread {
                        dialog.dismiss()
                        toast(if (res.isSuccess) "Status set to $status" else "Update failed: ${res.exceptionOrNull()?.message}")
                        loadUsers()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showActivity(p: Profile) {
        if (!remoteReady()) return
        runAsync({
            val token = PreferencesManager.getAccessToken() ?: ""
            val prog = SupabaseClient.select("lesson_progress", "select=id&student_id=eq.${p.id}&read_completed=eq.true", token)
            val attempts = SupabaseClient.select("quiz_attempts", "select=score,total_questions&student_id=eq.${p.id}", token)
            val progCount = if (prog.ok) prog.jsonArray()?.length() ?: 0 else 0
            val attemptArr = if (attempts.ok) attempts.jsonArray() ?: org.json.JSONArray() else org.json.JSONArray()
            var score = 0; var totalQ = 0
            for (i in 0 until attemptArr.length()) {
                val o = attemptArr.getJSONObject(i)
                score += o.optInt("score"); totalQ += o.optInt("total_questions")
            }
            val avg = if (totalQ > 0) score * 100 / totalQ else 0
            runOnUiThread {
                AlertDialog.Builder(this)
                    .setTitle("Activity — ${p.fullName.ifBlank { p.email }}")
                    .setMessage("Role: ${p.role}\nStatus: ${p.approvalStatus}\n\nLessons read: $progCount\nQuiz attempts: ${attemptArr.length()}\nAverage quiz score: $avg%")
                    .setPositiveButton("Close", null)
                    .show()
            }
        })
    }
}
