// Domain model representing a single learning lesson
// Supports interactive elements, audio, and knowledge checks

import com.inclusivelearning.platform.core.colors.*
import com.inclusivelearning.platform.core.typography.*

data class Lesson(
    /** Unique identifier for the lesson */
    val id: String,
    
    /** Human-readable title displayed in the UI */
    val title: String,
    
    /** Human-readable description/subtitle */
    val subtitle: String,
    
    /** Subject category (Mathematics, Physics, Chemistry, etc.) */
    val subject: Subject,
    
    /** Difficulty level for progressive learning */
    val difficulty: DifficultyLevel,
    
    /** Estimated completion time in minutes */
    val estimatedDuration: Int,
    
    /** Brief explanation of the concept */
    val explanation: String,
    
    /** Optional audio URL for text-to-speech support */
    val audioUrl: String?,
    
    /** Illustrated concept visual identifier */
    val illustration: String?,  // Could be a vector drawable reference or URL
    
    /** Step-by-step learning points */
    val steps: List<LearningStep>,
    
    /** Embedded knowledge check questions */
    val knowledgeChecks: List<KnowledgeCheck>,
    
    /** Completion status */
    val isCompleted: Boolean = false,
    
    /** Progress percentage (0.0 to 1.0) */
    val progress: Float = 0f
)

// Subject identifiers for the platform
enum class Subject {
    Mathematics,
    Physics,
    Chemistry,
    Biology,
    History,
    Geography
    
    /** Get the accent color for this subject */
    val accentColor: Int
        get() = when (this) {
            Subject.Mathematics -> MathOrange.first
            Subject.Physics -> PhysicsBlue.first
            Subject.Chemistry -> ChemistryPurple.first
            Subject.Biology -> GentleGreen.first
            Subject.History -> WarmOrange.first
            Subject.Geography -> WarmOrange.first
        }
    
    /** Get the background gradient/tint for this subject */
    val backgroundTint: Int
        get() = when (this) {
            Subject.Mathematics -> (MathOrange.first + Color(0xFFFFFFFF)).compositeOver(FloatXf = 0.3f)
            Subject.Physics -> (PhysicsBlue.first + Color(0xFFFFFFFF)).compositeOver(FloatXf = 0.3f)
            Subject.Chemistry -> (ChemistryPurple.first + Color(0xFFFFFFFF)).compositeOver(FloatXf = 0.3f)
            Subject.Biology -> (GentleGreen.first + Color(0xFFFFFFFF)).compositeOver(FloatXf = 0.3f)
            Subject.History -> (WarmOrange.first + Color(0xFFFFFFFF)).compositeOver(FloatXf = 0.3f)
            Subject.Geography -> (WarmOrange.first + Color(0xFFFFFFFF)).compositeOver(FloatXf = 0.3f)
        }
}

// Difficulty levels for progressive learning
enum class DifficultyLevel {
    Beginner,
    Intermediate,
    Advanced,
    Expert
    
    /** Human-readable display name */
    val displayName: String
        get() = when (this) {
            DifficultyLevel.Beginner -> "Beginner"
            DifficultyLevel.Intermediate -> "Intermediate"
            DifficultyLevel.Advanced -> "Advanced"
            DifficultyLevel.Expert -> "Expert"
        }
    
    /** Color associated with difficulty level */
    val difficultyColor: Int
        get() = when (this) {
            DifficultyLevel.Beginner -> GentleGreen.first
            DifficultyLevel.Intermediate -> Warning
            DifficultyLevel.Advanced -> MutedRed.first
            DifficultyLevel.Expert -> _calmingBackground.first
        }
}

// Knowledge check question embedded within a lesson
data class KnowledgeCheck(
    /** Unique identifier for the question */
    val id: String,
    
    /** The question text */
    val question: String,
    
    /** Multiple choice options (for multiple choice questions) */
    val options: List<String>? = null,
    
    /** True/False flag (for true/false questions) */
    val isTrueFalse: Boolean = false,
    
    /** The correct answer index or true/false */
    val correctAnswer: Int,
    
    /** Explanation shown after answering */
    val explanation: String,
    
    /** Whether this question has been answered */
    val isAnswered: Boolean = false,
    
    /** Whether the answer was correct */
    val wasCorrect: Boolean? = null
)

// A single step in a lesson's step-by-step learning path
data class LearningStep(
    /** Step identifier */
    val id: String,
    
    /** Step title/display text */
    val title: String,
    
    /** Step description or content */
    val description: String?,
    
    /** Whether this step contains an interactive element */
    val isInteractive: Boolean = false,
    
    /** Optional interactive content key */
    val interactiveContent: String? = null,
    
    /** Step estimated time in minutes */
    val estimatedTime: Int = 5
)