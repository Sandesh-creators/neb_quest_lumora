package com.lumora.learning.supervisor

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.R
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Profile
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseRepository

class SupervisorSubjectsActivity : SupervisorBaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private var approvedTeachers: List<Profile> = emptyList()
    private var teacherSubjectPairs: List<Pair<String, String>> = emptyList()
    private var query = ""
    private var statusFilter = "all"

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
            c.addView(UiKit.emptyState(
                this, R.drawable.ic_cloud_off, "Connect to Supabase",
                "Manage subjects and teacher assignments when you're online."
            ))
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

        // Search field
        val search = EditText(this).apply {
            hint = "Search subjects…"
            setText(query)
            setSingleLine(true)
            setBackgroundResource(R.drawable.bg_input)
            setPadding(UiKit.dp(this@SupervisorSubjectsActivity, 14), UiKit.dp(this@SupervisorSubjectsActivity, 12), UiKit.dp(this@SupervisorSubjectsActivity, 14), UiKit.dp(this@SupervisorSubjectsActivity, 12))
            minHeight = UiKit.dp(this@SupervisorSubjectsActivity, 48)
            setTextColor(UiKit.ink(this@SupervisorSubjectsActivity))
            setHintTextColor(UiKit.inkSecondary(this@SupervisorSubjectsActivity))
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

        // Status chips
        val filters = listOf("all" to "All", "active" to "Active", "archived" to "Archived")
        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        filters.forEachIndexed { index, (key, label) ->
            val chip = TextView(this).apply {
                text = label
                textSize = 13f
                gravity = Gravity.CENTER
                minHeight = UiKit.dp(this@SupervisorSubjectsActivity, 44)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = if (index < filters.lastIndex) UiKit.dp(this@SupervisorSubjectsActivity, 6) else 0
                }
                setOnClickListener {
                    if (statusFilter != key) { statusFilter = key; LumoraMotion.pop(this, 1.05f); render() }
                }
                try { typeface = androidx.core.content.res.ResourcesCompat.getFont(this@SupervisorSubjectsActivity, R.font.lexend_semibold) } catch (_: Exception) {}
            }
            val selected = statusFilter == key
            chip.setTextColor(if (selected) UiKit.onPrimary(this) else UiKit.ink(this))
            chip.setBackgroundResource(if (selected) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
            chipRow.addView(chip)
        }
        c.addView(chipRow)
        c.addView(UiKit.space(this, 10))
        c.addView(UiKit.text(this, "Manage subjects", 17f, true, UiKit.ink(this)))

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
        val filtered = subjects.filter { s ->
            val matchesQuery = query.isBlank() || s.name.contains(query, true) || s.slug.contains(query, true)
            val matchesStatus = when (statusFilter) {
                "active" -> s.isActive
                "archived" -> !s.isActive
                else -> true
            }
            matchesQuery && matchesStatus
        }
        if (filtered.isEmpty()) {
            container.addView(UiKit.emptyState(
                this, R.drawable.ic_subjects,
                if (subjects.isEmpty()) "No subjects yet" else "No matches",
                if (subjects.isEmpty()) "Create Physics, Mathematics, Chemistry, Biology or any new subject." else "Try a different search or status filter."
            ))
            return
        }
        filtered.forEachIndexed { index, s ->
            val card = UiKit.card(this)
            val titleRow = UiKit.row(this)
            titleRow.gravity = Gravity.CENTER_VERTICAL
            val color = try { Color.parseColor(s.colorHex) } catch (_: Exception) { UiKit.primary(this) }
            val swatch = View(this).apply {
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@SupervisorSubjectsActivity, 10).toFloat()
                    setColor(color)
                }
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@SupervisorSubjectsActivity, 32), UiKit.dp(this@SupervisorSubjectsActivity, 32))
            }
            titleRow.addView(swatch)
            val titleCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = UiKit.dp(this@SupervisorSubjectsActivity, 12)
                }
            }
            titleCol.addView(UiKit.text(this, s.name, 16f, true, UiKit.ink(this)))
            titleCol.addView(UiKit.text(this, "slug: ${s.slug} · ${s.colorHex}", 11f, false, UiKit.inkSecondary(this)))
            titleRow.addView(titleCol)
            titleRow.addView(UiKit.chip(
                this,
                if (s.isActive) "Active" else "Archived",
                if (s.isActive) UiKit.primaryContainer(this) else UiKit.tonal(this),
                if (s.isActive) UiKit.success(this) else UiKit.warning(this)
            ))
            card.addView(titleRow)
            if (s.description.isNotBlank()) {
                card.addView(UiKit.text(this, s.description, 12f, false, UiKit.inkSecondary(this)).apply {
                    setPadding(0, UiKit.dp(this@SupervisorSubjectsActivity, 8), 0, 0)
                })
            }
            val assignedTeachers = teacherSubjectPairs.filter { it.second == s.id }.map { it.first }
            val assignedNames = assignedTeachers.mapNotNull { tid -> approvedTeachers.firstOrNull { it.id == tid }?.fullName }
            card.addView(UiKit.text(
                this,
                "Assigned teachers: ${assignedNames.joinToString(", ").ifBlank { "None" }}",
                12f, false, UiKit.inkSecondary(this)
            ).apply { setPadding(0, UiKit.dp(this@SupervisorSubjectsActivity, 8), 0, 0) })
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
            container.addView(card)
            LumoraMotion.entranceView(card, index)
        }
    }

    private fun showSubjectDialog(existing: Subject?) {
        if (!remoteReady()) { toast("Connect to Supabase first"); return }
        val swatches = listOf("#7C3AED", "#2563EB", "#DC2626", "#059669", "#D97706", "#0D9488", "#5B6AF0", "#DB2777")
        var selectedColor = existing?.colorHex?.takeIf { it.startsWith("#") } ?: swatches[0]
        val view = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@SupervisorSubjectsActivity, 20), UiKit.dp(this@SupervisorSubjectsActivity, 8), UiKit.dp(this@SupervisorSubjectsActivity, 20), 0)
        }
        fun edit(hint: String, initial: String = "", multiline: Boolean = false) = EditText(this).apply {
            this.hint = hint; setText(initial)
            setBackgroundResource(R.drawable.bg_input)
            setPadding(UiKit.dp(this@SupervisorSubjectsActivity, 12), UiKit.dp(this@SupervisorSubjectsActivity, 10), UiKit.dp(this@SupervisorSubjectsActivity, 12), UiKit.dp(this@SupervisorSubjectsActivity, 10))
            if (multiline) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minHeight = UiKit.dp(this@SupervisorSubjectsActivity, 48)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiKit.dp(this@SupervisorSubjectsActivity, 8)
            }
        }
        val etName = edit("Subject name (e.g., Biology)", existing?.name ?: "")
        val etSlug = edit("Slug (e.g., biology)", existing?.slug ?: "")
        val etDesc = edit("Description (chapter overview)", existing?.description ?: "", true)
        view.addView(etName)
        view.addView(etSlug)
        view.addView(etDesc)

        view.addView(UiKit.text(this, "Subject colour", 13f, true, UiKit.inkSecondary(this)).apply {
            setPadding(0, UiKit.dp(this@SupervisorSubjectsActivity, 4), 0, UiKit.dp(this@SupervisorSubjectsActivity, 8))
        })
        val swatchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiKit.dp(this@SupervisorSubjectsActivity, 8)
            }
        }
        val swatchViews = mutableListOf<View>()
        fun refreshSwatches() {
            swatchViews.forEachIndexed { i, v ->
                val c = try { Color.parseColor(swatches[i]) } catch (_: Exception) { UiKit.primary(this) }
                val selected = swatches[i].equals(selectedColor, true)
                v.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(c)
                    if (selected) setStroke(UiKit.dp(this@SupervisorSubjectsActivity, 3), UiKit.ink(this@SupervisorSubjectsActivity))
                }
                v.scaleX = if (selected) 1.15f else 1f
                v.scaleY = if (selected) 1.15f else 1f
            }
        }
        swatches.forEach { hex ->
            val c = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, UiKit.dp(this@SupervisorSubjectsActivity, 32), 1f).apply {
                    marginEnd = UiKit.dp(this@SupervisorSubjectsActivity, 6)
                }
                isClickable = true
                isFocusable = true
                contentDescription = "Colour $hex"
                setOnClickListener {
                    selectedColor = hex
                    refreshSwatches()
                    LumoraMotion.pop(this, 1.08f)
                }
            }
            swatchViews.add(c)
            swatchRow.addView(c)
        }
        refreshSwatches()
        view.addView(swatchRow)

        val cbActive = CheckBox(this).apply { text = "Active (visible to students)"; isChecked = existing?.isActive ?: true }
        view.addView(cbActive)
        styledDialog()
            .setTitle(if (existing == null) "New Subject" else "Edit Subject")
            .setView(ScrollView(this).apply { addView(view) })
            .setPositiveButton("Save") { _, _ ->
                val name = etName.text.toString().trim()
                val slug = etSlug.text.toString().trim().lowercase()
                if (name.isBlank() || slug.isBlank()) { toast("Name and slug are required"); return@setPositiveButton }
                val subject = Subject(
                    id = existing?.id ?: "",
                    slug = slug, name = name,
                    colorHex = selectedColor,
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
        styledDialog()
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
