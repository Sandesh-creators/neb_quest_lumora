package com.lumora.learning

import android.content.Context
import android.content.SharedPreferences

object PreferencesManager {
    private const val PREFS_NAME = "lumora_prefs"
    private const val KEY_TTS_ENABLED = "tts_enabled"
    private const val KEY_THEME_DARK = "theme_dark"
    private const val KEY_HIGH_CONTRAST = "high_contrast"
    private const val KEY_REDUCED_MOTION = "reduced_motion"
    private const val KEY_FONT_SCALE = "font_scale"
    private const val KEY_LINE_SPACING = "line_spacing"
    private const val KEY_LETTER_SPACING = "letter_spacing"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        if (!::prefs.isInitialized) {
            prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun isTtsEnabled(): Boolean = prefs.getBoolean(KEY_TTS_ENABLED, false)
    fun setTtsEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_TTS_ENABLED, enabled).apply()

    fun isDarkMode(): Boolean = prefs.getBoolean(KEY_THEME_DARK, false)
    fun setDarkMode(enabled: Boolean) = prefs.edit().putBoolean(KEY_THEME_DARK, enabled).apply()

    fun isHighContrast(): Boolean = prefs.getBoolean(KEY_HIGH_CONTRAST, false)
    fun setHighContrast(enabled: Boolean) = prefs.edit().putBoolean(KEY_HIGH_CONTRAST, enabled).apply()

    fun isReducedMotion(): Boolean = prefs.getBoolean(KEY_REDUCED_MOTION, false)
    fun setReducedMotion(enabled: Boolean) = prefs.edit().putBoolean(KEY_REDUCED_MOTION, enabled).apply()

    fun getFontScale(): Float = prefs.getFloat(KEY_FONT_SCALE, 1.0f)
    fun setFontScale(v: Float) = prefs.edit().putFloat(KEY_FONT_SCALE, v).apply()

    fun getLineSpacing(): Float = prefs.getFloat(KEY_LINE_SPACING, 1.0f)
    fun setLineSpacing(v: Float) = prefs.edit().putFloat(KEY_LINE_SPACING, v).apply()

    fun getLetterSpacing(): Float = prefs.getFloat(KEY_LETTER_SPACING, 0f)
    fun setLetterSpacing(v: Float) = prefs.edit().putFloat(KEY_LETTER_SPACING, v).apply()

    // --- session / role ---
    fun setSession(accessToken: String?, refreshToken: String?, userId: String?, email: String?, role: String?, name: String?, approval: String?) {
        prefs.edit()
            .putString("access_token", accessToken)
            .putString("refresh_token", refreshToken)
            .putString("user_id", userId)
            .putString("user_email", email)
            .putString("user_role", role)
            .putString("user_name", name)
            .putString("approval_status", approval)
            .apply()
    }

    fun getAccessToken(): String? = prefs.getString("access_token", null)
    fun getRefreshToken(): String? = prefs.getString("refresh_token", null)
    fun getUserId(): String? = prefs.getString("user_id", null)
    fun getUserEmail(): String? = prefs.getString("user_email", null)
    fun getUserRole(): String? = prefs.getString("user_role", null)
    fun getUserName(): String? = prefs.getString("user_name", null)
    fun getApprovalStatus(): String? = prefs.getString("approval_status", null)
    fun isLoggedIn(): Boolean = !getAccessToken().isNullOrBlank() && !getUserId().isNullOrBlank()

    fun clearSession() {
        prefs.edit()
            .remove("access_token").remove("refresh_token").remove("user_id")
            .remove("user_email").remove("user_role").remove("user_name").remove("approval_status")
            .apply()
    }
}
