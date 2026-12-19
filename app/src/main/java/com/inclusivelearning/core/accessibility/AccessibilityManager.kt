// Accessibility manager for the Inclusive Learning Platform
// Handles text-to-speech, contrast, reduced motion, and preference persistence

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.preference.DataStore
import androidx.preference.PreferenceManager
import com.inclusivelearning.platform.R

// DataStore preferences key definitions
object AccessibilityPreferences {
    const val FONT_SIZE = "accessibility_font_size"
    const val FONT_FAMILY = "accessibility_font_family"
    const val LINE_SPACING = "accessibility_line_spacing"
    const val LETTER_SPACING = "accessibility_letter_spacing"
    const val CONTRAST_MODE = "accessibility_contrast_mode"
    const val REDUCED_MOTION = "accessibility_reduced_motion"
    const val TEXT_TO_SPEECH_ENABLED = "accessibility_tts_enabled"
    const val HIGH_CONTRAST = "accessibility_high_contrast"
}

// DataStore preferences container
data class AccessibilityPreferencesData(
    val fontSize: Float = 16f,
    val fontFamily: String = "system-default",
    val lineSpacing: Float = 1.5f,
    val letterSpacing: Float = 0f,
    val contrastMode: Boolean = false,
    val reducedMotion: Boolean = false,
    val textToSpeechEnabled: Boolean = false,
    val highContrast: Boolean = false
)

// Singleton accessibility manager
object AccessibilityManager {

    @Volatile
    private var _context: Context? = null
    val context: get() = _context!!

    @Volatile
    private var _preferences: AccessibilityPreferencesData = AccessibilityPreferencesData()
    val preferences: get() = _preferences

    val isReducedMotion: Boolean
        get() = _preferences.reducedMotion

    init {
        _context = context
        loadPreferences()
    }

    /** Load accessibility preferences from DataStore */
    private fun loadPreferences() {
        val dataStore = DataStore(
            name = "inclusive_learning_preferences",
            keySet = listOf(
                AccessibilityPreferences.FONT_SIZE,
                AccessibilityPreferences.FONT_FAMILY,
                AccessibilityPreferences.LINE_SPACING,
                AccessibilityPreferences.LETTER_SPACING,
                AccessibilityPreferences.CONTRAST_MODE,
                AccessibilityPreferences.REDUCED_MOTION,
                AccessibilityPreferences.TEXT_TO_SPEECH_ENABLED,
                AccessibilityPreferences.HIGH_CONTRAST
            )
        )

        val preferencesFlow = dataStore.dataFlow
            .map { it ?: emptyMap() }
            .map { mapOf(
                AccessibilityPreferences.FONT_SIZE to it[AccessibilityPreferences.FONT_SIZE]?.let { it.toFloat() } ?: 16f,
                AccessibilityPreferences.FONT_FAMILY to it[AccessibilityPreferences.FONT_FAMILY] ?: "system-default",
                AccessibilityPreferences.LINE_SPACING to it[AccessibilityPreferences.LINE_SPACING]?.let { it.toFloat() } ?: 1.5f,
                AccessibilityPreferences.LETTER_SPACING to it[AccessibilityPreferences.LETTER_SPACING]?.let { it.toFloat() } ?: 0f,
                AccessibilityPreferences.CONTRAST_MODE to it[AccessibilityPreferences.CONTRAST_MODE]?.let { it.toBoolean() } ?: false,
                AccessibilityPreferences.REDUCED_MOTION to it[AccessibilityPreferences.REDUCED_MOTION]?.let { it.toBoolean() } ?: false,
                AccessibilityPreferences.TEXT_TO_SPEECH_ENABLED to it[AccessibilityPreferences.TEXT_TO_SPEECH_ENABLED]?.let { it.toBoolean() } ?: false,
                AccessibilityPreferences.HIGH_CONTRAST to it[AccessibilityPreferences.HIGH_CONTRAST]?.let { it.toBoolean() } ?: false,
            )}

        val coroutineScope = rememberCoroutineScope()
        coroutineScope.launch {
            preferencesFlow.collect { newPreferences ->
                _preferences = newPreferences
            }
        }
    }

    /** Save accessibility preferences to DataStore */
    fun savePreferences(
        fontSize: Float?,
        fontFamily: String?,
        lineSpacing: Float?,
        letterSpacing: Float?,
        contrastMode: Boolean?,
        reducedMotion: Boolean?,
        textToSpeechEnabled: Boolean?,
        highContrast: Boolean?
    ) {
        val dataStore = DataStore(
            name = "inclusive_learning_preferences",
            keySet = listOf(
                AccessibilityPreferences.FONT_SIZE,
                AccessibilityPreferences.FONT_FAMILY,
                AccessibilityPreferences.LINE_SPACING,
                AccessibilityPreferences.LETTER_SPACING,
                AccessibilityPreferences.CONTRAST_MODE,
                AccessibilityPreferences.REDUCED_MOTION,
                AccessibilityPreferences.TEXT_TO_SPEECH_ENABLED,
                AccessibilityPreferences.HIGH_CONTRAST
            )
        )

        val updatedPreferences = AccessibilityPreferencesData(
            fontSize = fontSize ?: _preferences.fontSize,
            fontFamily = fontFamily ?: _preferences.fontFamily,
            lineSpacing = lineSpacing ?: _preferences.lineSpacing,
            letterSpacing = letterSpacing ?: _preferences.letterSpacing,
            contrastMode = contrastMode ?: _preferences.contrastMode,
            reducedMotion = reducedMotion ?: _preferences.reducedMotion,
            textToSpeechEnabled = textToSpeechEnabled ?: _preferences.textToSpeechEnabled,
            highContrast = highContrast ?: _preferences.highContrast
        )

        // Run blocking write on IO thread
        // In a real app, use lifecycle-aware coroutine scoping
        // DataStore.write blocking for simplicity in hackathon demo
        // Note: In production, prefer async with proper scoping
        dataStore.edit { editor ->
            editor[AccessibilityPreferences.FONT_SIZE] = updatedPreferences.fontSize.toString()
            editor[AccessibilityPreferences.FONT_FAMILY] = updatedPreferences.fontFamily
            editor[AccessibilityPreferences.LINE_SPACING] = updatedPreferences.lineSpacing.toString()
            editor[AccessibilityPreferences.LETTER_SPACING] = updatedPreferences.letterSpacing.toString()
            editor[AccessibilityPreferences.CONTRAST_MODE] = updatedPreferences.contrastMode.toString()
            editor[AccessibilityPreferences.REDUCED_MOTION] = updatedPreferences.reducedMotion.toString()
            editor[AccessibilityPreferences.TEXT_TO_SPEECH_ENABLED] = updatedPreferences.textToSpeechEnabled.toString()
            editor[AccessibilityPreferences.HIGH_CONTRAST] = updatedPreferences.highContrast.toString()
        }
    }

    /** Reset all preferences to defaults */
    fun resetPreferences() {
        savePreferences(
            fontSize = 16f,
            fontFamily = "system-default",
            lineSpacing = 1.5f,
            letterSpacing = 0f,
            contrastMode = false,
            reducedMotion = false,
            textToSpeechEnabled = false,
            highContrast = false
        )
    }
}