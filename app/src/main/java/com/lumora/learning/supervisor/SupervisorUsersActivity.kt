package com.lumora.learning.supervisor

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Profile
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository

class SupervisorUsersActivity : SupervisorBaseActivity() {

    private var allProfiles: List<Profile> = emptyList()
    private var filter = "all"
    private var statusFilter = "all"
    private var query = ""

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
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_cloud_off, "Connect to Supabase",
                "Browse students, teachers & supervisors when you're online."
            ))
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

        val search = EditText(this).apply {
            hint = "Search name or email…"
            setText(query)
            setSingleLine(true)
            setBackgroundResource(R.drawable.bg_input)
            setPadding(UiKit.dp(this@SupervisorUsersActivity, 14), UiKit.dp(this@SupervisorUsersActivity, 12), UiKit.dp(this@SupervisorUsersActivity, 14), UiKit.dp(this@SupervisorUsersActivity, 12))
            minHeight = UiKit.dp(this@SupervisorUsersActivity, 48)
            setTextColor(UiKit.ink(this@SupervisorUsersActivity))
            setHintTextColor(UiKit.inkSecondary(this@SupervisorUsersActivity))
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                query = s?.toString().orEmpty()
                renderList()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        c.addView(search)
        c.addView(UiKit.space(this, 10))

        // Role chips
        val roleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("all" to "All", "student" to "Students", "teacher" to "Teachers", "supervisor" to "Supervisors").forEachIndexed { index, (key, label) ->
            val chip = TextView(this).apply {
                text = label
                textSize = 11f
                gravity = Gravity.CENTER
                minHeight = UiKit.dp(this@SupervisorUsersActivity, 44)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = if (index < 3) UiKit.dp(this@SupervisorUsersActivity, 4) else 0
                }
                setOnClickListener {
                    if (filter != key) { filter = key; render() }
                }
                try { typeface = androidx.core.content.res.ResourcesCompat.getFont(this@SupervisorUsersActivity, R.font.lexend_semibold) } catch (_: Exception) {}
            }
            val sel = filter == key
            chip.setTextColor(if (sel) UiKit.onPrimary(this) else UiKit.ink(this))
            chip.setBackgroundResource(if (sel) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
            roleRow.addView(chip)
        }
        c.addView(roleRow)
        c.addView(UiKit.space(this, 8))

        // Status chips
        val statusRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("all" to "Any status", "approved" to "Approved", "pending" to "Pending", "rejected" to "Rejected", "suspended" to "Suspended").forEachIndexed { index, (key, label) ->
            val chip = TextView(this).apply {
                text = label
                textSize = 10f
                gravity = Gravity.CENTER
                minHeight = UiKit.dp(this@SupervisorUsersActivity, 40)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = if (index < 4) UiKit.dp(this@SupervisorUsersActivity, 3) else 0
                }
                setOnClickListener {
                    if (statusFilter != key) { statusFilter = key; render() }
                }
            }
            val sel = statusFilter == key
            chip.setTextColor(if (sel) UiKit.onPrimary(this) else UiKit.inkSecondary(this))
            chip.setBackgroundResource(if (sel) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
            statusRow.addView(chip)
        }
        c.addView(statusRow)
        c.addView(UiKit.space(this, 12))

        val listContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        c.addView(listContainer)
        renderListInto(listContainer)
    }

    private fun renderList() {
        val root = contentContainer()
        val listContainer = root.getChildAt(root.childCount - 1) as? LinearLayout ?: return
        renderListInto(listContainer)
    }

    private fun renderListInto(container: LinearLayout) {
        container.removeAllViews()
        val filtered = allProfiles.filter { p ->
            val matchesRole = filter == "all" || p.role == filter
            val matchesStatus = statusFilter == "all" || p.approvalStatus == statusFilter
            val q = query.trim()
            val matchesQuery = q.isBlank() || p.fullName.contains(q, true) || p.email.contains(q, true)
            matchesRole && matchesStatus && matchesQuery
        }
        container.addView(UiKit.text(this, "${filtered.size} user(s)", 13f, true, UiKit.inkSecondary(this)).apply {
            setPadding(0, 0, 0, UiKit.dp(this@SupervisorUsersActivity, 8))
        })
        if (filtered.isEmpty()) {
            container.addView(UiKit.emptyState(
                this, R.drawable.ic_users, "No users found",
                "Try clearing the search or choosing a different role/status filter."
            ))
            return
        }
        filtered.forEachIndexed { index, p ->
            val card = UiKit.card(this)
            val top = UiKit.row(this)
            top.gravity = Gravity.CENTER_VERTICAL
            val roleColor = when (p.role) {
                "teacher" -> com.lumora.learning.common.UiKit.color(this, R.attr.lumoraPrimary)
                "supervisor" -> UiKit.warning(this)
                else -> UiKit.primary(this)
            }
            val roleIcon = when (p.role) {
                "teacher" -> R.drawable.ic_teacher
                "supervisor" -> R.drawable.ic_shield
                else -> R.drawable.ic_school
            }
            val avatar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(UiKit.primaryContainer(this@SupervisorUsersActivity))
                }
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@SupervisorUsersActivity, 42), UiKit.dp(this@SupervisorUsersActivity, 42))
            }
            avatar.addView(UiKit.icon(this, roleIcon, 20, roleColor))
            top.addView(avatar)
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = UiKit.dp(this@SupervisorUsersActivity, 12)
                }
            }
            col.addView(UiKit.text(this, p.fullName.ifBlank { "(No name)" }, 15f, true, UiKit.ink(this)))
            col.addView(UiKit.text(this, p.email, 12f, false, UiKit.inkSecondary(this)))
            top.addView(col)
            val roleChipBg = if (p.role == "teacher") UiKit.primaryContainer(this) else UiKit.tonal(this)
            val roleChipFg = when (p.role) {
                "teacher" -> UiKit.onPrimaryContainer(this)
                "supervisor" -> UiKit.warning(this)
                else -> UiKit.primary(this)
            }
            top.addView(UiKit.chip(this, p.role.replaceFirstChar { it.uppercase() }, roleChipBg, roleChipFg))
            card.addView(top)

            val meta = UiKit.row(this)
            meta.setPadding(0, UiKit.dp(this@SupervisorUsersActivity, 8), 0, 0)
            val statusColor = when (p.approvalStatus) {
                "approved" -> UiKit.success(this)
                "pending" -> UiKit.warning(this)
                else -> UiKit.danger(this)
            }
            meta.addView(UiKit.chip(this, p.approvalStatus.replaceFirstChar { it.uppercase() }, UiKit.tonal(this), statusColor))
            if (p.gradeLevel.isNotBlank()) {
                meta.addView(UiKit.text(this, "Grade ${p.gradeLevel}", 11f, false, UiKit.inkSecondary(this)).apply {
                    setPadding(UiKit.dp(this@SupervisorUsersActivity, 8), 0, 0, 0)
                })
            }
            card.addView(meta)
            if (p.qualifications.isNotBlank()) {
                card.addView(UiKit.text(this, "Notes: ${p.qualifications.take(120)}", 11f, false, UiKit.inkSecondary(this)).apply {
                    setPadding(0, UiKit.dp(this@SupervisorUsersActivity, 6), 0, 0)
                })
            }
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
            container.addView(card)
            LumoraMotion.entranceView(card, index)
        }
    }

    private fun showRoleDialog(p: Profile) {
        val roles = listOf("student", "teacher", "supervisor")
        styledDialog()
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
        styledDialog()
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
                styledDialog()
                    .setTitle("Activity — ${p.fullName.ifBlank { p.email }}")
                    .setMessage("Role: ${p.role}\nStatus: ${p.approvalStatus}\n\nLessons read: $progCount\nQuiz attempts: ${attemptArr.length()}\nAverage quiz score: $avg%")
                    .setPositiveButton("Close", null)
                    .show()
            }
        })
    }
}
