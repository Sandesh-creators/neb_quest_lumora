package com.lumora.learning.student

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.lumora.learning.GameActivity
import com.lumora.learning.PreferencesManager
import com.lumora.learning.ProgressActivity
import com.lumora.learning.R
import com.lumora.learning.SettingsActivity
import com.lumora.learning.SpeechHelper
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion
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
    private var lastStreak = 0
    private var lastPoints = 0
    private var lastLessons = 0
    private var lastProgress = 0
    private var continueTarget: Subject? = null
    private var continueLessonId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_home)
        tts = SpeechHelper(this)
        applyAccessibility()
        bind()
        refresh()
        highlightNav()
    }

    override fun onResume() {
        super.onResume()
        SyncManager.syncAsync(this)
        refreshStats()
        highlightNav()
    }

    private fun bind() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
        val name = PreferencesManager.getUserName()?.takeIf { it.isNotBlank() } ?: "Learner"
        findViewById<TextView>(R.id.tv_greeting).text = "$greeting,\n$name"
        findViewById<TextView>(R.id.tv_subtitle).text = "Ready for a calm learning session?"

        // Collapsing header: fade subtitle/badge and shrink logo as the feed scrolls.
        val scroll = findViewById<androidx.core.widget.NestedScrollView>(R.id.scroll_home)
        val header = findViewById<View>(R.id.header_home)
        val subtitle = findViewById<View>(R.id.tv_subtitle)
        val badge = findViewById<View>(R.id.tv_offline_badge)
        val logo = findViewById<View>(R.id.iv_brand)
        scroll.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            val t = (scrollY / 120f).coerceIn(0f, 1f)
            header.alpha = 1f - t * 0.35f
            subtitle.alpha = 1f - t * 1.4f
            if (badge.visibility == View.VISIBLE) badge.alpha = 1f - t
            logo.alpha = 1f - t * 0.5f
            logo.scaleX = 1f - t * 0.12f
            logo.scaleY = 1f - t * 0.12f
        }

        findViewById<View>(R.id.btn_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.btn_signout).setOnClickListener { confirmSignOut() }
        val btnContinue = findViewById<Button>(R.id.btn_continue)
        LumoraMotion.bindPressScale(btnContinue)
        btnContinue.setOnClickListener {
            val s = continueTarget ?: subjects.firstOrNull()
            if (s != null) {
                startActivity(Intent(this, StudentSubjectHubActivity::class.java).apply {
                    putExtra("subject_id", s.id)
                    putExtra("subject_slug", s.slug)
                    putExtra("subject_name", s.name)
                    continueLessonId?.let { putExtra("lesson_id", it) }
                })
            } else toast("No subjects available yet")
        }

        findViewById<View>(R.id.nav_home).setOnClickListener {
            scroll.smoothScrollTo(0, 0)
            LumoraMotion.bounceIcon(findViewById(R.id.nav_home_icon))
        }
        findViewById<View>(R.id.nav_subjects).setOnClickListener {
            scroll.smoothScrollTo(0, findViewById<View>(R.id.container_subjects).top)
            LumoraMotion.bounceIcon(findViewById(R.id.nav_subjects_icon))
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

    /** Update the floating dock active pill to match the current student screen. */
    private fun highlightNav() {
        val current = when (this) {
            is StudentHomeActivity -> R.id.nav_home
            else -> R.id.nav_home
        }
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
            val active = id == current
            if (active) v.setBackgroundResource(R.drawable.bg_student_nav_active)
            else if (tv.resourceId != 0) v.setBackgroundResource(tv.resourceId) else v.background = null
            findViewById<ImageView>(iconId)?.imageTintList = ColorStateList.valueOf(if (active) activeInk else inactiveInk)
        }
    }

    private fun pickSubjectAndOpen() {
        pickSubject("Lessons & Study Materials") { s -> openSubject(s) }
    }

    private fun pickSubject(title: String, onPick: (Subject) -> Unit) {
        val list = subjects.ifEmpty { OfflineStore.builtInSubjects() }
        val names = list.map { it.name }.toTypedArray()
        styledDialog()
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
            if (online && loadedSubjects.isNotEmpty()) {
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
            // Find an in-progress or next lesson for the Continue Learning hero.
            val progress = OfflineStore.getProgress(this)
            var pickedSubject: Subject? = null
            var pickedLessonId: String? = null
            for (s in loadedSubjects) {
                val lessons = try { OfflineStore.lessons(this, s) } catch (_: Exception) { emptyList() }
                if (lessons.isEmpty()) continue
                val inProgress = lessons.firstOrNull { l ->
                    val p = progress[l.id]
                    p != null && (p.readCompleted || p.unlockedQuiz) && !p.unlockedQuiz
                }
                val next = inProgress ?: lessons.firstOrNull { l -> progress[l.id]?.readCompleted != true }
                if (next != null) {
                    pickedSubject = s
                    pickedLessonId = next.id
                    break
                }
            }
            val continueTitle: String
            val continueSub: String
            val continuePct: Int
            if (pickedSubject != null && pickedLessonId != null) {
                val s = pickedSubject
                val lesson = try {
                    OfflineStore.lessons(this, s).firstOrNull { it.id == pickedLessonId }
                } catch (_: Exception) { null }
                val p = progress[pickedLessonId]
                continueTitle = "${s.name} · ${lesson?.chapterTitle ?: "Continue"}"
                continuePct = when {
                    p == null -> 0
                    p.unlockedQuiz -> 100
                    p.readCompleted -> 70
                    else -> 25
                }
                continueSub = when {
                    p == null -> "Not started yet · ${lesson?.estimatedMinutes ?: 20} min lesson"
                    p.unlockedQuiz -> "Ready for review · take the Knowledge Check"
                    p.readCompleted -> "Lesson read · finish remaining materials"
                    else -> "In progress · keep going"
                }
            } else {
                continueTitle = if (loadedSubjects.isEmpty()) "Pick up where you left off" else "All caught up!"
                continueSub = if (loadedSubjects.isEmpty()) "Your next lesson is ready when you are." else "Explore any subject to keep learning."
                continuePct = 0
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                subjects = loadedSubjects
                continueTarget = pickedSubject
                continueLessonId = pickedLessonId
                findViewById<TextView>(R.id.tv_continue_title).text = continueTitle
                findViewById<TextView>(R.id.tv_continue_sub).text = continueSub
                val bar = findViewById<ProgressBar>(R.id.progress_continue)
                LumoraMotion.animateProgress(bar, continuePct)
                lastProgress = continuePct
                renderSubjectPills(loadedSubjects)
                renderSubjectGrid(loadedSubjects)
                renderAnnouncements(anns)
                renderAssignments(assignments)
                LumoraMotion.staggerChildren(findViewById(R.id.container_subjects))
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

    private fun refreshStats() {
        val progress = OfflineStore.getProgress(this)
        val attempts = OfflineStore.getAttempts(this)
        val doneIds = progress.values.filter { it.unlockedQuiz || it.readCompleted }.map { it.lessonId }.toMutableSet()
        doneIds.addAll(attempts.mapNotNull { it.lessonId })
        val lessonsDone = doneIds.size
        val points = attempts.sumOf { it.score * 10 } + progress.values.count { it.readCompleted } * 20 + progress.values.count { it.unlockedQuiz } * 30
        val streak = computeStreak(attempts.map { it.timestamp })
        LumoraMotion.countUp(findViewById(R.id.tv_streak), lastStreak, streak)
        LumoraMotion.countUp(findViewById(R.id.tv_points), lastPoints, points)
        LumoraMotion.countUp(findViewById(R.id.tv_lessons), lastLessons, lessonsDone)
        lastStreak = streak; lastPoints = points; lastLessons = lessonsDone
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
        if (streak == 0) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            while (days.contains(fmt.format(cal.time))) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
        }
        return streak
    }

    private fun subjectColorOf(s: Subject): Int = try {
        if (s.colorHex.startsWith("#")) Color.parseColor(s.colorHex) else UiKit.subjectColor(this, s.name)
    } catch (_: Exception) {
        UiKit.subjectColor(this, s.name)
    }

    private fun renderSubjectPills(list: List<Subject>) {
        val container = findViewById<LinearLayout>(R.id.container_subject_pills)
        container.removeAllViews()
        val all = list.ifEmpty { OfflineStore.builtInSubjects() }
        all.forEachIndexed { index, s ->
            val color = UiKit.subjectColor(this, s.name)
            val tint = UiKit.subjectTint(this, s.name)
            val pill = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = UiKit.dp(this@StudentHomeActivity, 48)
                setPadding(UiKit.dp(this@StudentHomeActivity, 14), UiKit.dp(this@StudentHomeActivity, 8), UiKit.dp(this@StudentHomeActivity, 16), UiKit.dp(this@StudentHomeActivity, 8))
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@StudentHomeActivity, 28).toFloat()
                    setColor(tint)
                }
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    if (index > 0) marginStart = UiKit.dp(this@StudentHomeActivity, 8)
                }
                isClickable = true
                isFocusable = true
                contentDescription = "Open ${s.name}"
            }
            pill.addView(UiKit.icon(this, UiKit.subjectIcon(s.name), 20, color))
            pill.addView(UiKit.text(this, s.name, 13f, true, color).apply {
                setPadding(UiKit.dp(this@StudentHomeActivity, 6), 0, 0, 0)
            })
            LumoraMotion.bindPressScale(pill)
            pill.setOnClickListener {
                LumoraMotion.bounceIcon(pill.getChildAt(0))
                openSubject(s)
            }
            container.addView(pill)
        }
    }

    private fun renderSubjectGrid(list: List<Subject>) {
        val container = findViewById<LinearLayout>(R.id.container_subjects)
        container.removeAllViews()
        val all = list.ifEmpty { OfflineStore.builtInSubjects() }
        if (all.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No active subjects yet."))
            return
        }
        var row: LinearLayout? = null
        all.forEachIndexed { index, s ->
            if (index % 2 == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = UiKit.dp(this@StudentHomeActivity, 12) }
                }
                container.addView(row)
            }
            val color = UiKit.subjectColor(this, s.name)
            val tint = UiKit.subjectTint(this, s.name)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                minimumHeight = UiKit.dp(this@StudentHomeActivity, 112)
                setPadding(UiKit.dp(this@StudentHomeActivity, 14), UiKit.dp(this@StudentHomeActivity, 14), UiKit.dp(this@StudentHomeActivity, 14), UiKit.dp(this@StudentHomeActivity, 14))
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@StudentHomeActivity, 20).toFloat()
                    setColor(tint)
                    setStroke(UiKit.dp(this@StudentHomeActivity, 1), color and 0x22FFFFFF or 0x22000000)
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (index % 2 == 0) marginEnd = UiKit.dp(this@StudentHomeActivity, 6)
                    else marginStart = UiKit.dp(this@StudentHomeActivity, 6)
                }
                isClickable = true
                isFocusable = true
                contentDescription = "Open ${s.name}"
            }
            val iconWrap = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@StudentHomeActivity, 12).toFloat()
                    setColor(UiKit.cardBgColor(this@StudentHomeActivity))
                }
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@StudentHomeActivity, 38), UiKit.dp(this@StudentHomeActivity, 38))
            }
            iconWrap.addView(UiKit.icon(this, UiKit.subjectIcon(s.name), 22, color))
            card.addView(iconWrap)
            card.addView(UiKit.text(this, s.name, 16f, true, UiKit.ink(this)).apply {
                setPadding(0, UiKit.dp(this@StudentHomeActivity, 10), 0, 0)
            })
            val progress = OfflineStore.getProgress(this)
            val lessonCount = try { OfflineStore.lessons(this, s).size } catch (_: Exception) { 0 }
            val doneCount = try {
                OfflineStore.lessons(this, s).count { progress[it.id]?.readCompleted == true }
            } catch (_: Exception) { 0 }
            card.addView(UiKit.text(
                this,
                if (lessonCount > 0) "$doneCount/$lessonCount lessons" else (s.description.ifBlank { "Explore lessons" }),
                12f, false, UiKit.inkSecondary(this)
            ).apply {
                setPadding(0, UiKit.dp(this@StudentHomeActivity, 4), 0, 0)
                maxLines = 2
            })
            LumoraMotion.bindPressScale(card, 0.98f)
            card.setOnClickListener {
                tts.speak("Opening ${s.name}")
                openSubject(s)
            }
            row?.addView(card)
        }
        // Fill odd trailing slot so the last single card keeps half width.
        if (all.size % 2 == 1) {
            row?.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply {
                marginStart = UiKit.dp(this@StudentHomeActivity, 6)
            })
        }
    }

    private fun renderAnnouncements(anns: List<com.lumora.learning.data.supabase.Announcement>) {
        val container = findViewById<LinearLayout>(R.id.container_announcements)
        container.removeAllViews()
        if (anns.isEmpty()) {
            container.addView(UiKit.emptyText(this, "No announcements right now."))
            return
        }
        anns.take(3).forEachIndexed { index, a ->
            val card = UiKit.card(this)
            val top = UiKit.row(this)
            top.addView(UiKit.icon(this, R.drawable.ic_notifications, 18, UiKit.primary(this)))
            top.addView(UiKit.text(this, a.title, 15f, true, UiKit.ink(this)).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = UiKit.dp(this@StudentHomeActivity, 8)
                }
            })
            card.addView(top)
            card.addView(UiKit.text(this, a.body, 13f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@StudentHomeActivity, 6), 0, 0)
            })
            container.addView(card)
            LumoraMotion.entranceView(card, index)
        }
    }

    private fun renderAssignments(list: List<Triple<String, String, String>>) {
        val container = findViewById<LinearLayout>(R.id.container_assignments)
        container.removeAllViews()
        if (list.isEmpty()) {
            val empty = UiKit.emptyText(this, "No upcoming assignments. Check subject pages for teacher posts.")
            container.addView(empty)
            return
        }
        list.take(5).forEachIndexed { index, (subject, title, due) ->
            val card = UiKit.card(this, LinearLayout.HORIZONTAL)
            card.gravity = Gravity.CENTER_VERTICAL
            val subjectColor = UiKit.subjectColor(this, subject)
            val badge = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@StudentHomeActivity, 12).toFloat()
                    setColor(UiKit.subjectTint(this@StudentHomeActivity, subject))
                }
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@StudentHomeActivity, 40), UiKit.dp(this@StudentHomeActivity, 40))
            }
            badge.addView(UiKit.icon(this, R.drawable.ic_clipboard, 20, subjectColor))
            card.addView(badge)
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = UiKit.dp(this@StudentHomeActivity, 12)
                }
            }
            col.addView(UiKit.text(this, title, 15f, true, UiKit.ink(this)))
            val dueText = if (due.isNotBlank()) "Due ${due.take(10)}" else "No due date"
            col.addView(UiKit.text(this, "$subject · $dueText", 12f, false, UiKit.inkSecondary(this)).apply {
                setPadding(0, UiKit.dp(this@StudentHomeActivity, 2), 0, 0)
            })
            card.addView(col)
            card.isClickable = true
            card.setOnClickListener {
                subjects.firstOrNull { it.name.equals(subject, true) }?.let { openSubject(it) }
            }
            container.addView(card)
            LumoraMotion.entranceView(card, index)
        }
    }

    private fun confirmSignOut() {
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
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun toast(msg: String) = LumoraApp.showToast(this, msg)

    override fun onDestroy() {
        super.onDestroy()
        tts.shutdown()
    }
}
