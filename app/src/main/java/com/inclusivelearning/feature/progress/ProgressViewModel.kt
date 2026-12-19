// Progress ViewModel for tracking learning achievements
// Manages progress data and achievement visualization

import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.domain.model.UserProgress
import com.inclusivelearning.platform.domain.model.SubjectProgress
import com.inclusivelearning.platform.domain.model.LearningAchievement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Progress UI State
data class ProgressState(
    val userProgress: UserProgress = UserProgress(),
    val subjectProgresses: List<SubjectProgress> = emptyList(),
    val unlockedAchievements: List<LearningAchievement> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val showAchievementPopup: Boolean = false,
    val selectedAchievement: LearningAchievement? = null
)

// Progress user intent
sealed interface ProgressIntent {
    data class LoadProgress : ProgressIntent
    data class RefreshProgress : ProgressIntent
    data class UnlockAchievement(val achievement: LearningAchievement) : ProgressIntent
    data class DismissAchievementPopup : ProgressIntent
}

// Progress effect
sealed interface ProgressEffect {
    data class ShowAchievementPopup(val achievement: LearningAchievement) : ProgressEffect
    data class NavigateToSettings : ProgressEffect
    data class ShowToast(val message: String) : ProgressEffect
}

// Progress ViewModel
class ProgressViewModel(
    private val repository: LearningRepository = LearningRepositoryImpl(
        databaseProvider = DatabaseProvider.getInstance(),
        onboardingDataSource = OnboardingDataSource(),
        progressDataSource = ProgressDataSource()
    )
) : ObservableViewModel() {

    private val _state = MutableStateFlow(ProgressState())
    val state: StateFlow<ProgressState> = _state.asStateFlow()

    init {
        loadProgressData()
    }

    /** Load all progress data from repository */
    private fun loadProgressData() {
        emitLoadingState()

        val progressCoroutine = repository.getCurrentProgress()
            .catch { exception ->
                emitErrorState("Failed to load progress: ${exception.message}")
                UserProgress()
            }

        val subjectsCoroutine = repository.getAllSubjectProgress()
            .catch { exception ->
                emitErrorState("Failed to load subject progress: ${exception.message}")
                emptyList()
            }

        val achievementsCoroutine = fetchAchievements()
            .catch { exception ->
                emitErrorState("Failed to load achievements: ${exception.message}")
                emptyList()
            }

        launch {
            val progress = progressCoroutine
            val subjects = subjectsCoroutine
            val achievements = achievementsCoroutine

            val newState = ProgressState(
                userProgress = progress,
                subjectProgresses = subjects,
                unlockedAchievements = achievements
            )

            _state.value = newState
        }
    }

    /** Emit loading state */
    private fun emitLoadingState() {
        _state.value = _state.value.copy(isLoading = true)
    }

    /** Emit error state */
    private fun emitErrorState(message: String) {
        _state.value = _state.value.copy(
            isLoading = false,
            errorMessage = message
        )
    }

    /** Fetch achievements from repository/datastore */
    private fun fetchAchievements(): List<LearningAchievement> {
        // In a full implementation, this would query the database
        // For now, return empty list or some default achievements
        return emptyList()
    }

    /** Handle user intent */
    fun handleIntent(intent: ProgressIntent) {
        when (intent) {
            is ProgressIntent.LoadProgress -> loadProgressData()
            is ProgressIntent.RefreshProgress -> loadProgressData()
            is ProgressIntent.UnlockAchievement -> {
                // Handle achievement unlock
                val current = _state.value
                if (current.unlockedAchievements.any { it.id == intent.achievement.id }) {
                    // Already unlocked
                    return
                }
                val updatedAchievements = current.unlockedAchievements + intent.achievement.id
                _state.value = _state.value.copy(
                    unlockedAchievements = updatedAchievements
                )
                emitEffect(ProgressEffect.ShowAchievementPopup(intent.achievement))
            }
            is ProgressIntent.DismissAchievementPopup -> {
                _state.value = _state.value.copy(
                    showAchievementPopup = false,
                    selectedAchievement = null
                )
            }
        }
    }
}