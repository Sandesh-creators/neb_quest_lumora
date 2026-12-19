// Game ViewModel for educational mini-games
// Manages game state, scoring, and session tracking

import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.domain.model.GameSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Game UI State
data class GameState(
    val gameSession: GameSession?,
    val score: Int = 0,
    val isPlaying: Boolean = false,
    val isGameOver: Boolean = false,
    val showResults: Boolean = false,
    val finalScore: Int = 0,
    val timeRemaining: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

// Game user intent
sealed interface GameIntent {
    data class StartGame(val gameType: String) : GameIntent
    data class UpdateScore(val points: Int) : GameIntent
    data class AnswerQuestion(val isCorrect: Boolean) : GameIntent
    data class PauseGame : GameIntent
    data class ResumeGame : GameIntent
    data class RetryGame : GameIntent
    data class EndGame : GameIntent
}

// Game effect
sealed interface GameEffect {
    data class NavigateToResults : GameEffect
    data class UpdateScoreDisplay : GameEffect
    data class ShowToast : GameEffect
}

// Game ViewModel
class GameViewModel(
    private val repository: LearningRepository = LearningRepositoryImpl(
        databaseProvider = DatabaseProvider.getInstance(),
        onboardingDataSource = OnboardingDataSource(),
        progressDataSource = ProgressDataSource()
    )
) : ObservableViewModel() {

    private val _state = MutableStateFlow(GameState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    init {
        // Game starts in idle state
    }

    /** Start a new game session */
    fun handleIntent(intent: GameIntent) {
        when (intent) {
            is GameIntent.StartGame -> {
                val session = repository.startGame(intent.gameType)
                _state.value = _state.value.copy(
                    gameSession = session,
                    isPlaying = true,
                    score = 0
                )
            }
            is GameIntent.UpdateScore -> {
                val current = _state.value
                _state.value = current.copy(
                    score = current.score + intent.points
                )
                emitEffect(GameEffect.UpdateScoreDisplay)
            }
            is GameIntent.AnswerQuestion -> {
                // Update game state based on answer correctness
                if (intent.isCorrect) {
                    _state.value = _state.value.copy(
                        score = _state.value.score + 10
                    )
                }
                // Could also track streaks, etc.
            }
            is GameIntent.RetryGame -> {
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isGameOver = false,
                    showResults = false,
                    score = 0
                )
                // Restart game after short delay
                // In full impl, restart the game session
            }
            is GameIntent.EndGame -> {
                repository.completeGameSession(
                    _state.value.gameSession!!
                )
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isGameOver = true,
                    showResults = true,
                    finalScore = _state.value.score
                )
            }
        }
    }
}