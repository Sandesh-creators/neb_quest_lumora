package com.lumora.learning.common

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.data.cache.SyncManager
import java.util.concurrent.Executors

/**
 * Base activity with edge-to-edge insets, persisted accessibility styling,
 * reduced-motion window gating, and theme cross-fade.
 */
open class BaseActivity : AppCompatActivity() {

    protected val io: java.util.concurrent.ExecutorService = Executors.newSingleThreadExecutor()

    /** Runs work on background thread, then optional UI callback on main thread. */
    protected fun runAsync(work: () -> Unit, onUi: (() -> Unit)? = null) {
        io.execute {
            try { work() } catch (_: Exception) {}
            if (onUi != null) {
                runOnUiThread { if (!isFinishing && !isDestroyed) onUi() }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        io.shutdownNow()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        PreferencesManager.init(this)
        LumoraApp.applySavedTheme()
        if (PreferencesManager.isHighContrast()) {
            theme.applyStyle(R.style.ThemeOverlay_Lumora_HighContrast, true)
        }
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        updateSystemBars()
        if (PreferencesManager.isReducedMotion()) {
            window.setWindowAnimations(0)
            overridePendingTransition(0, 0)
        }
    }

    override fun onContentChanged() {
        super.onContentChanged()
        setupEdgeToEdge()
        window.decorView.post {
            if (isFinishing || isDestroyed) return@post
            applyAccessibility()
            updateSystemBars()
            val content = findViewById<ViewGroup>(android.R.id.content)?.getChildAt(0)
            if (content != null) LumoraMotion.themeFade(content)
        }
    }

    private fun setupEdgeToEdge() {
        val content = findViewById<ViewGroup>(android.R.id.content) ?: return
        val root = content.getChildAt(0) ?: return
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val orig = (v.getTag(R.id.tag_loop_anim) as? IntArray)
                ?: intArrayOf(v.paddingLeft, v.paddingTop, v.paddingRight, v.paddingBottom).also {
                    v.setTag(R.id.tag_loop_anim, it)
                }
            v.setPadding(
                orig[0] + bars.left,
                orig[1] + bars.top,
                orig[2] + bars.right,
                orig[3] + maxOf(bars.bottom, ime.bottom)
            )
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun updateSystemBars() {
        try {
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            val light = !PreferencesManager.isDarkMode() && !PreferencesManager.isHighContrast()
            controller.isAppearanceLightStatusBars = light
            controller.isAppearanceLightNavigationBars = light
        } catch (_: Exception) {}
    }

    override fun onResume() {
        super.onResume()
        if (PreferencesManager.isReducedMotion()) {
            window.setWindowAnimations(0)
        }
        applyAccessibility()
        SyncManager.syncAsync(this)
    }

    override fun onPause() {
        if (PreferencesManager.isReducedMotion()) overridePendingTransition(0, 0)
        super.onPause()
    }

    protected fun postUiDelay(ms: Long, action: () -> Unit) {
        if (PreferencesManager.isReducedMotion()) action()
        else window.decorView.postDelayed(action, ms)
    }

    protected fun isReducedMotion(): Boolean = PreferencesManager.isReducedMotion()

    fun reapplyAccessibility() {
        applyAccessibility()
    }

    protected fun applyAccessibility(root: View? = null) {
        AccessibilityStyler.apply(this)
    }

    /** Apply accessibility styling immediately to a newly-inflated subtree. */
    protected fun styleNewView(view: View) {
        AccessibilityStyler.applyToView(this, view)
    }

    /** Returns an AlertDialog.Builder styled with the Lumora dialog theme (fixes white/blank popups). */
    protected fun styledDialog(): AlertDialog.Builder {
        val themeId = if (PreferencesManager.isHighContrast()) {
            R.style.ThemeOverlay_Lumora_Dialog_HighContrast
        } else {
            R.style.ThemeOverlay_Lumora_Dialog
        }
        return AlertDialog.Builder(this, themeId)
    }
}
