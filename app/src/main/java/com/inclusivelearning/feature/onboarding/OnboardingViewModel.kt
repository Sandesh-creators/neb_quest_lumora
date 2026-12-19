// Onboarding ViewModel for the Inclusive Learning Platform
// Manages onboarding flow and saves user preferences

import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager
import com.inclusivelearning.platform.data.repository.LearningRepository
import com.inclusivelearning.platform.domain.model.OnboardingPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

// Onboarding UI State
data class OnboardingState(
    val currentStep: Int = 1,
    val selectedSubjects: List<String> = emptyList(),
    val textSize: String = "medium",
    val lineSpacing: String = "normal",
    val letterSpacing: String = "normal",
    val themeMode: String = "system_default",
    val textToSpeech: Boolean = false,
    val highContrast: Boolean = false,
    val isCompleted: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

// Onboarding user intent
sealed interface OnboardingIntent {
    data class SelectSubject(val subject: String) : OnboardingIntent
    data class NextStep : OnboardingIntent
    data class PreviousStep : OnboardingIntent
    data class ToggleTextToSpeech : OnboardingIntent
    data class ToggleHighContrast : OnboardingIntent
    data class SelectTextSize(val size: String) : OnboardingIntent
    data class SelectLineSpacing(val spacing: String) : OnboardingIntent
    data class SelectLetterSpacing(val spacing: String) : OnboardingIntent
    data class CompleteOnboarding : OnboardingIntent
    data class SkipOnboarding : OnboardingIntent
}

// Onboarding effect
sealed interface OnboardingEffect {
    data class NavigateToDashboard : OnboardingEffect
    data class ShowToast(val message: String) : OnboardingEffect
    data class UpdatePreferences : OnboardingEffect
}

// Onboarding ViewModel
class OnboardingViewModel(
    private val repository: LearningRepository = LearningRepositoryImpl(
        databaseProvider = DatabaseProvider.getInstance(),
        onboardingDataSource = OnboardingDataSource(),
        progressDataSource = ProgressDataSource()
    )
) : ObservableViewModel() {

    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    init {
        // Check if onboarding was already completed
        if (repository.getOnboardingStatus()) {
            // Already completed, skip to dashboard
            _state.value = _state.value.copy(currentStep = 6, isCompleted = true)
        }
    }

    /** Handle user intent from onboarding UI */
    fun handleIntent(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.SelectSubject -> {
                // Update selected subjects
                // In a full implementation, track selections per step
                emitEffect(OnboardingEffect.UpdatePreferences)
            }
            is OnboardingIntent.NextStep -> {
                val current = _state.value.currentStep
                if (current < 6) {
                    _state.value = _state.value.copy(currentStep = current + 1)
                } else {
                    completeOnboarding()
                }
            }
            is OnboardingIntent.PreviousStep -> {
                val current = _state.value.currentStep
                if (current > 1) {
                    _state.value = _state.value.copy(currentStep = current - 1)
                }
            }
            is OnboardingIntent.ToggleTextToSpeech -> {
                val current = _state.value.textToSpeech
                _state.value = _state.value.copy(textToSpeech = !current)
                emitEffect(OnboardingEffect.UpdatePreferences)
            }
            is OnboardingIntent.ToggleHighContrast -> {
                val current = _state.value.highContrast
                _state.value = _state.value.copy(highContrast = !current)
                emitEffect(OnboardingEffect.UpdatePreferences)
            }
            is OnboardingIntent.SelectTextSize -> {
                _state.value = _state.value.copy(textSize = intent.size)
                emitEffect(OnboardingEffect.UpdatePreferences)
            }
            is OnboardingIntent.SelectLineSpacing -> {
                _state.value = _state.value.copy(lineSpacing = intent.spacing)
                emitEffect(OnboardingEffect.UpdatePreferences)
            }
            is OnboardingIntent.SelectLetterSpacing -> {
                _state.value = _state.value.copy(letterSpacing = intent.spacing)
                emitEffect(OnboardingEffect.UpdatePreferences)
            }
            is OnboardingIntent.CompleteOnboarding -> {
                completeOnboarding()
            }
            is OnboardingIntent.SkipOnboarding -> {
                skipOnboarding()
            }
        }
    }

    /** Complete onboarding and save preferences */
    private fun completeOnboarding() {
        val current = _state.value

        val preferences = OnboardingPreferences(
            selectedSubjects = /* map selected subjects */,
            textSize = current.textSize,
            lineSpacing = current.lineSpacing,
            letterSpacing = current.letterSpacing,
            themeMode = current.themeMode,
            textToSpeechEnabled = current.textToSpeech,
            highContrast = current.highContrast
        )

        repository.completeOnboarding(preferences)

        // Mark onboarding as completed locally
        _state.value = _state.value.copy(isCompleted = true)

        // Navigate to dashboard via effect
        emitEffect(OnboardingEffect.NavigateToDashboard)
    }

    /** Skip onboarding and go straight to dashboard */
    private fun skipOnboarding() {
        repository.completeOnboarding(OnboardingPreferences(
            selectedSubjects = listOf(Subject.Mathematics),
            textSize = "medium",
            lineSpacing = "normal",
            letterSpacing = "normal",
            themeMode = "system_default",
            textToSpeechEnabled = false,
            highContrast = false
        ))

        _state.value = _state.value.copy(isCompleted = true)
        emitEffect(OnboardingEffect.NavigateToDashboard)
    }
}