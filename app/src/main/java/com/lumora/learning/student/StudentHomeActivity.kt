package com.lumora.learning.student

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.*
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.LocalCache
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.cache.SyncManager
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class StudentHomeActivity : BaseActivity() {
    private lateinit var tts: SpeechHelper
    private var subjects: List<Subject> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_home)
        tts = SpeechHelper(this)
        applyAccessibility()
        bind()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        SyncManager.syncAsync(this)
        refreshStats()
    }

    private fun bind() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
        val name = PreferencesManager.getUserName()?.takeIf { it.isNotBlank() } ?: "Learner"
        findViewById<TextView>(R.id.tv_greeting).text = "$greeting, $name!"
        findViewById<TextView>(R.id.tv_subtitle).text = "Student Workspace"

        findViewById<View>(R.id.btn_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.btn_signout).setOnClickListener { confirmSignOut() }
        findViewById<View>(R.id.btn_continue).setOnClickListener {
            // continue first subject/lesson
            val s = subjects.firstOrNull()
            if (s != null) openSubject(s) else toast("No subjects available yet")
        }

        findViewById<View>(R.id.nav_home).setOnClickListener { findViewById<androidx.core.widget.NestedScrollView>(R.id.scroll_home).smoothScrollTo(0, 0) }
        findViewById<View>(R.id.nav_subjects).setOnClickListener {
            findViewById<androidx.core.widget.NestedScrollView>(R.id.scroll_home).smoothScrollTo(0, findViewById<View>(R.id.container_subjects).top)
        }
        findViewById<View>(R.id.nav_lessons).setOnClickListener { pickSubjectAndOpen() }
        findViewById<View>(R.id.nav_games).setOnClickListener {
            pickSubject("Choose subject for games") { s ->
                startActivity(Intent(this, GameActivity::class.java).putExtra("subject", s.name).putExtra("subject_id", s.id))
            }
        }
        findViewById<View>(R.id.nav_progress).setOnClickListener {
            startActivity(Intent(this, ProgressActivity::class.java))
        }
    }

    private fun pickSubjectAndOpen() {
        pickSubject("Lessons & Study Materials") { s -> openSubject(s) }
    }

    private fun pickSubject(title: String, onPick: (Subject) -> Unit) {
        val list = subjects.ifEmpty { OfflineStore.builtInSubjects() }
        val names = list.map { it.name }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(names) { _, which -> onPick(list[which]) }
            .show()
    }

    private fun openSubject(s: Subject) {
        tts.speak("Opening ${s.name}")
        startActivity(Intent(this, StudentSubjectHubActivity::class.java).apply {
            putExtra("subject_id", s.id)
            putExtra("subject_slug", s.slug)
            putExtra("subject_name", s.name)
        })
    }

    private fun refresh() {
        val online = OfflineStore.isOnline(this) && SupabaseRepository.isConfigured()
        findViewById<TextView>(R.id.tv_offline_badge).visibility = if (online) View.GONE else View.VISIBLE
        findViewById<TextView>(R.id.tv_cache_status).text = if (online) "Synced with Supabase · cached for offline use"
            else "Offline / local cache mode · progress queued for sync"

        refreshStats()

        runAsync({
            val loadedSubjects = OfflineStore.subjects(this)
            val anns = OfflineStore.announcements(this, null)
            val assignments = mutableListOf<Triple<String, String, String>>() // subjectName,title,due
            if (online && subjectsOrEmpty(loadedSubjects).isNotEmpty()) {
                for (s in loadedSubjects) {
                    if (s.id.startsWith("local-")) continue
                    val res = SupabaseRepository.fetchAssignmentsForSubject(s.id)
                    res.getOrNull()?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            assignments.add(Triple(s.name, o.optString("title"), o.optString("due_at", "")))
                        }
                    }
                }
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                subjects = loadedSubjects
                renderSubjects(loadedSubjects)
                renderAnnouncements(anns)
                renderAssignments(assignments)
            }
            // Warm the offline cache for every online subject (lessons, materials, questions)
            if (online) {
                loadedSubjects.forEach { s ->
                    if (!s.id.startsWith("local-")) {
                        try {
                            val ls = OfflineStore.lessons(this, s)
                            ls.forEach { lesson -> OfflineStore.materials(this, s, lesson.id) }
                            OfflineStore.questions(this, s)
                        } catch (_: Exception) {}
                    }
                }
            }
        })
    }

    private fun subjectsOrEmpty(l: List<Subject>) = l

    private fun refreshStats() {
        val progress = OfflineStore.getProgress(this)
        val attempts = OfflineStore.getAttempts(this)
        val doneIds = progress.values.filter { it.unlockedQuiz || it.readCompleted }.map { it.lessonId }.toMutableSet()
        doneIds.addAll(attempts.mapNotNull { it.lessonId })
        val lessonsDone = doneIds.size
        val points = attempts.sumOf { it.score * 10 } + progress.values.count { it.readCompleted } * 20 + progress.values.count { it.unlockedQuiz } * 30
        val streak = computeStreak(attempts.map { it.timestamp })
        findViewById<TextView>(R.id.tv_streak).text = streak.toString()
        findViewById<TextView>(R.id.tv_points).text = points.toString()
        findViewById<TextView>(R.id.tv_lessons).text = lessonsDone.toString()
    }

    private fun computeStreak(timestamps: List<Long>): Int {
        if (timestamps.isEmpty()) return 0
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val days = timestamps.map { fmt.format(Date(it)) }.toSet()
        var streak = 0
        val cal = Calendar.getInstance()
        while (days.contains(fmt.format(cal.time))) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        // if not today but yesterday, allow streak from yesterday
        if (streak == 0) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            while (days.contains(fmt.format(cal.time))) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
        }
        return streak
    }

    private fun renderSubjects(list: List<Subject>) {
        val container = findViewById<LinearLayout>(R.id.container_subjects)
        container.removeAllViews()
        if (list.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No active subjects yet."))
            return
        }
        list.forEach { s ->
            val card = UiKit.card(this, LinearLayout.HORIZONTAL)
            card.gravity = Gravity.CENTER_VERTICAL
            card.isClickable = true
            val color = try { android.graphics.Color.parseColor(s.colorHex) } catch (_: Exception) { 0xFF3B82F6.toInt() }
            val dot = TextView(this).apply {
                text = "●"
                textSize = 22f
                setTextColor(color)
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@StudentHomeActivity, 32), LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            card.addView(dot)
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            val name = UiKit.text(this, s.name, 17f, true, resources.getColor(R.color.text_primary_light, theme))
            val desc = UiKit.text(this, s.description.ifBlank { "Tap to view lessons, materials & quizzes" }, 12f, false, resources.getColor(R.color.text_secondary_light, theme))
            col.addView(name); col.addView(desc)
            card.addView(col)
            card.addView(UiKit.text(this, "▶", 16f, false, resources.getColor(R.color.accent_secondary, theme)))
            card.setOnClickListener {
                tts.speak("Opening ${s.name}")
                startActivity(Intent(this, StudentSubjectHubActivity::class.java).apply {
                    putExtra("subject_id", s.id); putExtra("subject_slug", s.slug); putExtra("subject_name", s.name)
                })
            }
            container.addView(card)
        }
    }

    private fun renderAnnouncements(anns: List<com.lumora.learning.data.supabase.Announcement>) {
        val container = findViewById<LinearLayout>(R.id.container_announcements)
        container.removeAllViews()
        if (anns.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No announcements right now."))
            return
        }
        anns.take(3).forEach { a ->
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, a.title, 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            card.addView(UiKit.text(this, a.body, 13f, false, resources.getColor(R.color.text_secondary_light, theme)))
            container.addView(card)
        }
    }

    private fun renderAssignments(list: List<Triple<String, String, String>>) {
        val container = findViewById<LinearLayout>(R.id.container_assignments)
        container.removeAllViews()
        if (list.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No upcoming assignments. Check subject pages for teacher posts."))
            return
        }
        list.take(5).forEach { (subject, title, due) ->
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, title, 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            val dueText = if (due.isNotBlank()) "Due: ${due.take(10)}" else "No due date"
            card.addView(UiKit.text(this, "$subject · $dueText", 12f, false, resources.getColor(R.color.text_secondary_light, theme)))
            container.addView(card)
        }
    }

    private fun confirmSignOut() {
        AlertDialog.Builder(this)
            .setTitle("Sign out")
            .setMessage("Sign out of Lumora?")
            .setPositiveButton("Sign out") { _, _ ->
                SupabaseRepository.signOut()
                val i = Intent(this, Class.forName("com.lumora.learning.auth.AuthActivity")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(i); finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun toast(msg: String) = LumoraApp.showToast(this, msg)

    override fun onDestroy() {
        super.onDestroy()
        tts.shutdown()
    }
}
