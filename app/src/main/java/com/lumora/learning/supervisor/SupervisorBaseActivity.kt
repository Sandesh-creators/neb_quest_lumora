package com.lumora.learning.supervisor

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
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

    override fun onResume() {
        super.onResume()
        highlightNav()
    }

    protected fun highlightNav() {
        val current = when (this) {
            is SupervisorHomeActivity -> R.id.sup_nav_overview
            is TeacherApprovalActivity -> R.id.sup_nav_approvals
            is SupervisorSubjectsActivity -> R.id.sup_nav_subjects
            is SupervisorUsersActivity -> R.id.sup_nav_users
            is SupervisorNoticesActivity -> R.id.sup_nav_notices
            else -> -1
        }
        val tv = android.util.TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true)
        val activeInk = ContextCompat.getColor(this, R.color.supervisor_nav_active_ink)
        val inactiveIcon = ContextCompat.getColor(this, R.color.supervisor_nav_muted)
        val inactiveLabel = ContextCompat.getColor(this, R.color.supervisor_nav_ink)
        val items = listOf(
            Triple(R.id.sup_nav_overview, R.id.sup_nav_overview_icon, R.id.sup_nav_overview_label),
            Triple(R.id.sup_nav_approvals, R.id.sup_nav_approvals_icon, R.id.sup_nav_approvals_label),
            Triple(R.id.sup_nav_subjects, R.id.sup_nav_subjects_icon, R.id.sup_nav_subjects_label),
            Triple(R.id.sup_nav_users, R.id.sup_nav_users_icon, R.id.sup_nav_users_label),
            Triple(R.id.sup_nav_notices, R.id.sup_nav_notices_icon, R.id.sup_nav_notices_label)
        )
        items.forEach { (id, iconId, labelId) ->
            val v = findViewById<View>(id) ?: return@forEach
            val active = id == current
            if (active) v.setBackgroundResource(R.drawable.bg_supervisor_nav_active)
            else if (tv.resourceId != 0) v.setBackgroundResource(tv.resourceId) else v.background = null
            findViewById<ImageView>(iconId)?.imageTintList = ColorStateList.valueOf(if (active) activeInk else inactiveIcon)
            findViewById<TextView>(labelId)?.setTextColor(if (active) activeInk else inactiveLabel)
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
