// Learning Repository mediating between data sources and domain layer
// Follows strict MVI architecture with unidirectional data flow

import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager
import com.inclusivelearning.platform.domain.model.KnowledgeCheck
import com.inclusivelearning.platform.domain.model.Lesson
import com.inclusivelearning.platform.domain.model.QuizAttempt
import com.inclusivelearning.platform.domain.model.QuizQuestion
import com.inclusivelearning.platform.domain.model.QuizResult
import com.inclusivelearning.platform.domain.model.Progress
import com.inclusivelearning.platform.domain.model.Subject
import com.inclusivelearning.platform.domain.model.SubjectProgress
import com.inclusivelearning.platform.domain.model.LearningStep
import com.inclusivelearning.platform.domain.model.DailyLearningStats
import com.inclusivelearning.platform.domain.usecase.*

// Interface for the learning repository
interface LearningRepository {

    // Onboarding and initial setup
    suspend fun completeOnboarding(preferences: OnboardingPreferences): Unit
    fun getOnboardingStatus(): Boolean  // Whether onboarding has been completed

    // Subject exploration
    fun getAvailableSubjects(): List<Subject>
    fun getSubjectProgress(subject: Subject): SubjectProgress
    fun getAllSubjectProgress(): Map<Subject, SubjectProgress>

    // Lesson engine
    fun getLesson(lessonId: String): Lesson
    fun getLessonsForSubject(subject: Subject): List<Lesson>
    fun markLessonCompleted(lessonId: String)
    fun getCompletedLessonsForSubject(subject: Subject): Set<String>

    // Quiz system
    fun startQuiz(lessonId: String): QuizQuestion?
    fun submitQuizAnswer(attempt: QuizAttempt)
    fun getQuizResults(lessonId: String): QuizResult?

    // Progress tracking
    fun updateProgress(progress: UserProgress)
    fun getCurrentProgress(): UserProgress
    fun getDailyStats(): DailyLearningStats

    // Games and activities
    fun startGame(gameType: String): GameSession?
    fun completeGameSession(session: GameSession)

    // Accessibility preferences
    fun getAccessibilityPreferences(): AccessibilityPreferencesData
    fun updateAccessibilityPreferences(preferences: AccessibilityPreferencesData)

    // Audio/text-to-speech support
    fun playAudio(audioUrl: String)
    fun stopAudio()
}

// Onboarding preferences data class
data class OnboardingPreferences(
    /** Selected subject interests */
    val selectedSubjects: List<Subject>,
    
    /** Text size preference */
    val textSize: Float,
    
    /** Line spacing preference */
    val lineSpacing: Float,
    
    /** Letter spacing preference */
    val letterSpacing: Float,
    
    /** Theme mode preference */
    val themeMode: String,
    
    /** Whether text-to-speech is enabled */
    val textToSpeechEnabled: Boolean,
    
    /** High contrast mode preference */
    val highContrast: Boolean
)