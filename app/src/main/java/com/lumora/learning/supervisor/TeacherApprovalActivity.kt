package com.lumora.learning.supervisor

import android.animation.ValueAnimator
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.google.android.material.snackbar.Snackbar
import com.lumora.learning.R
import com.lumora.learning.common.LumoraMotion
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
    private var loading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Teacher Applications", "Approve, reject, suspend & assign subjects")
        loadData()
    }

    private fun loadData() {
        val c = contentContainer()
        c.removeAllViews()
        if (!SupabaseRepository.isConfigured() || !OfflineStore.isOnline(this)) {
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_cloud_off, "Connect to Supabase",
                "Teacher applications sync from Supabase. Check your connection and try again."
            ))
            return
        }
        loading = true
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
                loading = false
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

        // Status filter chips
        val statuses = listOf("pending" to "Pending", "approved" to "Approved", "rejected" to "Rejected", "suspended" to "Suspended")
        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        statuses.forEachIndexed { index, (key, label) ->
            val chip = TextView(this).apply {
                text = label
                textSize = 12f
                gravity = Gravity.CENTER
                minHeight = UiKit.dp(this@TeacherApprovalActivity, 44)
                setPadding(UiKit.dp(this@TeacherApprovalActivity, 10), UiKit.dp(this@TeacherApprovalActivity, 8), UiKit.dp(this@TeacherApprovalActivity, 10), UiKit.dp(this@TeacherApprovalActivity, 8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = if (index < statuses.lastIndex) UiKit.dp(this@TeacherApprovalActivity, 6) else 0
                }
                setOnClickListener {
                    if (filter != key) { filter = key; LumoraMotion.pop(this, 1.05f); loadData() }
                }
            }
            val selected = filter == key
            chip.setTextColor(if (selected) UiKit.onPrimary(this) else UiKit.ink(this))
            chip.setBackgroundResource(if (selected) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
            try { chip.typeface = androidx.core.content.res.ResourcesCompat.getFont(this, R.font.lexend_semibold) } catch (_: Exception) {}
            chipRow.addView(chip)
        }
        c.addView(chipRow)
        c.addView(UiKit.space(this, 12))

        if (filter == "pending" && teachers.isNotEmpty()) {
            val queue = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@TeacherApprovalActivity, 16).toFloat()
                    setColor(UiKit.primaryContainer(this@TeacherApprovalActivity))
                }
                setPadding(UiKit.dp(this@TeacherApprovalActivity, 14), UiKit.dp(this@TeacherApprovalActivity, 12), UiKit.dp(this@TeacherApprovalActivity, 14), UiKit.dp(this@TeacherApprovalActivity, 12))
            }
            val icon = UiKit.icon(this, R.drawable.ic_clock, 20, UiKit.accent(this))
            queue.addView(icon)
            queue.addView(UiKit.text(this, "Pending queue: ${teachers.size} application(s)", 14f, true, UiKit.ink(this)).apply {
                setPadding(UiKit.dp(this@TeacherApprovalActivity, 8), 0, 0, 0)
            })
            c.addView(queue)
            c.addView(UiKit.space(this, 10))
            if (!isReducedMotion()) LumoraMotion.pulse(icon, 0.45f, 1f, 900L)
        }
        if (teachers.isEmpty()) {
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_check, "Queue clear",
                "No $filter teacher applications right now."
            ))
            return
        }
        teachers.forEachIndexed { index, t ->
            val card = buildTeacherCard(t)
            c.addView(card)
            LumoraMotion.entranceView(card, index)
        }
    }

    private fun buildTeacherCard(t: Profile): LinearLayout {
        val card = UiKit.card(this)
        val top = UiKit.row(this)
        top.gravity = Gravity.CENTER_VERTICAL
        val avatar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(UiKit.primaryContainer(this@TeacherApprovalActivity))
            }
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@TeacherApprovalActivity, 42), UiKit.dp(this@TeacherApprovalActivity, 42))
        }
        avatar.addView(UiKit.text(this, (t.fullName.ifBlank { t.email }).take(1).uppercase(), 17f, true, UiKit.onPrimaryContainer(this)).apply {
            gravity = Gravity.CENTER
        })
        top.addView(avatar)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = UiKit.dp(this@TeacherApprovalActivity, 12)
            }
        }
        col.addView(UiKit.text(this, t.fullName.ifBlank { "(No name provided)" }, 16f, true, UiKit.ink(this)))
        col.addView(UiKit.text(this, t.email, 12f, false, UiKit.inkSecondary(this)))
        top.addView(col)
        val statusColor = when (t.approvalStatus) {
            "approved" -> UiKit.success(this)
            "pending" -> UiKit.warning(this)
            else -> UiKit.danger(this)
        }
        top.addView(UiKit.chip(this, t.approvalStatus.replaceFirstChar { it.uppercase() }, UiKit.tonal(this), statusColor))
        card.addView(top)

        if (t.qualifications.isNotBlank()) {
            card.addView(UiKit.text(this, "Qualifications / notes: ${t.qualifications}", 12f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@TeacherApprovalActivity, 8), 0, 0)
            })
        }
        if (t.rejectionReason.isNotBlank()) {
            card.addView(UiKit.text(this, "Reason: ${t.rejectionReason}", 12f, true, UiKit.warning(this)).apply {
                setPadding(0, UiKit.dp(this@TeacherApprovalActivity, 6), 0, 0)
            })
        }
        val reqNames = t.requestedSubjects.mapNotNull { id -> subjects.firstOrNull { it.id == id }?.name }
        if (reqNames.isNotEmpty()) {
            val reqRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, UiKit.dp(this@TeacherApprovalActivity, 8), 0, 0)
            }
            reqNames.take(2).forEachIndexed { i, name ->
                val c = UiKit.subjectColor(this, name)
                reqRow.addView(UiKit.chip(this, name, UiKit.subjectTint(this, name), c).apply {
                    if (i > 0) {
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                            marginStart = UiKit.dp(this@TeacherApprovalActivity, 6)
                        }
                    }
                })
            }
            if (reqNames.size > 2) {
                reqRow.addView(UiKit.text(this, " +${reqNames.size - 2}", 11f, false, UiKit.inkSecondary(this)))
            }
            card.addView(reqRow)
        }
        val assignedNames = assignedMap[t.id].orEmpty().mapNotNull { id -> subjects.firstOrNull { it.id == id }?.name }
        if (assignedNames.isNotEmpty()) {
            card.addView(UiKit.text(this, "Assigned: ${assignedNames.joinToString(", ")}", 12f, true, UiKit.success(this)).apply {
                setPadding(0, UiKit.dp(this@TeacherApprovalActivity, 8), 0, 0)
            })
        }
        card.addView(UiKit.space(this, 8))

        when (t.approvalStatus) {
            "pending" -> {
                val row = UiKit.row(this)
                val approve = UiKit.smallButton(this, "✓ Approve", true)
                approve.setOnClickListener { showApproveDialog(t) }
                row.addView(approve)
                val reject = UiKit.smallButton(this, "✕ Reject", false)
                reject.setOnClickListener { showRejectDialog(t, card) }
                row.addView(reject)
                card.addView(row)
            }
            "approved" -> {
                val row = UiKit.row(this)
                val manage = UiKit.smallButton(this, "Manage Subjects", true)
                manage.setOnClickListener { showApproveDialog(t, isManage = true) }
                row.addView(manage)
                val suspend = UiKit.smallButton(this, "Suspend", false)
                suspend.setOnClickListener { showSuspendDialog(t, card) }
                row.addView(suspend)
                val revoke = UiKit.smallButton(this, "Revoke", false)
                revoke.setOnClickListener { showRejectDialog(t, card) }
                row.addView(revoke)
                card.addView(row)
            }
            "rejected", "suspended" -> {
                val row = UiKit.row(this)
                val approve = UiKit.smallButton(this, "Approve & Assign", true)
                approve.setOnClickListener { showApproveDialog(t) }
                row.addView(approve)
                val reject = UiKit.smallButton(this, "Reject", false)
                reject.setOnClickListener { showRejectDialog(t, card) }
                row.addView(reject)
                card.addView(row)
            }
        }
        return card
    }

    /** Slide-away + collapse animation before removing a resolved queue card. */
    private fun collapseAway(card: View, onDone: () -> Unit) {
        if (isReducedMotion()) { onDone(); return }
        val startHeight = card.height.takeIf { it > 0 } ?: (card.layoutParams.height.takeIf { it > 0 } ?: UiKit.dp(this, 200))
        card.animate()
            .translationX(UiKit.dp(this, 60).toFloat())
            .alpha(0f)
            .setDuration(LumoraMotion.STANDARD)
            .setInterpolator(LumoraMotion.exit())
            .withEndAction {
                val lp = card.layoutParams as? LinearLayout.LayoutParams ?: LinearLayout.LayoutParams(card.layoutParams.width, card.layoutParams.height)
                val anim = ValueAnimator.ofInt(startHeight, 0)
                anim.duration = LumoraMotion.MICRO
                anim.addUpdateListener { a ->
                    val h = a.animatedValue as Int
                    lp.height = h
                    lp.bottomMargin = (UiKit.dp(this, 12) * (h.toFloat() / startHeight.coerceAtLeast(1))).toInt()
                    card.layoutParams = lp
                    card.alpha = 1f
                }
                anim.addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        (card.parent as? android.view.ViewGroup)?.removeView(card)
                        onDone()
                    }
                })
                anim.start()
            }
            .start()
    }

    private fun showUndoSnackbar(message: String, undo: () -> Unit) {
        val root = findViewById<View>(android.R.id.content)
        Snackbar.make(root, message, Snackbar.LENGTH_LONG)
            .setAction("Undo") {
                runAsync({
                    undo()
                    runOnUiThread { if (!isFinishing && !isDestroyed) loadData() }
                })
            }
            .setActionTextColor(UiKit.primary(this))
            .show()
    }

    private fun showApproveDialog(t: Profile, isManage: Boolean = false) {
        if (subjects.isEmpty()) { toast("Create subjects first in Subjects & Assignments"); return }
        val names = subjects.map { it.name }.toTypedArray()
        val currentlyAssigned = assignedMap[t.id].orEmpty().toSet()
        val preselected = if (isManage) currentlyAssigned else (currentlyAssigned + t.requestedSubjects).filter { it in subjects.map { s -> s.id } }.toSet()
        val checked = BooleanArray(subjects.size) { subjects[it].id in preselected }
        styledDialog()
            .setTitle(if (isManage) "Manage subjects for ${t.fullName}" else "Approve ${t.fullName} & assign subjects")
            .setMultiChoiceItems(names, checked) { _, which, isChecked -> checked[which] = isChecked }
            .setPositiveButton(if (isManage) "Save Assignments" else "Approve") { _, _ ->
                val selectedIds = subjects.indices.filter { checked[it] }.map { subjects[it].id }.toSet()
                val previousStatus = t.approvalStatus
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
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        if (ok) {
                            filter = "approved"
                            loadData()
                            val msg = if (isManage) "Assignments saved for ${t.fullName.ifBlank { t.email }}" else "${t.fullName.ifBlank { t.email }} approved"
                            showUndoSnackbar(msg) {
                                if (!isManage) {
                                    SupabaseRepository.setTeacherApproval(t.id, previousStatus, "")
                                    for (sid in selectedIds - currentlyAssigned) SupabaseRepository.removeTeacherSubject(t.id, sid)
                                    for (sid in currentlyAssigned - selectedIds) SupabaseRepository.assignTeacherSubject(t.id, sid)
                                } else {
                                    for (sid in selectedIds - currentlyAssigned) SupabaseRepository.removeTeacherSubject(t.id, sid)
                                    for (sid in currentlyAssigned - selectedIds) SupabaseRepository.assignTeacherSubject(t.id, sid)
                                }
                            }
                        } else {
                            toast("Failed: $err")
                            loadData()
                        }
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showRejectDialog(t: Profile, card: View) {
        val input = EditText(this).apply {
            hint = "Rejection reason (optional)"
            minHeight = UiKit.dp(this@TeacherApprovalActivity, 48)
        }
        val wrap = FrameLayout(this).apply {
            setPadding(UiKit.dp(this@TeacherApprovalActivity, 20), UiKit.dp(this@TeacherApprovalActivity, 8), UiKit.dp(this@TeacherApprovalActivity, 20), 0)
            addView(input)
        }
        val previous = t.approvalStatus
        styledDialog()
            .setTitle("Reject ${t.fullName}")
            .setView(wrap)
            .setPositiveButton("Reject") { _, _ ->
                val reason = input.text.toString().trim()
                runAsync({
                    val res = SupabaseRepository.setTeacherApproval(t.id, "rejected", reason)
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        if (res.isSuccess) {
                            collapseAway(card) {
                                if (card.parent == null) {
                                    teachers = teachers.filter { it.id != t.id }
                                    render()
                                }
                            }
                            showUndoSnackbar("${t.fullName.ifBlank { t.email }} rejected") {
                                SupabaseRepository.setTeacherApproval(t.id, previous, "")
                            }
                        } else {
                            toast("Failed: ${res.exceptionOrNull()?.message}")
                        }
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showSuspendDialog(t: Profile, card: View) {
        val input = EditText(this).apply { hint = "Suspension reason (optional)"; minHeight = UiKit.dp(this@TeacherApprovalActivity, 48) }
        val wrap = FrameLayout(this).apply {
            setPadding(UiKit.dp(this@TeacherApprovalActivity, 20), UiKit.dp(this@TeacherApprovalActivity, 8), UiKit.dp(this@TeacherApprovalActivity, 20), 0)
            addView(input)
        }
        val previous = t.approvalStatus
        styledDialog()
            .setTitle("Suspend ${t.fullName}")
            .setView(wrap)
            .setPositiveButton("Suspend") { _, _ ->
                val reason = input.text.toString().trim()
                runAsync({
                    val res = SupabaseRepository.setTeacherApproval(t.id, "suspended", reason)
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        if (res.isSuccess) {
                            collapseAway(card) {
                                if (card.parent == null) {
                                    teachers = teachers.filter { it.id != t.id }
                                    render()
                                }
                            }
                            showUndoSnackbar("${t.fullName.ifBlank { t.email }} suspended") {
                                SupabaseRepository.setTeacherApproval(t.id, previous, "")
                            }
                        } else {
                            toast("Failed: ${res.exceptionOrNull()?.message}")
                        }
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
