package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import android.graphics.Color

class MainActivity : AppCompatActivity() {

    private var isDarkMode = false
    private var currentSubject = "Physics"
    private var sliderProgress: Float = 0.65f // 65%

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setupAllInteractions()
    }

    private fun setupAllInteractions() {
        // ── Bottom Navigation ──
        val bottomNav = findViewById<LinearLayout>(R.id.bottom_nav_container)
        bottomNav.setOnClickListener { v ->
            // Determine which child was clicked by checking the tag
            val clickedChild = findClickedChild(v)
            if (clickedChild != null) {
                val tag = clickedChild.tag?.toString() ?: ""
                when (tag) {
                    "Home" -> { /* already on home */ }
                    "Lessons" -> {
                        startActivity(Intent(this@MainActivity, LessonActivity::class.java).apply {
                            putExtra("lesson", "Physics: Forces & Gravity")
                        })
                    }
                    "Games" -> {
                        startActivity(Intent(this@MainActivity, GameActivity::class.java).apply {
                            putExtra("game", "equation_builder")
                        })
                    }
                    "Progress" -> {
                        startActivity(Intent(this@MainActivity, ProgressActivity::class.java))
                    }
                    "AI Guide" -> {
                        Toast.makeText(this@MainActivity, "AI Guide coming soon", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        // ── Subject Tabs ──
        val subjects = listOf("Physics", "Chemistry", "Mathematics", "Biology")
        val subjectColors = mapOf(
            "Physics" to Color.parseColor("#8B5CF6"),
            "Chemistry" to Color.parseColor("#EF4444"),
            "Mathematics" to Color.parseColor("#3B82F6"),
            "Biology" to Color.parseColor("#10B981")
        )

        subjects.forEach { subject ->
            val tab = findViewById<LinearLayout>(resources.getIdentifier("tab_${subject.lowercase()}", "id", packageName))
            tab?.setOnClickListener {
                currentSubject = subject
                updateSubjectTabs(subjects, subjectColors)
                Toast.makeText(this@MainActivity, "Switched to $subject", Toast.LENGTH_SHORT).show()
            }
        }

        // ── Origin-Aware Menu ──
        val menuItems = listOf(
            "Dashboard" to DashboardActivity::class.java,
            "Accessibility Settings" to SettingsActivity::class.java,
            "Audio Mode" to null,
            "Offline Lab" to null
        )
        val menuLabels = listOf("Dashboard", "Accessibility Settings", "Audio Mode", "Offline Lab")
        menuLabels.forEachIndexed { index, label ->
            val pill = findViewById<LinearLayout>(resources.getIdentifier("menu_${label.lowercase().replace(" ", "_")}", "id", packageName))
            pill?.setOnClickListener {
                val targetClass = menuItems[index].second
                if (targetClass != null) {
                    startActivity(Intent(this@MainActivity, targetClass))
                } else {
                    when (label) {
                        "Audio Mode" -> Toast.makeText(this@MainActivity, "Audio Mode enabled - narration active", Toast.LENGTH_SHORT).show()
                        "Offline Lab" -> Toast.makeText(this@MainActivity, "Offline Lab - content cached for offline use", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        // ── Search Bar ──
        val searchBar = findViewById<LinearLayout>(R.id.search_bar_container)
        searchBar.setOnClickListener {
            Toast.makeText(this@MainActivity, "Search: $currentSubject lessons", Toast.LENGTH_SHORT).show()
        }

        // ── Voice Search ──
        val voiceBtn = findViewById<LinearLayout>(R.id.voice_search_container)
        voiceBtn.setOnClickListener {
            Toast.makeText(this@MainActivity, "Listening...", Toast.LENGTH_SHORT).show()
        }

        // ── Lesson Cards ──
        val lessonCards = listOf(
            "card_physics" to "Physics: Forces & Gravity",
            "card_skeleton" to null,
            "card_biology" to "Biology: Cell Structure"
        )
        lessonCards.forEachIndexed { index, (tag, lessonTitle) ->
            val card = findViewById<LinearLayout>(resources.getIdentifier(tag, "id", packageName))
            card?.setOnClickListener {
                if (lessonTitle != null) {
                    startActivity(Intent(this@MainActivity, LessonActivity::class.java).apply {
                        putExtra("lesson", lessonTitle)
                    })
                } else {
                    Toast.makeText(this@MainActivity, "Lesson loading...", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // ── Primary Action Pill ──
        val actionPill = findViewById<LinearLayout>(R.id.action_pill_container)
        actionPill.setOnClickListener {
            val progressPct = (sliderProgress * 100).toInt()
            if (progressPct >= 75) {
                Toast.makeText(this@MainActivity, "Starting $currentSubject simulation...", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@MainActivity, "Simulation loading ($progressPct%)...", Toast.LENGTH_SHORT).show()
            }
        }

        // ── Slider ──
        val sliderThumb = findViewById<View>(R.id.slider_thumb)
        sliderThumb?.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    val track = findViewById<View>(R.id.slider_track)
                    val trackWidth = track?.width ?: 200
                    val thumbWidth = sliderThumb.width ?: 24
                    var newX = (event.rawX - track.left - thumbWidth / 2).toFloat()
                    newX = newX.coerceIn(0f, trackWidth.toFloat() - thumbWidth.toFloat())
                    sliderProgress = newX / (trackWidth - thumbWidth)
                    sliderThumb.setX(newX)

                    val fill = findViewById<View>(R.id.slider_fill)
                    fill?.layoutParams?.let { lp ->
                        lp.width = newX.toInt()
                        fill.layoutParams = lp
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val pct = (sliderProgress * 100).toInt()
                    Toast.makeText(this@MainActivity, "Level: $pct%", Toast.LENGTH_SHORT).show()
                    true
                }
                else -> false
            }
        }
    }

    private fun findClickedChild(v: View): View? {
        if (v.tag?.toString()?.isNotEmpty() == true) return v
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                val result = findClickedChild(v.getChildAt(i))
                if (result != null) return result
            }
        }
        return null
    }

    private fun updateSubjectTabs(subjects: List<String>, colors: Map<String, Int>) {
        subjects.forEach { subject ->
            val tab = findViewById<LinearLayout>(resources.getIdentifier("tab_${subject.lowercase()}", "id", packageName))
            val isSelected = subject == currentSubject
            val color = colors[subject] ?: Color.parseColor("#8B5CF6")

            // Update circle
            val circle = tab.getChildAt(0) as LinearLayout
            if (isSelected) {
                circle.setBackgroundResource(R.drawable.tab_selected_circle)
            } else {
                circle.setBackgroundResource(R.drawable.tab_unselected_circle)
            }
            val dot = circle.getChildAt(0) as View
            dot.setBackgroundColor(color)

            // Update label
            val label = tab.getChildAt(2) as TextView
            label.setTextColor(if (isSelected) Color.parseColor("#F8FAFC") else Color.parseColor("#94A3B8"))
            label.setTypeface(null, if (isSelected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }
    }

    // ── Theme Toggle ──
    fun toggleTheme(view: View) {
        isDarkMode = !isDarkMode
        val themeRes = if (isDarkMode) R.style.Theme_Learniq_Dark else R.style.Theme_Learniq_Light
        setTheme(themeRes)
        recreate()
        Toast.makeText(this, if (isDarkMode) "Dark mode enabled" else "Light mode enabled", Toast.LENGTH_SHORT).show()
    }

    // ── Knowledge Check Button ──
    fun startQuiz(view: View) {
        val intent = Intent(this, QuizActivity::class.java)
        intent.putExtra("lesson", "Physics: Forces & Gravity")
        startActivity(intent)
    }

    // ── Continue Lesson ──
    fun continueLesson(view: View) {
        startActivity(Intent(this, LessonActivity::class.java).apply {
            putExtra("lesson", "$currentSubject: Introduction")
        })
    }
}
