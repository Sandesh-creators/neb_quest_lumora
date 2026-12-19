// Settings ViewModel for accessibility and preference management
// Handles text customization, theme, and preference persistence

import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager
import com.inclusivelearning.platform.data.repository.LearningRepository
import com.inclusivelearning.platform.domain.model.AccessibilityPreferencesData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Settings UI State
data class SettingsState(
    val fontSize: Float = 16f,
    val fontFamily: String = "system-default",
    val lineSpacing: Float = 1.5f,
    val letterSpacing: Float = 0f,
    val contrastMode: Boolean = false,
    val reducedMotion: Boolean = false,
    val textToSpeechEnabled: Boolean = false,
    val highContrast: Boolean = false,
    val themeMode: String = "system_default",
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null
)

// Settings user intent
sealed interface SettingsIntent {
    data class UpdateFontSize(val size: Float) : SettingsIntent
    data class UpdateFontFamily(val family: String) : SettingsIntent
    data class UpdateLineSpacing(val spacing: Float) : SettingsIntent
    data class UpdateLetterSpacing(val spacing: Float) : SettingsIntent
    data class ToggleContrast : SettingsIntent
    data class ToggleReducedMotion : SettingsIntent
    data class ToggleTextToSpeech : SettingsIntent
    data class ToggleHighContrast : SettingsIntent
    data class SelectThemeMode(val mode: String) : SettingsIntent
    data class SavePreferences : SettingsIntent
    data class ResetPreferences : SettingsIntent
}

// Settings effect
sealed interface SettingsEffect {
    data class ShowToast(val message: String) : SettingsEffect
    data class NavigateBack : SettingsEffect
}

// Settings ViewModel
class SettingsViewModel(
    private val repository: LearningRepository = LearningRepositoryImpl(
        databaseProvider = DatabaseProvider.getInstance(),
        onboardingDataSource = OnboardingDataSource(),
        progressDataSource = ProgressDataSource()
    )
) : ObservableViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        // Load current preferences onViewModel creation
        loadCurrentPreferences()
    }

    /** Load current accessibility preferences */
    private fun loadCurrentPreferences() {
        val currentPrefs = AccessibilityManager.getAccessibilityPreferences()
        _state.value = _state.value.copy(
            fontSize = currentPrefs.fontSize,
            fontFamily = currentPrefs.fontFamily,
            lineSpacing = currentPrefs.lineSpacing,
            letterSpacing = currentPrefs.letterSpacing,
            contrastMode = currentPrefs.contrastMode,
            reducedMotion = currentPrefs.reducedMotion,
            textToSpeechEnabled = currentPrefs.textToSpeechEnabled,
            highContrast = currentPrefs.highContrast,
            themeMode = currentPrefs.themeMode
        )
    }

    /** Handle user intent from settings screen */
    fun handleIntent(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.UpdateFontSize -> {
                _state.value = _state.value.copy(fontSize = intent.size)
            }
            is SettingsIntent.UpdateFontFamily -> {
                _state.value = _state.value.copy(fontFamily = intent.family)
            }
            is SettingsIntent.UpdateLineSpacing -> {
                _state.value = _state.value.copy(lineSpacing = intent.spacing)
            }
            is SettingsIntent.UpdateLetterSpacing -> {
                _state.value = _state.value.copy(letterSpacing = intent.spacing)
            }
            is SettingsIntent.ToggleContrast -> {
                val current = _state.value.contrastMode
                _state.value = _state.value.copy(contrastMode = !current)
            }
            is SettingsIntent.ToggleReducedMotion -> {
                val current = _state.value.reducedMotion
                _state.value = _state.value.copy(reducedMotion = !current)
                // Apply reduced motion immediately
                AccessibilityManager.savePreferences(
                    fontSize = _state.value.fontSize,
                    fontFamily = _state.value.fontFamily,
                    lineSpacing = _state.value.lineSpacing,
                    letterSpacing = _state.value.letterSpacing,
                    contrastMode = _state.value.contrastMode,
                    reducedMotion = !current,
                    textToSpeechEnabled = _state.value.textToSpeechEnabled,
                    highContrast = _state.value.highContrast
                )
            }
            is SettingsIntent.ToggleTextToSpeech -> {
                val current = _state.value.textToSpeechEnabled
                _state.value = _state.value.copy(textToSpeechEnabled = !current)
            }
            is SettingsIntent.ToggleHighContrast -> {
                val current = _state.value.highContrast
                _state.value = _state.value.copy(highContrast = !current)
            }
            is SettingsIntent.SelectThemeMode -> {
                _state.value = _state.value.copy(themeMode = intent.mode)
            }
            is SettingsIntent.SavePreferences -> savePreferences()
            is SettingsIntent.ResetPreferences -> resetPreferences()
        }
    }

    /** Save all accessibility preferences to DataStore */
    private fun savePreferences() {
        _state.value = _state.value.copy(isSaving = true)

        repository.updateAccessibilityPreferences(_state.value)

        // Save via AccessibilityManager
        AccessibilityManager.savePreferences(
            fontSize = _state.value.fontSize,
            fontFamily = _state.value.fontFamily,
            lineSpacing = _state.value.lineSpacing,
            letterSpacing = _state.value.letterSpacing,
            contrastMode = _state.value.contrastMode,
            reducedMotion = _state.value.reducedMotion,
            textToSpeechEnabled = _state.value.textToSpeechEnabled,
            highContrast = _state.value.highContrast
        )

        _state.value = _state.value.copy(
            isSaving = false,
            isSaved = true
        )

        // Auto-reset the saved flag after short delay
        // In full implementation, use coroutine delay
    }

    /** Reset all preferences to defaults */
    private fun resetPreferences() {
        _state.value = _state.value.copy(isSaving = true)

        AccessibilityManager.resetPreferences()

        _state.value = SettingsState(
            isSaving = false,
            isSaved = false,
            fontSize = 16f,
            fontFamily = "system-default",
            lineSpacing = 1.5f,
            letterSpacing = 0f,
            contrastMode = false,
            reducedMotion = false,
            textToSpeechEnabled = false,
            highContrast = false,
            themeMode = "system_default"
        )

        loadCurrentPreferences() // Reload after reset
        emitEffect(SettingsEffect.ShowToast("Preferences reset to defaults"))
    }
}