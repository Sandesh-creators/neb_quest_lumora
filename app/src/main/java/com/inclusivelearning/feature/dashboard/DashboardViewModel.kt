// Dashboard ViewModel following strict MVI architecture
// Provides UI state for the learning dashboard with unidirectional data flow

import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager
import com.inclusivelearning.platform.data.repository.LearningRepository
import com.inclusivelearning.platform.domain.model.UserProgress
import com.inclusivelearning.platform.domain.model.SubjectProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// Dashboard UI State - immutable data class for UI composition
data class DashboardState(
    val greeting: String = "Good morning, learner!",
    val completedLessons: Int = 0,
    val learningStreak: Int = 0,
    val totalPoints: Int = 0,
    val isLoading: Boolean = false,
    val isDataRefreshRequired: Boolean = false,
    val subjects: List<SubjectProgress> = emptyList(),
    val recentLessons: List<String> = emptyList(),
    val recommendedActivities: List<String> = emptyList()
)

// Dashboard user intent - actions that can be performed from the dashboard
sealed interface DashboardIntent {
    object Refresh : DashboardIntent  // Refresh dashboard data
    data class OpenSubject(val subjectId: String) : DashboardIntent
    data class ViewProgress : DashboardIntent
    data class OpenSettings : DashboardIntent
    data class StartNewLesson(val lessonId: String) : DashboardIntent
}

// Dashboard UI Effect - reactions to user actions
sealed interface DashboardEffect {
    data class NavigateToSubject(val subjectId: String) : DashboardEffect
    data class NavigateToProgress : DashboardEffect
    data class NavigateToSettings : DashboardEffect
    data class ShowToast(val message: String) : DashboardEffect
}

// Main ViewModel for the Dashboard screen
class DashboardViewModel(
    private val repository: LearningRepository = LearningRepositoryImpl(
        databaseProvider = DatabaseProvider.getInstance(),
        onboardingDataSource = OnboardingDataSource(),
        progressDataSource = ProgressDataSource()
    )
) : ObservableViewModel() {

    // StateFlow for immutable UI state
    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    // InitializeViewModel - load data when ViewModel is created
    init {
        loadDashboardData()
    }

    /** Load all dashboard data from repository */
    private fun loadDashboardData() {
        emitLoadingState()

        // Load user progress asynchronously
        val progressCoroutine = repository.getCurrentProgress()
            .onTimeout {
                // Handle timeout - show stale data or error
            }.catch { exception ->
                // Log error but don't crash
                emitErrorState("Failed to load progress")
            }

        // Load subject progress
        val subjectsCoroutine = repository.getAllSubjectProgress()
            .catch { exception ->
                emitErrorState("Failed to load subject progress: ${exception.message}")
                emptyList()
            }

        // Load daily stats
        val dailyStatsCoroutine = repository.getDailyStats()
            .catch { exception ->
                emitErrorState("Failed to load daily stats: ${exception.message}")
                DailyLearningStats(date = "", streakState = StreakState.Reset)
            }

        // Combine all data and emit final state
        launch {
            val progress = progressCoroutine
            val subjects = subjectsCoroutine
            val stats = dailyStatsCoroutine

            val newState = DashboardState(
                completedLessons = progress.totalLessonsCompleted,
                learningStreak = progress.learningStreak,
                totalPoints = progress.totalPoints,
                subjects = subjects,
                recentLessons = extractRecentLessonIds(subjects),
                recommendedActivities = generateRecommendations(subjects, stats)
            )

            _state.value = newState
        }
    }

    /** Emit loading state while data is being fetched */
    private fun emitLoadingState() {
        _state.value = _state.value.copy(isLoading = true)
    }

    /** Emit error state with message */
    private fun emitErrorState(message: String) {
        _state.value = _state.value.copy(
            isLoading = false,
            isDataRefreshRequired = true
        )
        // In a full implementation, this would emit a toast via effect
    }

    /** Extract recent lesson IDs from subject progress */
    private fun extractRecentLessonIds(subjects: List<SubjectProgress>): List<String> {
        val recent = subjects
            .flatten { it.completedLessons }
            .takeLast(5)  // Last 5 completed lessons
            .toList()
        return recent
    }

    /** Generate personalized recommendations based on progress */
    private fun generateRecommendations(
        subjects: List<SubjectProgress>,
        stats: DailyLearningStats
    ): List<String> {
        val recommendations = mutableListOf<String>()

        // Check for subjects with low progress and recommend them
        val lowProgressSubjects = subjects.filter { it.progressPercentage < 0.5 }
        if (lowProgressSubjects.isNotEmpty()) {
            recommendations.add("Try ${lowProgressSubjects.first().subject.displayName} practice")
        }

        // Check for learning streak and encourage maintenance
        if (stats.streakState == StreakState.Maintaining) {
            recommendations.add("Keep up the great streak!")
        }

        // General encouragement
        recommendations.add("Try a new lesson today!")

        return recommendations
    }

    /** Handle dashboard user intents */
    fun handleIntent(intent: DashboardIntent) {
        when (intent) {
            is DashboardIntent.Refresh -> loadDashboardData()
            is DashboardIntent.OpenSubject -> {
                // Navigate to subject screen
                // Effect would be handled by the UI layer
            }
            is DashboardIntent.ViewProgress -> {
                // Navigate to progress screen
            }
            is DashboardIntent.OpenSettings -> {
                // Navigate to settings
            }
            is DashboardIntent.StartNewLesson -> {
                // Navigate to lesson screen
            }
        }
    }
}

// Base class for ViewModels that expose state as StateFlow
abstract class ObservableViewModel {
    protected val _effects = MutableStateFlow(emptyList<Any>())
    val effects: StateFlow<List<Any>> = _effects.asStateFlow()

    protected fun emitEffect(effect: Any) {
        // Collect effects and handle navigation/toasts
        // This maintains separation between ViewModel and Compose UI
        val current = _effects.value
        _effects.value = listOf(current.lastOrNull(), effect).filter { it != null }
    }
}