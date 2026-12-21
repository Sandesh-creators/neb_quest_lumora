package com.lumora.learning.teacher

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.QuestionItemRemote
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository
import org.json.JSONArray
import org.json.JSONObject

class TeacherQuestionsActivity : TeacherBaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private var selectedSubject: Subject? = null
    private var questions: List<QuestionItemRemote> = emptyList()
    private var usingBundled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Question Bank", "Create, edit, delete & preview questions")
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
                    contentContainer().addView(UiKit.emptyText(this, "No subjects assigned yet. A supervisor assigns subjects to approved teachers."))
                    return@runOnUiThread
                }
                if (selectedSubject == null) selectedSubject = list.first()
                buildScreen()
                reloadQuestions()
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
                    reloadQuestions()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        c.addView(spinner)
        val addBtn = UiKit.primaryButton(this, "+ New Question")
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.topMargin = UiKit.dp(this, 8); lp.bottomMargin = UiKit.dp(this, 10)
        addBtn.layoutParams = lp
        addBtn.setOnClickListener { showQuestionDialog() }
        c.addView(addBtn)
        c.addView(UiKit.space(this, 4))
    }

    private fun reloadQuestions() {
        val subject = selectedSubject ?: return
        runAsync({
            var list: List<QuestionItemRemote> = emptyList()
            var bundled = false
            if (TeacherData.isRemoteReady(this) && !subject.id.startsWith("local-")) {
                val res = SupabaseRepository.fetchQuestionsForSubject(subject.id)
                if (res.isSuccess) list = res.getOrNull().orEmpty()
            }
            if (list.isEmpty()) {
                val local = OfflineStore.questions(this, subject)
                list = local.map { q ->
                    QuestionItemRemote(
                        q.id, subject.id, q.badge, q.mode, q.prompt, q.formula, q.hint,
                        q.steps.map { com.lumora.learning.data.supabase.QuestionStepRemote(it.title, it.detail) },
                        q.options.map { com.lumora.learning.data.supabase.QuestionOptionRemote(it.label, it.correct, it.rationale) }
                    )
                }
                bundled = true
            } else bundled = false
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                questions = list
                usingBundled = bundled
                renderQuestions()
            }
        })
    }

    private fun renderQuestions() {
        val c = contentContainer()
        // keep first 3 children (label, spinner, add button) — simpler rebuild screen
        buildScreen()
        if (usingBundled) {
            c.addView(UiKit.text(this, "Showing cached/bundled questions for ${selectedSubject?.name}. Connect to Supabase to create, edit or delete.", 11f, false, resources.getColor(R.color.accent_warning, theme)))
            c.addView(UiKit.space(this, 6))
        }
        if (questions.isEmpty()) {
            c.addView(UiKit.emptyText(this, "No questions in this subject's bank yet."))
            return
        }
        questions.forEach { q ->
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, q.prompt, 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            val modeText = listOf(q.mode, q.badge).filter { it.isNotBlank() }.joinToString(" · ")
            if (modeText.isNotBlank()) card.addView(UiKit.text(this, modeText, 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
            if (!q.formula.isNullOrBlank()) card.addView(UiKit.text(this, "Formula: ${q.formula}", 12f, false, resources.getColor(R.color.accent_secondary, theme)))
            val optsText = q.options.joinToString(" | ") { (if (it.correct) "✓ " else "") + it.label }
            card.addView(UiKit.text(this, "Options: $optsText", 12f, false, resources.getColor(R.color.text_secondary_light, theme)))
            card.addView(UiKit.space(this, 6))
            val row = UiKit.row(this)
            val preview = UiKit.smallButton(this, "Preview", false)
            preview.setOnClickListener { showPreview(q) }
            row.addView(preview)
            val del = UiKit.smallButton(this, "Delete", false)
            del.setOnClickListener { confirmDelete(q) }
            row.addView(del)
            card.addView(row)
            c.addView(card)
        }
    }

    private fun showPreview(q: QuestionItemRemote) {
        val body = buildString {
            appendLine(q.prompt); appendLine()
            if (!q.formula.isNullOrBlank()) { appendLine("Formula: ${q.formula}"); appendLine() }
            if (!q.hint.isNullOrBlank()) { appendLine("Hint: ${q.hint}"); appendLine() }
            q.steps.forEach { appendLine("${it.title}: ${it.detail}") }
            if (q.steps.isNotEmpty()) appendLine()
            q.options.forEachIndexed { i, o ->
                appendLine("${'A' + i}. ${o.label} ${if (o.correct) "✓ CORRECT" else ""}")
                if (o.rationale.isNotBlank()) appendLine("   ${o.rationale}")
            }
        }
        AlertDialog.Builder(this)
            .setTitle("Question Preview")
            .setMessage(body)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun confirmDelete(q: QuestionItemRemote) {
        if (!TeacherData.isRemoteReady(this) || usingBundled) { toast("Connect to Supabase to delete synced questions"); return }
        AlertDialog.Builder(this)
            .setTitle("Delete question?")
            .setMessage("This removes the question from the subject bank.")
            .setPositiveButton("Delete") { _, _ ->
                runAsync({
                    val r = SupabaseClient.deleteWhere("questions", "id=eq.${q.id}", PreferencesManager.getAccessToken() ?: "")
                    runOnUiThread {
                        toast(if (r.ok) "Question deleted" else "Delete failed")
                        reloadQuestions()
                    }
                })
            }
            .setNegativeButton("Cancel", null).show()
    }

    private fun showQuestionDialog() {
        val subject = selectedSubject ?: return
        if (!TeacherData.isRemoteReady(this) || subject.id.startsWith("local-")) {
            toast("Connect to Supabase and use a synced subject to add questions")
            return
        }
        val dialogView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@TeacherQuestionsActivity, 20), UiKit.dp(this@TeacherQuestionsActivity, 8), UiKit.dp(this@TeacherQuestionsActivity, 20), 0)
        }
        fun edit(hint: String, multiline: Boolean = false) = EditText(this).apply {
            this.hint = hint
            if (multiline) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minHeight = UiKit.dp(this@TeacherQuestionsActivity, 48)
        }
        val etPrompt = edit("Question prompt", true)
        val etFormula = edit("Formula / key expression (optional)")
        val etHint = edit("Hint (optional)")
        val etBadge = edit("Chapter tag / badge (e.g., Cell · Cell Structure)")
        val spDifficulty = Spinner(this).apply {
            adapter = ArrayAdapter(this@TeacherQuestionsActivity, android.R.layout.simple_spinner_dropdown_item, listOf("beginner", "intermediate", "advanced"))
        }
        val spType = Spinner(this).apply {
            adapter = ArrayAdapter(this@TeacherQuestionsActivity, android.R.layout.simple_spinner_dropdown_item, listOf("MCQ", "True/False"))
        }
        val etA = edit("Option A")
        val etB = edit("Option B")
        val etC = edit("Option C")
        val etD = edit("Option D")
        val spCorrect = Spinner(this).apply {
            adapter = ArrayAdapter(this@TeacherQuestionsActivity, android.R.layout.simple_spinner_dropdown_item, listOf("A (or True for T/F)", "B (or False for T/F)", "C", "D"))
        }
        val etRationale = edit("Rationale / explanation for correct answer", true)
        val etSteps = edit("Step-by-step rationale (one per line: Title: detail)", true)
        val cbActive = CheckBox(this).apply { text = "Active in bank"; isChecked = true }

        listOf(etPrompt, etFormula, etHint, etBadge, spDifficulty, spType, etA, etB, etC, etD, spCorrect, etRationale, etSteps, cbActive).forEach { dialogView.addView(it) }

        AlertDialog.Builder(this)
            .setTitle("New Question")
            .setView(ScrollView(this).apply { addView(dialogView) })
            .setPositiveButton("Save") { _, _ ->
                val prompt = etPrompt.text.toString().trim()
                if (prompt.isBlank()) { toast("Prompt is required"); return@setPositiveButton }
                val type = spType.selectedItem.toString()
                val labels = listOf(
                    etA.text.toString().trim(), etB.text.toString().trim(),
                    etC.text.toString().trim(), etD.text.toString().trim()
                )
                val correctIdx = spCorrect.selectedItemPosition
                val rationale = etRationale.text.toString().trim()
                val options = JSONArray()
                if (type == "True/False") {
                    val trueCorrect = correctIdx == 0
                    options.put(JSONObject().apply { put("label", "True"); put("correct", trueCorrect); put("rationale", if (trueCorrect) rationale else "") })
                    options.put(JSONObject().apply { put("label", "False"); put("correct", !trueCorrect); put("rationale", if (!trueCorrect) rationale else "") })
                } else {
                    if (labels.any { it.isBlank() }) { toast("Fill in all four options"); return@setPositiveButton }
                    labels.forEachIndexed { i, label ->
                        options.put(JSONObject().apply {
                            put("label", label); put("correct", i == correctIdx)
                            put("rationale", if (i == correctIdx) rationale else "")
                        })
                    }
                }
                val steps = JSONArray()
                etSteps.text.toString().lines().map { it.trim() }.filter { it.isNotBlank() }.forEach { line ->
                    val title = line.substringBefore(":").trim()
                    val detail = if (line.contains(":")) line.substringAfter(":").trim() else line
                    steps.put(JSONObject().apply { put("title", title); put("detail", detail) })
                }
                val payload = JSONObject().apply {
                    put("subject_id", subject.id)
                    put("lesson_id", JSONObject.NULL)
                    put("badge", etBadge.text.toString().trim().ifBlank { subject.name })
                    put("mode", type)
                    put("prompt", prompt)
                    put("formula", etFormula.text.toString().trim())
                    put("hint", etHint.text.toString().trim())
                    put("steps", steps)
                    put("options", options)
                    put("difficulty", spDifficulty.selectedItem.toString())
                    put("is_active", cbActive.isChecked)
                }
                runAsync({
                    val res = SupabaseRepository.createQuestion(payload)
                    runOnUiThread {
                        toast(if (res.isSuccess) "Question saved" else "Save failed: ${res.exceptionOrNull()?.message ?: "unknown error"}")
                        if (res.isSuccess) reloadQuestions()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
