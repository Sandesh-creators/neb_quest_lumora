package com.lumora.learning

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.RingView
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
    private var lastStreak = 0
    private var lastPoints = 0
    private var lastLessons = 0
    private var lastOverall = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_progress)
        tts = SpeechHelper(this)
        applyAccessibility()
        bindSettings()
        bindNav()
        highlightNav()
    }

    override fun onResume() {
        super.onResume()
        renderStats()
        refreshQuickSettings()
        highlightNav()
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
            styledDialog()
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

    /** Highlight the Progress tab on the student dock. */
    private fun highlightNav() {
        val tv = android.util.TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true)
        val activeInk = UiKit.onPrimaryContainer(this)
        val inactiveInk = UiKit.inkSecondary(this)
        val items = listOf(
            Pair(R.id.nav_home, R.id.nav_home_icon),
            Pair(R.id.nav_subjects, R.id.nav_subjects_icon),
            Pair(R.id.nav_lessons, R.id.nav_lessons_icon),
            Pair(R.id.nav_games, R.id.nav_games_icon),
            Pair(R.id.nav_progress, R.id.nav_progress_icon)
        )
        items.forEach { (id, iconId) ->
            val v = findViewById<View>(id) ?: return@forEach
            val active = id == R.id.nav_progress
            if (active) v.setBackgroundResource(R.drawable.bg_student_nav_active)
            else if (tv.resourceId != 0) v.setBackgroundResource(tv.resourceId) else v.background = null
            findViewById<ImageView>(iconId)?.imageTintList = ColorStateList.valueOf(if (active) activeInk else inactiveInk)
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
        LumoraMotion.countUp(findViewById(R.id.tv_overall_streak), lastStreak, streak)
        LumoraMotion.countUp(findViewById(R.id.tv_overall_points), lastPoints, points)
        LumoraMotion.countUp(findViewById(R.id.tv_overall_lessons), lastLessons, lessonsDone)
        lastStreak = streak; lastPoints = points; lastLessons = lessonsDone

        // Overall mastery ring
        val totalQ = attempts.sumOf { it.total }
        val totalScore = attempts.sumOf { it.score }
        val overallPct = if (totalQ > 0) totalScore * 100 / totalQ else 0
        val ring = findViewById<RingView>(R.id.ring_overall)
        ring.setRingColors(UiKit.tonal(this), if (overallPct >= 80) UiKit.success(this) else UiKit.primary(this))
        ring.setProgress(overallPct.toFloat(), animated = lastOverall >= 0 && lastOverall != overallPct)
        lastOverall = overallPct
        findViewById<TextView>(R.id.tv_ring_percent).text = "$overallPct%"
        findViewById<TextView>(R.id.tv_overall_mastery_sub).text = if (attempts.isEmpty()) {
            "Complete lessons and quizzes to grow your mastery."
        } else {
            "${attempts.size} quiz attempt(s) · ${totalScore}/$totalQ correct overall"
        }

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
        subjects.forEachIndexed { index, s ->
            val matching = attempts.filter {
                it.subjectId == s.id || it.subjectId.equals(s.slug, true) || it.subjectId.equals(s.name, true)
            }
            val totalQ = matching.sumOf { it.total }
            val totalScore = matching.sumOf { it.score }
            val mastery = if (totalQ > 0) totalScore * 100 / totalQ else 0
            val subjectColor = UiKit.subjectColor(this, s.name)
            val subjectTint = UiKit.subjectTint(this, s.name)
            val card = UiKit.card(this)
            val top = UiKit.row(this)
            val iconWrap = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@ProgressActivity, 10).toFloat()
                    setColor(subjectTint)
                }
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@ProgressActivity, 36), UiKit.dp(this@ProgressActivity, 36))
            }
            val iv = UiKit.icon(this, UiKit.subjectIcon(s.name), 20, subjectColor)
            iconWrap.addView(iv)
            top.addView(iconWrap)
            val title = UiKit.text(this, s.name, 16f, true, UiKit.ink(this)).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@ProgressActivity, 10) }
            }
            top.addView(title)
            top.addView(UiKit.chip(this, "$mastery%", subjectTint, subjectColor))
            card.addView(top)

            val bar = UiKit.progressBar(this, 100, 0, subjectColor)
            bar.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(this@ProgressActivity, 10)).apply {
                topMargin = UiKit.dp(this@ProgressActivity, 12)
            }
            card.addView(bar)
            LumoraMotion.animateProgress(bar, mastery)

            val detail = if (matching.isEmpty()) "No quiz attempts yet" else "${matching.size} attempt(s) · $totalScore/$totalQ correct"
            card.addView(UiKit.text(this, detail, 12f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@ProgressActivity, 8), 0, 0)
            })
            container.addView(card)
            LumoraMotion.entranceView(card, index)
        }
    }

    private fun renderAttempts(attempts: List<com.lumora.learning.data.cache.LocalAttempt>) {
        val container = findViewById<LinearLayout>(R.id.container_attempts)
        container.removeAllViews()
        if (attempts.isEmpty()) {
            container.addView(UiKit.emptyState(this, R.drawable.ic_quiz, "No quiz attempts yet", "Unlock a Knowledge Check from a subject hub to begin."))
            return
        }
        val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.US)
        val subjectNames = OfflineStore.builtInSubjects().associateBy({ it.id }, { it.name }) +
                OfflineStore.builtInSubjects().associateBy({ it.slug }, { it.name }) +
                OfflineStore.builtInSubjects().associateBy({ it.name.lowercase() }, { it.name })
        attempts.take(10).forEachIndexed { index, a ->
            val card = UiKit.card(this)
            val row = UiKit.row(this)
            val name = subjectNames[a.subjectId] ?: a.subjectId.replaceFirstChar { it.uppercase() }
            val pct = if (a.total > 0) a.score * 100 / a.total else 0
            row.addView(UiKit.icon(this, R.drawable.ic_quiz, 20, UiKit.subjectColor(this, name)))
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@ProgressActivity, 10) }
            }
            col.addView(UiKit.text(this, "$name · ${a.score}/${a.total}", 14f, true, UiKit.ink(this)))
            col.addView(UiKit.text(this, fmt.format(Date(a.timestamp)), 12f, false, UiKit.inkSecondary(this)))
            row.addView(col)
            row.addView(UiKit.chip(
                this, "$pct%",
                if (pct >= 80) ContextCompat.getColor(this, R.color.success_container) else UiKit.tonal(this),
                if (pct >= 80) UiKit.success(this) else UiKit.inkSecondary(this)
            ))
            card.addView(row)
            container.addView(card)
            LumoraMotion.entranceView(card, index)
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
        achievements.forEachIndexed { index, (name, unlocked) ->
            val card = UiKit.card(this, LinearLayout.HORIZONTAL)
            card.gravity = Gravity.CENTER_VERTICAL
            val badge = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@ProgressActivity, 12).toFloat()
                    setColor(if (unlocked) UiKit.primaryContainer(this@ProgressActivity) else UiKit.tonal(this@ProgressActivity))
                }
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@ProgressActivity, 40), UiKit.dp(this@ProgressActivity, 40))
            }
            badge.addView(UiKit.icon(
                this,
                if (unlocked) R.drawable.ic_award else R.drawable.ic_lock,
                22,
                if (unlocked) UiKit.primary(this) else UiKit.inkSecondary(this)
            ))
            card.addView(badge)
            val label = UiKit.text(this, name, 14f, unlocked, if (unlocked) UiKit.ink(this) else UiKit.inkSecondary(this)).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = UiKit.dp(this@ProgressActivity, 12) }
            }
            card.addView(label)
            card.addView(UiKit.chip(
                this,
                if (unlocked) "Unlocked" else "Locked",
                if (unlocked) ContextCompat.getColor(this, R.color.success_container) else UiKit.tonal(this),
                if (unlocked) UiKit.success(this) else UiKit.inkSecondary(this)
            ))
            container.addView(card)
            LumoraMotion.entranceView(card, index)
            if (unlocked && !isReducedMotion()) {
                card.postDelayed({ LumoraMotion.pop(badge, 1.12f) }, 320L + index * 60L)
            }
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
