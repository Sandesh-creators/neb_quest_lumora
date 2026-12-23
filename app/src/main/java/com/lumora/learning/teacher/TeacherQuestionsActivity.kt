package com.lumora.learning.teacher

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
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
    private var listContainer: LinearLayout? = null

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
                    contentContainer().addView(UiKit.emptyState(
                        this, R.drawable.ic_quiz, "No assigned subjects",
                        "A supervisor assigns subjects to approved teachers before you can build question banks."
                    ))
                    return@runOnUiThread
                }
                if (selectedSubject == null) selectedSubject = list.first()
                renderScreen()
                reloadQuestions()
            }
        })
    }

    private fun renderScreen() {
        val c = contentContainer()
        c.removeAllViews()
        c.addView(UiKit.minorLabel(this, "QUESTION BANK FOR"))

        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        subjects.forEach { s ->
            val selected = s.id == selectedSubject?.id
            val color = UiKit.subjectColor(this, s.name)
            val tint = UiKit.subjectTint(this, s.name)
            val chip = TextView(this).apply {
                text = s.name
                textSize = 13f
                gravity = Gravity.CENTER
                minHeight = UiKit.dp(this@TeacherQuestionsActivity, 44)
                setPadding(UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 8), UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 8))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = UiKit.dp(this@TeacherQuestionsActivity, 6)
                }
                setTextColor(if (selected) UiKit.onPrimary(this@TeacherQuestionsActivity) else color)
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@TeacherQuestionsActivity, 22).toFloat()
                    setColor(if (selected) UiKit.primary(this@TeacherQuestionsActivity) else tint)
                }
                setOnClickListener {
                    if (selectedSubject?.id != s.id) {
                        selectedSubject = s
                        LumoraMotion.pop(this, 1.05f)
                        renderScreen()
                        reloadQuestions()
                    }
                }
                try { typeface = androidx.core.content.res.ResourcesCompat.getFont(this@TeacherQuestionsActivity, R.font.lexend_semibold) } catch (_: Exception) {}
            }
            chipRow.addView(chip)
        }
        c.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chipRow)
        })
        c.addView(UiKit.space(this, 12))

        val addBtn = UiKit.primaryButton(this, "+ New Question")
        LumoraMotion.bindPressScale(addBtn)
        addBtn.setOnClickListener { showQuestionDialog() }
        c.addView(addBtn)
        c.addView(UiKit.space(this, 14))

        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        listContainer = list
        c.addView(list)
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
        if (listContainer == null) renderScreen()
        val container = listContainer ?: return
        container.removeAllViews()

        container.addView(UiKit.row(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(UiKit.text(this@TeacherQuestionsActivity, "${questions.size} question(s)", 16f, true, UiKit.ink(this@TeacherQuestionsActivity)).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            if (usingBundled) {
                addView(UiKit.chip(this@TeacherQuestionsActivity, "Cached", UiKit.tonal(this@TeacherQuestionsActivity), UiKit.warning(this@TeacherQuestionsActivity)))
            }
        })
        container.addView(UiKit.space(this, 8))

        if (usingBundled) {
            val note = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@TeacherQuestionsActivity, 14).toFloat()
                    setColor(UiKit.primaryContainer(this@TeacherQuestionsActivity))
                }
                setPadding(UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10), UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10))
            }
            note.addView(UiKit.icon(this, R.drawable.ic_info, 18, UiKit.warning(this)))
            note.addView(UiKit.text(
                this, "Showing bundled questions for ${selectedSubject?.name}. Connect to Supabase to create, edit or delete.",
                12f, false, UiKit.ink(this)
            ).apply { setPadding(UiKit.dp(this@TeacherQuestionsActivity, 8), 0, 0, 0) })
            container.addView(note)
            container.addView(UiKit.space(this, 10))
        }

        if (questions.isEmpty()) {
            container.addView(UiKit.emptyState(
                this, R.drawable.ic_quiz, "No questions yet",
                "Add your first question to ${selectedSubject?.name} so students can take knowledge checks."
            ))
            return
        }
        questions.forEachIndexed { index, q ->
            val card = UiKit.card(this)
            val top = UiKit.row(this)
            top.gravity = Gravity.CENTER_VERTICAL
            val modeText = listOf(q.mode, q.badge).filter { it.isNotBlank() }.joinToString(" · ")
            if (modeText.isNotBlank()) {
                top.addView(UiKit.chip(this, modeText, UiKit.primaryContainer(this), UiKit.primary(this)))
            }
            card.addView(top)
            card.addView(UiKit.text(this, q.prompt, 15f, true, UiKit.ink(this)).apply {
                setPadding(0, UiKit.dp(this@TeacherQuestionsActivity, 8), 0, 0)
            })
            if (!q.formula.isNullOrBlank()) {
                card.addView(UiKit.text(this, q.formula, 13f, false, UiKit.subjectColor(this, selectedSubject?.name ?: ""))
                    .apply {
                        background = GradientDrawable().apply {
                            cornerRadius = UiKit.dp(this@TeacherQuestionsActivity, 10).toFloat()
                            setColor(UiKit.subjectTint(this@TeacherQuestionsActivity, selectedSubject?.name ?: ""))
                        }
                        setPadding(UiKit.dp(this@TeacherQuestionsActivity, 10), UiKit.dp(this@TeacherQuestionsActivity, 8), UiKit.dp(this@TeacherQuestionsActivity, 10), UiKit.dp(this@TeacherQuestionsActivity, 8))
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                            topMargin = UiKit.dp(this@TeacherQuestionsActivity, 8)
                        }
                    })
            }
            if (q.options.isNotEmpty()) {
                val optsCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(0, UiKit.dp(this@TeacherQuestionsActivity, 8), 0, 0)
                }
                q.options.forEachIndexed { i, o ->
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, UiKit.dp(this@TeacherQuestionsActivity, 3), 0, UiKit.dp(this@TeacherQuestionsActivity, 3))
                    }
                    row.addView(UiKit.icon(
                        this,
                        if (o.correct) R.drawable.ic_check else R.drawable.ic_close,
                        16,
                        if (o.correct) UiKit.success(this) else UiKit.inkSecondary(this)
                    ))
                    row.addView(UiKit.text(
                        this, "${'A' + i}. ${o.label}", 13f, o.correct,
                        if (o.correct) UiKit.ink(this) else UiKit.inkSecondary(this)
                    ).apply { setPadding(UiKit.dp(this@TeacherQuestionsActivity, 6), 0, 0, 0) })
                    optsCol.addView(row)
                }
                card.addView(optsCol)
            }
            card.addView(UiKit.space(this, 10))
            val row = UiKit.row(this)
            val preview = UiKit.smallButton(this, "Preview", false)
            preview.setOnClickListener { showPreview(q) }
            row.addView(preview)
            val del = UiKit.smallButton(this, "Delete", false)
            del.setOnClickListener { confirmDelete(q) }
            row.addView(del)
            card.addView(row)
            container.addView(card)
            LumoraMotion.entranceView(card, index)
        }
    }

    private fun showPreview(q: QuestionItemRemote) {
        val body = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@TeacherQuestionsActivity, 20), UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 20), UiKit.dp(this@TeacherQuestionsActivity, 8))
        }
        val modeText = listOf(q.mode, q.badge).filter { it.isNotBlank() }.joinToString(" · ")
        if (modeText.isNotBlank()) {
            col.addView(UiKit.chip(this, modeText, UiKit.primaryContainer(this), UiKit.primary(this)))
            col.addView(UiKit.space(this, 10))
        }
        col.addView(UiKit.text(this, q.prompt, 18f, true, UiKit.ink(this)))
        if (!q.formula.isNullOrBlank()) {
            col.addView(UiKit.text(this, q.formula, 14f, false, UiKit.subjectColor(this, selectedSubject?.name ?: ""))
                .apply {
                    background = GradientDrawable().apply {
                        cornerRadius = UiKit.dp(this@TeacherQuestionsActivity, 12).toFloat()
                        setColor(UiKit.subjectTint(this@TeacherQuestionsActivity, selectedSubject?.name ?: ""))
                    }
                    setPadding(UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10), UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        topMargin = UiKit.dp(this@TeacherQuestionsActivity, 10)
                    }
                })
        }
        if (!q.hint.isNullOrBlank()) {
            col.addView(UiKit.text(this, "Hint: ${q.hint}", 12f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@TeacherQuestionsActivity, 10), 0, 0)
            })
        }
        q.options.forEachIndexed { i, o ->
            val opt = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@TeacherQuestionsActivity, 14).toFloat()
                    setColor(if (o.correct) UiKit.subjectTint(this@TeacherQuestionsActivity, selectedSubject?.name ?: "") else UiKit.tonal(this@TeacherQuestionsActivity))
                }
                setPadding(UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10), UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = UiKit.dp(this@TeacherQuestionsActivity, 8)
                }
            }
            opt.addView(UiKit.text(this, "${'A' + i}. ${o.label}${if (o.correct) "  ✓ CORRECT" else ""}", 14f, o.correct, UiKit.ink(this)))
            if (o.rationale.isNotBlank()) {
                opt.addView(UiKit.text(this, o.rationale, 12f, false, UiKit.inkSecondary(this)).apply {
                    setPadding(0, UiKit.dp(this@TeacherQuestionsActivity, 4), 0, 0)
                })
            }
            col.addView(opt)
        }
        if (q.steps.isNotEmpty()) {
            col.addView(UiKit.space(this, 10))
            q.steps.forEach { step ->
                col.addView(UiKit.text(this, "${step.title}: ${step.detail}", 12f, false, UiKit.inkSecondary(this)).apply {
                    setPadding(0, UiKit.dp(this@TeacherQuestionsActivity, 3), 0, UiKit.dp(this@TeacherQuestionsActivity, 3))
                })
            }
        }
        body.addView(col)
        styledDialog()
            .setTitle("Question Preview")
            .setView(body)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun confirmDelete(q: QuestionItemRemote) {
        if (!TeacherData.isRemoteReady(this) || usingBundled) { toast("Connect to Supabase to delete synced questions"); return }
        styledDialog()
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

    private fun styledInput(hint: String, multiline: Boolean = false): EditText = EditText(this).apply {
        this.hint = hint
        if (multiline) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        setBackgroundResource(R.drawable.bg_input)
        setPadding(UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10), UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10))
        minHeight = UiKit.dp(this@TeacherQuestionsActivity, 48)
        setTextColor(UiKit.ink(this@TeacherQuestionsActivity))
        setHintTextColor(UiKit.inkSecondary(this@TeacherQuestionsActivity))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = UiKit.dp(this@TeacherQuestionsActivity, 10)
        }
    }

    private fun chipSelector(labels: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiKit.dp(this@TeacherQuestionsActivity, 10)
            }
        }
        val chips = mutableListOf<TextView>()
        fun refresh(sel: Int) {
            chips.forEachIndexed { i, c ->
                val on = i == sel
                c.setTextColor(if (on) UiKit.onPrimary(this) else UiKit.ink(this))
                c.setBackgroundResource(if (on) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
            }
        }
        labels.forEachIndexed { i, label ->
            val chip = TextView(this).apply {
                text = label
                textSize = 12f
                gravity = Gravity.CENTER
                minHeight = UiKit.dp(this@TeacherQuestionsActivity, 44)
                setPadding(UiKit.dp(this@TeacherQuestionsActivity, 6), UiKit.dp(this@TeacherQuestionsActivity, 8), UiKit.dp(this@TeacherQuestionsActivity, 6), UiKit.dp(this@TeacherQuestionsActivity, 8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = if (i < labels.lastIndex) UiKit.dp(this@TeacherQuestionsActivity, 6) else 0
                }
                try { typeface = androidx.core.content.res.ResourcesCompat.getFont(this@TeacherQuestionsActivity, R.font.lexend_semibold) } catch (_: Exception) {}
                setOnClickListener {
                    refresh(i)
                    LumoraMotion.pop(this, 1.05f)
                    onSelect(i)
                }
            }
            chips.add(chip)
            row.addView(chip)
        }
        refresh(selectedIndex)
        return row
    }

    private fun showQuestionDialog() {
        val subject = selectedSubject ?: return
        if (!TeacherData.isRemoteReady(this) || subject.id.startsWith("local-")) {
            toast("Connect to Supabase and use a synced subject to add questions")
            return
        }
        var difficulty = "beginner"
        var qType = "MCQ"
        var correctIdx = 0

        val etPrompt = styledInput("Question prompt", true)
        val etFormula = styledInput("Formula / key expression (optional)")
        val etHint = styledInput("Hint (optional)")
        val etBadge = styledInput("Chapter tag / badge (e.g., Cell · Cell Structure)")
        val etA = styledInput("Option A")
        val etB = styledInput("Option B")
        val etC = styledInput("Option C")
        val etD = styledInput("Option D")
        val etRationale = styledInput("Rationale / explanation for correct answer", true)
        val etSteps = styledInput("Step-by-step rationale (one line per step: Title: detail)", true)

        val editor = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@TeacherQuestionsActivity, 20), UiKit.dp(this@TeacherQuestionsActivity, 8), UiKit.dp(this@TeacherQuestionsActivity, 20), 8)
        }
        editor.addView(UiKit.minorLabel(this, "DIFFICULTY"))
        editor.addView(chipSelector(listOf("Beginner", "Intermediate", "Advanced"), 0) { difficulty = listOf("beginner", "intermediate", "advanced")[it] })
        editor.addView(UiKit.minorLabel(this, "QUESTION TYPE"))
        editor.addView(chipSelector(listOf("MCQ", "True / False"), 0) { qType = if (it == 0) "MCQ" else "True/False" })
        editor.addView(etPrompt)
        editor.addView(etFormula)
        editor.addView(etHint)
        editor.addView(etBadge)
        editor.addView(UiKit.minorLabel(this, "ANSWER OPTIONS"))
        editor.addView(etA)
        editor.addView(etB)
        editor.addView(etC)
        editor.addView(etD)
        editor.addView(UiKit.minorLabel(this, "CORRECT ANSWER"))
        editor.addView(chipSelector(listOf("A", "B", "C", "D"), 0) { correctIdx = it })
        editor.addView(etRationale)
        editor.addView(etSteps)

        val preview = ScrollView(this).apply { visibility = View.GONE }
        val frame = FrameLayout(this).apply {
            addView(ScrollView(this@TeacherQuestionsActivity).apply { addView(editor) })
            addView(preview)
        }
        val toggle = UiKit.outlineButton(this, "Preview").apply {
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = UiKit.dp(this@TeacherQuestionsActivity, 8)
            layoutParams = lp
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@TeacherQuestionsActivity, 16), UiKit.dp(this@TeacherQuestionsActivity, 4), UiKit.dp(this@TeacherQuestionsActivity, 16), 0)
            addView(frame)
            addView(toggle)
        }
        var showingPreview = false
        toggle.setOnClickListener {
            showingPreview = !showingPreview
            if (showingPreview) {
                preview.removeAllViews()
                preview.addView(buildPreviewCard(
                    etPrompt.text.toString().trim(),
                    etFormula.text.toString().trim(),
                    etHint.text.toString().trim(),
                    etBadge.text.toString().trim(),
                    listOf(etA, etB, etC, etD).map { it.text.toString().trim() },
                    qType == "True/False",
                    correctIdx,
                    etRationale.text.toString().trim(),
                    etSteps.text.toString().trim()
                ))
                toggle.text = "Back to Editor"
                LumoraMotion.crossFade(frame.getChildAt(0), preview)
            } else {
                toggle.text = "Preview"
                LumoraMotion.crossFade(preview, frame.getChildAt(0))
            }
        }

        styledDialog()
            .setTitle("New Question")
            .setView(root)
            .setPositiveButton("Save") { _, _ ->
                val prompt = etPrompt.text.toString().trim()
                if (prompt.isBlank()) { toast("Prompt is required"); return@setPositiveButton }
                val labels = listOf(
                    etA.text.toString().trim(), etB.text.toString().trim(),
                    etC.text.toString().trim(), etD.text.toString().trim()
                )
                val rationale = etRationale.text.toString().trim()
                val options = JSONArray()
                if (qType == "True/False") {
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
                    put("mode", qType)
                    put("prompt", prompt)
                    put("formula", etFormula.text.toString().trim())
                    put("hint", etHint.text.toString().trim())
                    put("steps", steps)
                    put("options", options)
                    put("difficulty", difficulty)
                    put("is_active", true)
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

    private fun buildPreviewCard(
        prompt: String, formula: String, hint: String, badge: String,
        labels: List<String>, trueFalse: Boolean, correctIdx: Int,
        rationale: String, stepsRaw: String
    ): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@TeacherQuestionsActivity, 20), UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 20), UiKit.dp(this@TeacherQuestionsActivity, 16))
        }
        col.addView(UiKit.chip(this, badge.ifBlank { selectedSubject?.name ?: "Preview" }, UiKit.primaryContainer(this), UiKit.primary(this)))
        col.addView(UiKit.text(this, prompt.ifBlank { "Your question prompt will appear here." }, 18f, true, UiKit.ink(this)).apply {
            setPadding(0, UiKit.dp(this@TeacherQuestionsActivity, 10), 0, 0)
        })
        if (formula.isNotBlank()) {
            col.addView(UiKit.text(this, formula, 14f, false, UiKit.subjectColor(this, selectedSubject?.name ?: ""))
                .apply {
                    background = GradientDrawable().apply {
                        cornerRadius = UiKit.dp(this@TeacherQuestionsActivity, 12).toFloat()
                        setColor(UiKit.subjectTint(this@TeacherQuestionsActivity, selectedSubject?.name ?: ""))
                    }
                    setPadding(UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10), UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        topMargin = UiKit.dp(this@TeacherQuestionsActivity, 10)
                    }
                })
        }
        if (hint.isNotBlank()) {
            col.addView(UiKit.text(this, "Hint: $hint", 12f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@TeacherQuestionsActivity, 8), 0, 0)
            })
        }
        val options = if (trueFalse) listOf("True", "False") else labels
        options.forEachIndexed { i, label ->
            val correct = i == correctIdx
            col.addView(UiKit.text(this, "${'A' + i}. ${label.ifBlank { "(empty)" }}${if (correct) "  ✓" else ""}", 14f, correct, UiKit.ink(this)).apply {
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@TeacherQuestionsActivity, 14).toFloat()
                    setColor(if (correct) UiKit.subjectTint(this@TeacherQuestionsActivity, selectedSubject?.name ?: "") else UiKit.tonal(this@TeacherQuestionsActivity))
                }
                setPadding(UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10), UiKit.dp(this@TeacherQuestionsActivity, 12), UiKit.dp(this@TeacherQuestionsActivity, 10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = UiKit.dp(this@TeacherQuestionsActivity, 8)
                }
            })
        }
        if (rationale.isNotBlank()) {
            col.addView(UiKit.text(this, rationale, 12f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@TeacherQuestionsActivity, 10), 0, 0)
            })
        }
        if (stepsRaw.isNotBlank()) {
            col.addView(UiKit.text(this, stepsRaw, 12f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@TeacherQuestionsActivity, 8), 0, 0)
            })
        }
        return col
    }
}
