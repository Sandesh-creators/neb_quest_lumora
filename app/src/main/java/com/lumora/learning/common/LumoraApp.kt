package com.lumora.learning.common

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import com.lumora.learning.PreferencesManager

object LumoraApp {
    fun applySavedTheme() {
        AppCompatDelegate.setDefaultNightMode(
            if (PreferencesManager.isDarkMode()) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    fun applyAccessibility(activity: Activity, root: View? = activity.findViewById(android.R.id.content)) {
        val hc = PreferencesManager.isHighContrast()
        val rm = PreferencesManager.isReducedMotion()
        val scale = PreferencesManager.getFontScale()
        if (root is ViewGroup) scaleText(root, scale, hc)
        // Reduced motion: disable layout animations where possible
        if (rm) {
            root?.animate()?.cancel()
        }
        // High contrast hint via window background overlay not feasible globally without theme swap;
        // we apply stronger text alpha on key text views.
    }

    private fun scaleText(vg: ViewGroup, scale: Float, highContrast: Boolean) {
        for (i in 0 until vg.childCount) {
            val v = vg.getChildAt(i)
            if (v is TextView) {
                val base = v.tag as? Float ?: run { v.tag = v.textSize / v.resources.displayMetrics.scaledDensity; v.tag as Float }
                v.textSize = base * scale
                if (highContrast) v.alpha = 1f
            } else if (v is ViewGroup) scaleText(v, scale, highContrast)
        }
    }

    fun showToast(ctx: Context, msg: String) {
        android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_SHORT).show()
    }
}
