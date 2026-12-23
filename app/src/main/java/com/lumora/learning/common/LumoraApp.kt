package com.lumora.learning.common

import android.app.Activity
import android.content.Context
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import com.lumora.learning.PreferencesManager
import java.util.Locale

object LumoraApp {
    fun applySavedTheme() {
        AppCompatDelegate.setDefaultNightMode(
            if (PreferencesManager.isDarkMode()) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    fun applyAccessibility(activity: Activity, root: View? = null) {
        AccessibilityStyler.apply(activity)
    }

    fun showToast(ctx: Context, msg: String) {
        android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_SHORT).show()
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024
        val gb = mb * 1024
        return when {
            bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun refreshTheme(activity: Activity) {
        AppCompatDelegate.setDefaultNightMode(
            if (PreferencesManager.isDarkMode()) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
        activity.recreate()
    }
}
