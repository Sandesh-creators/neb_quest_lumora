package com.lumora.learning.supervisor

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.R
import com.lumora.learning.SettingsActivity
import com.lumora.learning.SpeechHelper
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.data.supabase.SupabaseRepository

abstract class SupervisorBaseActivity : BaseActivity() {
    protected lateinit var tts: SpeechHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.page_supervisor)
        tts = SpeechHelper(this)
        applyAccessibility()

        findViewById<View>(R.id.btn_page_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.btn_page_signout).setOnClickListener { confirmSignOut() }
        findViewById<View>(R.id.sup_nav_overview).setOnClickListener { go(SupervisorHomeActivity::class.java) }
        findViewById<View>(R.id.sup_nav_approvals).setOnClickListener { go(TeacherApprovalActivity::class.java) }
        findViewById<View>(R.id.sup_nav_subjects).setOnClickListener { go(SupervisorSubjectsActivity::class.java) }
        findViewById<View>(R.id.sup_nav_users).setOnClickListener { go(SupervisorUsersActivity::class.java) }
        findViewById<View>(R.id.sup_nav_notices).setOnClickListener { go(SupervisorNoticesActivity::class.java) }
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
            .setMessage("Sign out of the Supervisor console?")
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
