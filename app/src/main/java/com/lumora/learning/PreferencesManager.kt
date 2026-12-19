package com.lumora.learning

import android.content.Context
import android.content.SharedPreferences

object PreferencesManager {
    private const val PREFS_NAME = "lumora_prefs"
    private const val KEY_TTS_ENABLED = "tts_enabled"
    private const val KEY_THEME_DARK = "theme_dark"
    private const val KEY_HIGH_CONTRAST = "high_contrast"
    private const val KEY_REDUCED_MOTION = "reduced_motion"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isTtsEnabled(): Boolean = prefs.getBoolean(KEY_TTS_ENABLED, false)
    fun setTtsEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_TTS_ENABLED, enabled).apply()

    fun isDarkMode(): Boolean = prefs.getBoolean(KEY_THEME_DARK, false)
    fun setDarkMode(enabled: Boolean) = prefs.edit().putBoolean(KEY_THEME_DARK, enabled).apply()

    fun isHighContrast(): Boolean = prefs.getBoolean(KEY_HIGH_CONTRAST, false)
    fun setHighContrast(enabled: Boolean) = prefs.edit().putBoolean(KEY_HIGH_CONTRAST, enabled).apply()

    fun isReducedMotion(): Boolean = prefs.getBoolean(KEY_REDUCED_MOTION, false)
    fun setReducedMotion(enabled: Boolean) = prefs.edit().putBoolean(KEY_REDUCED_MOTION, enabled).apply()
}
