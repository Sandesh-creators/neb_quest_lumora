package com.lumora.learning.teacher

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository
import org.json.JSONArray

class TeacherGradebookActivity : TeacherBaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private var selectedSubject: Subject? = null
    private var loadedSummary: List<StudentSummary> = emptyList()
    private var lessonsCount = 0

    data class StudentSummary(val name: String, val attempts: Int, val avgPercent: Int, val lessonsRead: Int)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Gradebook & Analytics", "Per-student progress for your assigned subjects")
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
                loadGradebook()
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
                    loadGradebook()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        c.addView(spinner)
        c.addView(UiKit.space(this, 8))
    }

    private fun loadGradebook() {
        val subject = selectedSubject ?: return
        runAsync({
            val summaries = mutableListOf<StudentSummary>()
            var lessonCount = 0
            var remote = false
            if (TeacherData.isRemoteReady(this) && !subject.id.startsWith("local-")) {
                val token = PreferencesManager.getAccessToken() ?: ""
                val profiles = SupabaseRepository.fetchAllProfiles().getOrNull().orEmpty()
                val students = profiles.filter { it.role == "student" }
                val lessonsRes = SupabaseRepository.fetchLessonsForSubjectAll(subject.id)
                val lessons = lessonsRes.getOrNull().orEmpty()
                lessonCount = lessons.size
                val attemptsRes = SupabaseClient.select("quiz_attempts", "select=*&subject_id=eq.${subject.id}&order=created_at.desc&limit=300", token)
                val attempts = attemptsRes.jsonArray() ?: JSONArray()
                val progressRes = SupabaseClient.select("lesson_progress", "select=*&limit=500", token)
                val progress = progressRes.jsonArray() ?: JSONArray()
                val lessonIds = lessons.map { it.id }.toSet()

                // Group attempts by student
                val attemptByStudent = mutableMapOf<String, MutableList<Pair<Int, Int>>>()
                for (i in 0 until attempts.length()) {
                    val a = attempts.getJSONObject(i)
                    val sid = a.optString("student_id")
                    attemptByStudent.getOrPut(sid) { mutableListOf() }.add(a.optInt("score") to a.optInt("total_questions"))
                }
                val progressByStudent = mutableMapOf<String, Int>()
                for (i in 0 until progress.length()) {
                    val p = progress.getJSONObject(i)
                    if (p.optBoolean("read_completed") && lessonIds.contains(p.optString("lesson_id"))) {
                        val sid = p.optString("student_id")
                        progressByStudent[sid] = (progressByStudent[sid] ?: 0) + 1
                    }
                }
                val source = if (students.isNotEmpty()) students.map { it.id to (it.fullName.ifBlank { it.email }) } else attemptByStudent.keys.map { it to "Student ${it.take(6)}" }
                source.forEach { (sid, name) ->
                    val atts = attemptByStudent[sid].orEmpty()
                    val totalQ = atts.sumOf { it.second }
                    val score = atts.sumOf { it.first }
                    val avg = if (totalQ > 0) score * 100 / totalQ else 0
                    if (atts.isNotEmpty() || (progressByStudent[sid] ?: 0) > 0) {
                        summaries.add(StudentSummary(name, atts.size, avg, progressByStudent[sid] ?: 0))
                    }
                }
                remote = true
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                lessonsCount = lessonCount
                loadedSummary = summaries.sortedByDescending { it.avgPercent }
                render(remote)
            }
        })
    }

    private fun render(remote: Boolean) {
        val c = contentContainer()
        buildScreen()
        if (!remote) {
            c.addView(UiKit.emptyText(this, "Gradebook syncs student progress from Supabase. Connect to Supabase and ensure you have assigned subjects."))
            return
        }
        if (loadedSummary.isEmpty()) {
            c.addView(UiKit.emptyText(this, "No student activity recorded for ${selectedSubject?.name} yet."))
            return
        }
        val avg = loadedSummary.map { it.avgPercent }.average().toInt()
        c.addView(UiKit.text(this, "Class average: $avg% · ${loadedSummary.size} active student(s) · $lessonsCount lesson(s)", 13f, true, resources.getColor(R.color.accent_success, theme)))
        c.addView(UiKit.space(this, 8))
        loadedSummary.forEach { s ->
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, s.name, 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            card.addView(UiKit.text(this, "Quiz average: ${s.avgPercent}% · ${s.attempts} attempt(s) · Lessons read: ${s.lessonsRead}/$lessonsCount", 12f, false, resources.getColor(R.color.text_secondary_light, theme)))
            if (s.avgPercent < 50 && s.attempts > 0) {
                card.addView(UiKit.text(this, "⚠ Needs support — struggling with recent topics", 12f, true, resources.getColor(R.color.accent_warning, theme)))
            }
            c.addView(card)
        }
    }
}
