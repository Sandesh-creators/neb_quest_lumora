package com.lumora.learning.common

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CompoundButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.data.cache.SyncManager
import java.util.concurrent.Executors

/**
 * Base activity that applies persisted accessibility settings on every screen:
 * - font scale, line spacing, letter spacing
 * - high contrast (strong backgrounds + pure text colors + bold)
 * - reduced motion (no window/transition animations)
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
        super.onCreate(savedInstanceState)
        if (PreferencesManager.isReducedMotion()) {
            window.setWindowAnimations(0)
            overridePendingTransition(0, 0)
        }
    }

    override fun setContentView(view: View?) {
        super.setContentView(view)
        // Apply accessibility on next frame once layout is inflated
        window.decorView.post { applyAccessibility() }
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

    protected fun applyAccessibility(root: View? = findViewById(android.R.id.content)) {
        val scale = PreferencesManager.getFontScale()
        val line = PreferencesManager.getLineSpacing()
        val letter = PreferencesManager.getLetterSpacing()
        val hc = PreferencesManager.isHighContrast()
        val dark = PreferencesManager.isDarkMode()
        if (hc && root != null) {
            val bg = if (dark) Color.BLACK else Color.WHITE
            window.decorView.setBackgroundColor(bg)
            if (root is ViewGroup) {
                root.setBackgroundColor(bg)
                // Activity XML roots often carry ?android:windowBackground; override them too
                for (i in 0 until root.childCount) {
                    root.getChildAt(i)?.setBackgroundColor(bg)
                }
            }
        }
        if (root is ViewGroup) {
            if (hc) {
                // Skip the activity's XML root itself so only inner cards/containers get the contrast border
                for (i in 0 until root.childCount) {
                    val child = root.getChildAt(i)
                    if (child is ViewGroup) applyToGroup(child, scale, line, letter, true, dark)
                }
            } else {
                applyToGroup(root, scale, line, letter, false, dark)
            }
        }
    }

    private fun applyToGroup(vg: ViewGroup, scale: Float, line: Float, letter: Float, hc: Boolean, dark: Boolean) {
        for (i in 0 until vg.childCount) {
            val v = vg.getChildAt(i)
            if (v is TextView) {
                val key = R.id.tag_base_text_size
                val baseSize = (v.getTag(key) as? Float) ?: run {
                    val s = v.textSize / resources.displayMetrics.scaledDensity
                    v.setTag(key, s)
                    s
                }
                v.textSize = baseSize * scale
                v.setLineSpacing(0f, line)
                v.letterSpacing = letter
                if (hc) {
                    v.alpha = 1f
                    v.setTypeface(null, Typeface.BOLD)
                    if (v is Button && v !is CompoundButton) {
                        // High contrast buttons: solid inverted fill with strong text
                        v.setBackgroundResource(if (dark) R.drawable.bg_hc_button_dark else R.drawable.bg_hc_button_light)
                        v.setTextColor(if (dark) Color.BLACK else Color.WHITE)
                    } else {
                        v.setTextColor(if (dark) Color.WHITE else Color.BLACK)
                    }
                }
            } else if (v is ViewGroup) {
                if (hc && v.background != null) {
                    v.setBackgroundResource(if (dark) R.drawable.bg_hc_card_dark else R.drawable.bg_hc_card_light)
                }
                applyToGroup(v, scale, line, letter, hc, dark)
            }
        }
    }
}
