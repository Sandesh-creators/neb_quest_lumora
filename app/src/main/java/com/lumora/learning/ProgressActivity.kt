package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.LocalCache
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseRepository
import com.lumora.learning.student.StudentHomeActivity
import com.lumora.learning.student.StudentSubjectHubActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ProgressActivity : BaseActivity() {

    private lateinit var tts: SpeechHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_progress)
        tts = SpeechHelper(this)
        applyAccessibility()
        bindSettings()
        bindNav()
    }

    override fun onResume() {
        super.onResume()
        renderStats()
        refreshQuickSettings()
    }

    private fun bindSettings() {
        findViewById<CheckBox>(R.id.cb_tts_quick).setOnCheckedChangeListener { _, checked ->
            PreferencesManager.setTtsEnabled(checked)
            if (checked) tts.speak("Text to speech enabled")
            LumoraApp.showToast(this, "Text-to-Speech ${if (checked) "enabled" else "disabled"}")
        }
        findViewById<Button>(R.id.btn_theme_quick).setOnClickListener {
            val dark = !PreferencesManager.isDarkMode()
            PreferencesManager.setDarkMode(dark)
            AppCompatDelegate.setDefaultNightMode(if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
            recreate()
        }
        findViewById<Button>(R.id.btn_contrast_quick).setOnClickListener {
            PreferencesManager.setHighContrast(!PreferencesManager.isHighContrast())
            recreate()
        }
        findViewById<Button>(R.id.btn_motion_quick).setOnClickListener {
            PreferencesManager.setReducedMotion(!PreferencesManager.isReducedMotion())
            recreate()
        }
        findViewById<Button>(R.id.btn_open_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<Button>(R.id.btn_signout).setOnClickListener {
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
                .setNegativeButton("Cancel", null).show()
        }
    }

    private fun bindNav() {
        findViewById<View>(R.id.nav_home).setOnClickListener {
            startActivity(Intent(this, StudentHomeActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP })
            finish()
        }
        findViewById<View>(R.id.nav_subjects).setOnClickListener {
            startActivity(Intent(this, StudentHomeActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP })
            finish()
        }
        findViewById<View>(R.id.nav_lessons).setOnClickListener {
            val subject = OfflineStore.builtInSubjects().firstOrNull()
            if (subject != null) startActivity(Intent(this, StudentSubjectHubActivity::class.java).apply {
                putExtra("subject_slug", subject.slug); putExtra("subject_name", subject.name); putExtra("subject_id", subject.id)
            })
        }
        findViewById<View>(R.id.nav_games).setOnClickListener {
            startActivity(Intent(this, GameActivity::class.java).putExtra("subject", "Physics"))
        }
        findViewById<View>(R.id.nav_progress).setOnClickListener {
            findViewById<androidx.core.widget.NestedScrollView>(android.R.id.content).scrollTo(0, 0)
        }
    }

    private fun refreshQuickSettings() {
        findViewById<CheckBox>(R.id.cb_tts_quick).isChecked = PreferencesManager.isTtsEnabled()
        findViewById<Button>(R.id.btn_theme_quick).text = if (PreferencesManager.isDarkMode()) "Theme: Dark" else "Theme: Light"
        findViewById<Button>(R.id.btn_contrast_quick).text = if (PreferencesManager.isHighContrast()) "Contrast: High" else "Contrast: Normal"
        findViewById<Button>(R.id.btn_motion_quick).text = if (PreferencesManager.isReducedMotion()) "Motion: Reduced" else "Motion: Normal"

        val pending = (LocalCache.readArray(this, "pending_attempts")?.length() ?: 0) +
                (LocalCache.readArray(this, "pending_progress")?.length() ?: 0)
        val cachedSubjects = LocalCache.getSubjects(this)?.length() ?: 0
        val online = OfflineStore.isOnline(this) && SupabaseRepository.isConfigured()
        findViewById<TextView>(R.id.tv_offline_status).text =
            "Cache: $cachedSubjects subject(s) cached · $pending queued sync item(s) · ${if (online) "Online" else "Offline mode (local cache + bundled questions)"}"
    }

    private fun renderStats() {
        val progress = OfflineStore.getProgress(this)
        val attempts = OfflineStore.getAttempts(this)
        val doneIds = progress.values.filter { it.unlockedQuiz || it.readCompleted }.map { it.lessonId }.toMutableSet()
        doneIds.addAll(attempts.mapNotNull { it.lessonId })
        val lessonsDone = doneIds.size
        val points = attempts.sumOf { it.score * 10 } + progress.values.count { it.readCompleted } * 20 + progress.values.count { it.unlockedQuiz } * 30
        val streak = computeStreak(attempts.map { it.timestamp })
        findViewById<TextView>(R.id.tv_overall_streak).text = streak.toString()
        findViewById<TextView>(R.id.tv_overall_points).text = points.toString()
        findViewById<TextView>(R.id.tv_overall_lessons).text = lessonsDone.toString()

        renderAttempts(attempts)
        renderAchievements(progress, attempts, streak)

        runAsync({
            val subjects = OfflineStore.subjects(this)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                renderMastery(subjects, attempts)
            }
        })
    }

    private fun renderMastery(subjects: List<Subject>, attempts: List<com.lumora.learning.data.cache.LocalAttempt>) {
        val container = findViewById<LinearLayout>(R.id.container_mastery)
        container.removeAllViews()
        if (subjects.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No subjects available yet."))
            return
        }
        subjects.forEach { s ->
            val matching = attempts.filter {
                it.subjectId == s.id || it.subjectId.equals(s.slug, true) || it.subjectId.equals(s.name, true)
            }
            val totalQ = matching.sumOf { it.total }
            val totalScore = matching.sumOf { it.score }
            val mastery = if (totalQ > 0) totalScore * 100 / totalQ else 0
            val card = UiKit.card(this)
            card.addView(UiKit.text(this, "${s.name} — $mastery%", 15f, true, resources.getColor(R.color.text_primary_light, theme)))
            val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100; progress = mastery
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(this@ProgressActivity, 10)).apply { topMargin = UiKit.dp(this@ProgressActivity, 6) }
            }
            card.addView(bar)
            val detail = if (matching.isEmpty()) "No quiz attempts yet" else "${matching.size} attempt(s) · $totalScore/$totalQ correct"
            card.addView(UiKit.text(this, detail, 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
            container.addView(card)
        }
    }

    private fun renderAttempts(attempts: List<com.lumora.learning.data.cache.LocalAttempt>) {
        val container = findViewById<LinearLayout>(R.id.container_attempts)
        container.removeAllViews()
        if (attempts.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No quiz attempts yet. Unlock a Knowledge Check from a subject hub to begin."))
            return
        }
        val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.US)
        val subjectNames = OfflineStore.builtInSubjects().associateBy({ it.id }, { it.name }) +
                OfflineStore.builtInSubjects().associateBy({ it.slug }, { it.name }) +
                OfflineStore.builtInSubjects().associateBy({ it.name.lowercase() }, { it.name })
        attempts.take(10).forEach { a ->
            val card = UiKit.card(this)
            val name = subjectNames[a.subjectId] ?: a.subjectId.replaceFirstChar { it.uppercase() }
            val pct = if (a.total > 0) a.score * 100 / a.total else 0
            card.addView(UiKit.text(this, "$name · ${a.score}/${a.total} ($pct%)", 14f, true, resources.getColor(R.color.text_primary_light, theme)))
            card.addView(UiKit.text(this, fmt.format(Date(a.timestamp)), 11f, false, resources.getColor(R.color.text_secondary_light, theme)))
            container.addView(card)
        }
    }

    private fun renderAchievements(
        progress: Map<String, com.lumora.learning.data.cache.LocalProgress>,
        attempts: List<com.lumora.learning.data.cache.LocalAttempt>,
        streak: Int
    ) {
        val container = findViewById<LinearLayout>(R.id.container_achievements)
        container.removeAllViews()
        val best = attempts.maxOfOrNull { if (it.total > 0) it.score * 100 / it.total else 0 } ?: 0
        val achievements = listOf(
            "First Steps" to (progress.values.any { it.readCompleted } || attempts.isNotEmpty()),
            "Quiz Starter" to (attempts.isNotEmpty()),
            "Sharp Mind (80%+)" to (best >= 80),
            "Consistent Learner (3-day streak)" to (streak >= 3),
            "Subject Explorer (2+ subjects)" to (attempts.map { it.subjectId }.distinct().size >= 2)
        )
        achievements.forEach { (name, unlocked) ->
            val card = UiKit.card(this, LinearLayout.HORIZONTAL)
            val icon = TextView(this).apply { text = if (unlocked) "🏆" else "🔒"; textSize = 20f }
            card.addView(icon)
            val label = UiKit.text(this, name, 14f, unlocked, resources.getColor(if (unlocked) R.color.accent_success else R.color.text_secondary_light, theme))
            label.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@ProgressActivity, 10) }
            card.addView(label)
            container.addView(card)
        }
    }

    private fun computeStreak(timestamps: List<Long>): Int {
        if (timestamps.isEmpty()) return 0
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val days = timestamps.map { fmt.format(Date(it)) }.toSet()
        var streak = 0
        val cal = Calendar.getInstance()
        if (!days.contains(fmt.format(cal.time))) cal.add(Calendar.DAY_OF_YEAR, -1)
        while (days.contains(fmt.format(cal.time))) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    override fun onDestroy() {
        super.onDestroy()
        tts.shutdown()
    }
}
