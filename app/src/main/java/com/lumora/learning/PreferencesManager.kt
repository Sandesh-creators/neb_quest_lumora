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
    private const val KEY_FONT_FAMILY = "font_family"
    private const val KEY_READER_TINT = "reader_tint"
    private const val KEY_READER_FONT = "reader_font"
    private const val KEY_READER_TEXT_SIZE = "reader_text_size"
    private const val KEY_READER_LINE_SPACING = "reader_line_spacing"
    private const val KEY_READER_LETTER_SPACING = "reader_letter_spacing"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        if (!::prefs.isInitialized) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun safePrefs(context: Context? = null): SharedPreferences {
        if (!::prefs.isInitialized && context != null) init(context)
        return prefs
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
    fun setFontScale(v: Float) = prefs.edit().putFloat(KEY_FONT_SCALE, v.coerceIn(0.85f, 1.6f)).apply()

    fun getLineSpacing(): Float = prefs.getFloat(KEY_LINE_SPACING, 1.0f)
    fun setLineSpacing(v: Float) = prefs.edit().putFloat(KEY_LINE_SPACING, v.coerceIn(0.8f, 1.8f)).apply()

    fun getLetterSpacing(): Float = prefs.getFloat(KEY_LETTER_SPACING, 0f)
    fun setLetterSpacing(v: Float) = prefs.edit().putFloat(KEY_LETTER_SPACING, v.coerceIn(0f, 0.15f)).apply()

    /** "lexend" (default) or "opendyslexic". */
    fun getFontFamily(): String = prefs.getString(KEY_FONT_FAMILY, "lexend") ?: "lexend"
    fun setFontFamily(v: String) = prefs.edit().putString(KEY_FONT_FAMILY, v).apply()

    /** Reader tint: light | sepia | dark | high_contrast */
    fun getReaderTint(): String = prefs.getString(KEY_READER_TINT, "light") ?: "light"
    fun setReaderTint(v: String) = prefs.edit().putString(KEY_READER_TINT, v).apply()

    /** Reader font: lexend | opendyslexic */
    fun getReaderFont(): String = prefs.getString(KEY_READER_FONT, "lexend") ?: "lexend"
    fun setReaderFont(v: String) = prefs.edit().putString(KEY_READER_FONT, v).apply()

    fun getReaderTextSize(): Float = prefs.getFloat(KEY_READER_TEXT_SIZE, 1.0f)
    fun setReaderTextSize(v: Float) = prefs.edit().putFloat(KEY_READER_TEXT_SIZE, v.coerceIn(0.85f, 1.6f)).apply()

    fun getReaderLineSpacing(): Float = prefs.getFloat(KEY_READER_LINE_SPACING, 1.0f)
    fun setReaderLineSpacing(v: Float) = prefs.edit().putFloat(KEY_READER_LINE_SPACING, v.coerceIn(0.8f, 1.9f)).apply()

    fun getReaderLetterSpacing(): Float = prefs.getFloat(KEY_READER_LETTER_SPACING, 0f)
    fun setReaderLetterSpacing(v: Float) = prefs.edit().putFloat(KEY_READER_LETTER_SPACING, v.coerceIn(0f, 0.12f)).apply()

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
