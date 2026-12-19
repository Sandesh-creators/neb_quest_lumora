// Domain model representing a quiz question and results
// Supports multiple choice and true/false question types

import com.inclusivelearning.platform.core.colors.*
import com.inclusivelearning.platform.core.typography.*

data class QuizQuestion(
    /** Unique identifier for the question */
    val id: String,
    
    /** The question text */
    val question: String,
    
    /** Question type */
    val questionType: QuestionType,
    
    /** Multiple choice options (null for true/false) */
    val options: List<String>?,
    
    /** True/False flag */
    val isTrueFalse: Boolean,
    
    /** The correct answer */
    val correctAnswer: Int,  // Index for options, 0/1 for true/false
    
    /** Explanation shown after answering */
    val explanation: String,
    
    /** Hint text for when student struggles */
    val hint: String?,
    
    /** Point value for correct answer */
    val points: Int = 10
    
    /** Whether this question has been answered */
    val isAnswered: Boolean = false,
    
    /** Whether the answer was correct */
    val wasCorrect: Boolean? = null
)

enum class QuestionType {
    MultipleChoice,
    TrueFalse,
    FillInTheBlank,
    Matching
    
    /** Human-readable display name */
    val displayName: String
        get() = when (this) {
            QuestionType.MultipleChoice -> "Multiple Choice"
            QuestionType.TrueFalse -> "True/False"
            QuestionType.FillInTheBlank -> "Fill in the Blank"
            QuestionType.Matching -> "Matching"
        }
}

data class QuizAttempt(
    /** Unique identifier for this attempt */
    val id: String,
    
    /** The quiz question this attempt is for */
    val question: QuizQuestion,
    
    /** The student's selected answer */
    val selectedAnswer: Int?,  // Index or 0/1 for true/false
    
    /** Whether the attempt was correct */
    val isCorrect: Boolean,
    
    /** Timestamp of the attempt */
    val timestamp: Long = System.currentTimeMillis(),
    
    /** Whether the student used a hint */
    val usedHint: Boolean = false
)

data class QuizResult(
    /** Total questions in the quiz */
    val totalQuestions: Int,
    
    /** Questions answered correctly */
    val correctAnswers: Int,
    
    /** Questions answered incorrectly */
    val incorrectAnswers: Int,
    
    /** Percentage score */
    val percentage: Float,
    
    /** Total points earned */
    val totalPoints: Int,
    
    /** Performance feedback message */
    val feedback: String,
    
    /** Per-question results */
    val questionResults: List<QuizAttempt>
)