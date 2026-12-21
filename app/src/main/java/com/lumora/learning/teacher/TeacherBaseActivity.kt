package com.lumora.learning.teacher

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.SettingsActivity
import com.lumora.learning.SpeechHelper
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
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
        AlertDialog.Builder(this)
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
