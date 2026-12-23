package com.lumora.learning.teacher

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.SettingsActivity
import com.lumora.learning.SpeechHelper
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.supabase.SupabaseRepository

abstract class TeacherBaseActivity : BaseActivity() {
    protected lateinit var tts: SpeechHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.page_teacher)
        tts = SpeechHelper(this)
        applyAccessibility()

        findViewById<View>(R.id.btn_page_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.btn_page_signout).setOnClickListener { confirmSignOut() }

        findViewById<View>(R.id.teacher_nav_overview).setOnClickListener { go(TeacherHomeActivity::class.java) }
        findViewById<View>(R.id.teacher_nav_materials).setOnClickListener { go(TeacherMaterialsActivity::class.java) }
        findViewById<View>(R.id.teacher_nav_questions).setOnClickListener { go(TeacherQuestionsActivity::class.java) }
        findViewById<View>(R.id.teacher_nav_assignments).setOnClickListener { go(TeacherAssignmentsActivity::class.java) }
        findViewById<View>(R.id.teacher_nav_gradebook).setOnClickListener { go(TeacherGradebookActivity::class.java) }
    }

    override fun onResume() {
        super.onResume()
        highlightNav()
    }

    protected fun highlightNav() {
        val current = when (this) {
            is TeacherHomeActivity -> R.id.teacher_nav_overview
            is TeacherMaterialsActivity -> R.id.teacher_nav_materials
            is TeacherQuestionsActivity -> R.id.teacher_nav_questions
            is TeacherAssignmentsActivity -> R.id.teacher_nav_assignments
            is TeacherGradebookActivity -> R.id.teacher_nav_gradebook
            else -> -1
        }
        val tv = android.util.TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true)
        val items = listOf(
            Triple(R.id.teacher_nav_overview, R.id.teacher_nav_overview_icon, R.id.teacher_nav_overview_label),
            Triple(R.id.teacher_nav_materials, R.id.teacher_nav_materials_icon, R.id.teacher_nav_materials_label),
            Triple(R.id.teacher_nav_questions, R.id.teacher_nav_questions_icon, R.id.teacher_nav_questions_label),
            Triple(R.id.teacher_nav_assignments, R.id.teacher_nav_assignments_icon, R.id.teacher_nav_assignments_label),
            Triple(R.id.teacher_nav_gradebook, R.id.teacher_nav_gradebook_icon, R.id.teacher_nav_gradebook_label)
        )
        items.forEach { (id, iconId, labelId) ->
            val v = findViewById<View>(id) ?: return@forEach
            val active = id == current
            if (active) v.setBackgroundResource(R.drawable.bg_teacher_nav_active)
            else if (tv.resourceId != 0) v.setBackgroundResource(tv.resourceId) else v.background = null
            val ink = if (active) UiKit.onPrimaryContainer(this) else UiKit.inkSecondary(this)
            findViewById<ImageView>(iconId)?.imageTintList = ColorStateList.valueOf(ink)
            findViewById<TextView>(labelId)?.setTextColor(ink)
        }
    }

    private fun go(cls: Class<*>) {
        if (this.javaClass == cls) return
        startActivity(Intent(this, cls).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP })
        finish()
    }

    protected fun setupHeader(title: String, subtitle: String) {
        findViewById<TextView>(R.id.tv_page_title).text = title
        findViewById<TextView>(R.id.tv_page_subtitle).text = subtitle
    }

    protected fun contentContainer(): LinearLayout = findViewById(R.id.container_content)

    protected fun confirmSignOut() {
        styledDialog()
            .setTitle("Sign out")
            .setMessage("Sign out of the Teacher workspace?")
            .setPositiveButton("Sign out") { _, _ ->
                SupabaseRepository.signOut()
                val i = Intent(this, Class.forName("com.lumora.learning.auth.AuthActivity")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(i); finish()
            }
            .setNegativeButton("Cancel", null).show()
    }

    protected fun toast(msg: String) = LumoraApp.showToast(this, msg)

    override fun onDestroy() {
        super.onDestroy()
        if (::tts.isInitialized) tts.shutdown()
    }
}
