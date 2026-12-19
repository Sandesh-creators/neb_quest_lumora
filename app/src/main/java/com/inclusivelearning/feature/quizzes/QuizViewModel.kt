// Quiz ViewModel following MVI architecture
// Manages quiz state, answers, and feedback

import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.domain.model.QuizQuestion
import com.inclusivelearning.platform.domain.model.QuizAttempt
import com.inclusivelearning.platform.domain.model.QuizResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Quiz UI State - immutable state for quiz composition
data class QuizState(
    val question: QuizQuestion?,
    val currentQuestionIndex: Int = 0,
    val totalQuestions: Int = 0,
    val score: Int = 0,
    val isAnswered: Boolean = false,
    val isCorrect: Boolean? = null,
    val showFeedback: Boolean = false,
    val feedbackMessage: String = "",
    val remainingTime: Int = 30,
    val isQuizCompleted: Boolean = false,
    val canRetry: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

// Quiz user intent
sealed interface QuizIntent {
    data class LoadQuiz(val lessonId: String) : QuizIntent
    data class SelectAnswer(val answerIndex: Int) : QuizIntent
    data class SelectTrue : QuizIntent
    data class SelectFalse : QuizIntent
    data class SkipQuestion : QuizIntent
    data class RetryQuiz : QuizIntent
    data class SubmitQuiz : QuizIntent
}

// Quiz effect
sealed interface QuizEffect {
    data class NavigateToResults : QuizEffect
    data class ShowFeedback(val isCorrect: Boolean, val message: String) : QuizEffect
    data class UpdateTimer : QuizEffect
    data class NavigateBack : QuizEffect
    data class ShowToast(val message: String) : QuizEffect
}

// Quiz ViewModel
class QuizViewModel(
    private val repository: LearningRepository = LearningRepositoryImpl(
        databaseProvider = DatabaseProvider.getInstance(),
        onboardingDataSource = OnboardingDataSource(),
        progressDataSource = ProgressDataSource()
    ),
    private val lessonId: String
) : ObservableViewModel() {

    private val _state = MutableStateFlow(QuizState())
    val state: StateFlow<QuizState> = _state.asStateFlow()

    init {
        // Load quiz when ViewModel is created
        loadQuiz()
    }

    /** Load quiz questions for the specified lesson */
    private fun loadQuiz() {
        emitLoadingState()

        val questionCoroutine = repository.startQuiz(lessonId)
            .catch { exception ->
                emitErrorState("Failed to load quiz: ${exception.message}")
                QuizQuestion(
                    id = "",
                    question = "Error loading quiz questions",
                    questionType = QuizQuestion.QuestionType.MultipleChoice,
                    options = null,
                    isTrueFalse = false,
                    correctAnswer = 0,
                    explanation = "Please try again later.",
                    hint = null,
                    points = 10
                )
            }

        launch {
            val question = questionCoroutine
            val totalQuestions = repository.getQuizResults(lessonId)?.totalQuestions ?: 1

            val newState = QuizState(
                question = question,
                totalQuestions = totalQuestions,
                remainingTime = 30,
                isQuizCompleted = totalQuestions <= 0
            )

            _state.value = newState
        }
    }

    /** Handle user answer selection */
    fun handleIntent(intent: QuizIntent) {
        when (intent) {
            is QuizIntent.LoadQuiz -> {
                lessonId = intent.lessonId
                loadQuiz()
            }
            is QuizIntent.SelectAnswer -> {
                val currentState = _state.value
                val question = currentState.question

                if (question == null || currentState.isAnswered) return

                // Determine if the selected answer is correct
                val isCorrect = when (question.questionType) {
                    QuizQuestion.QuestionType.MultipleChoice -> {
                        intent.answerIndex == question.correctAnswer
                    }
                    QuizQuestion.QuestionType.TrueFalse -> {
                        // For true/false, answerIndex 0 = true, 1 = false
                        intent.answerIndex <= 0 == question.correctAnswer == 0
                    }
                    else -> false
                }

                // Create quiz attempt record
                val attempt = QuizAttempt(
                    id = UUID.randomUUID().toString(),
                    question = question,
                    selectedAnswer = intent.answerIndex,
                    isCorrect = isCorrect
                )

                repository.submitQuizAnswer(attempt)

                // Determine feedback message
                val feedbackMessage = when (isCorrect) {
                    true -> "Correct! Great job."
                    false -> "${question.explanation}\nThe correct answer was: ${getAnswerText(question, intent.answerIndex)}"
                }

                // Evaluate state with feedback
                val newState = _state.value.copy(
                    isAnswered = true,
                    isCorrect = isCorrect,
                    showFeedback = true,
                    feedbackMessage = feedbackMessage,
                    remainingTime = 0
                )

                _state.value = newState

                // After short delay, navigate to results or next question
                // In a full implementation, use coroutine delay
            }
            is QuizIntent.SelectTrue -> {
                // Handle true selection
                handleIntent(QuizIntent.SelectAnswer(0))
            }
            is QuizIntent.SelectFalse -> {
                // Handle false selection
                handleIntent(QuizIntent.SelectAnswer(1))
            }
            is QuizIntent.SkipQuestion -> {
                // Move to next question or show results
                val currentState = _state.value
                if (currentState.currentQuestionIndex < currentState.totalQuestions - 1) {
                    // Load next question
                    loadQuiz()
                } else {
                    navigateToResults()
                }
            }
            is QuizIntent.RetryQuiz -> {
                loadQuiz()
            }
            is QuizIntent.SubmitQuiz -> {
                navigateToResults()
            }
        }
    }

    /** Get text representation of the correct answer */
    private fun getAnswerText(question: QuizQuestion, selectedIndex: Int): String {
        return when (question.questionType) {
            QuizQuestion.QuestionType.MultipleChoice -> {
                question.options?.getOrElse(selectedIndex, "unknown") ?: "unknown"
            }
            QuizQuestion.QuestionType.TrueFalse -> {
                selectedIndex == 0 ? "True" : "False"
            }
            else -> "unknown"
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

    /** Navigate to quiz results screen */
    private fun navigateToResults() {
        val currentState = _state.value
        val correctCount = /* calculate from attempts */ 0
        val totalCount = currentState.totalQuestions
        val percentage = if (totalCount > 0) (correctCount.toFloat() / totalCount * 100).coerceAtMost(100f) else 0f

        val resultState = QuizState(
            question = null,
            isQuizCompleted = true,
            canRetry = true,
            // Store result info
            feedbackMessage = when {
                percentage >= 80 -> "Excellent! You scored ${percentage.toInt()}%."
                percentage >= 50 -> "Good progress! You scored ${percentage.toInt()}%."
                else -> "Keep practicing! You scored ${percentage.toInt()}%."
            }
        )

        _state.value = resultState
        emitEffect(QuizEffect.NavigateToResults)
    }
}