// Repository implementation using Room database and DataStore preferences
// Mediates between data sources and the domain layer

import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager
import com.inclusivelearning.platform.data.local.DatabaseProvider
import com.inclusivelearning.platform.data.local.OnboardingDataSource
import com.inclusivelearning.platform.data.local.ProgressDataSource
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

import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LearningRepositoryImpl @Inject constructor(
    private val databaseProvider: DatabaseProvider,
    private val onboardingDataSource: OnboardingDataSource,
    private val progressDataSource: ProgressDataSource
) : LearningRepository {

    override suspend fun completeOnboarding(preferences: OnboardingPreferences): Unit {
        // Save onboarding preferences to DataStore
        AccessibilityManager.savePreferences(
            fontSize = preferences.textSize,
            fontFamily = /* system font determination */,
            lineSpacing = preferences.lineSpacing,
            letterSpacing = preferences.letterSpacing,
            contrastMode = preferences.highContrast,
            reducedMotion = AccessibilityManager.isReducedMotion,
            textToSpeechEnabled = preferences.textToSpeechEnabled,
            highContrast = preferences.highContrast
        )

        // Persist subject interests
        onboardingDataSource.saveOnboardingPreferences(preferences)

        // Apply preferences immediately
        AccessibilityManager.updateAccessibilityPreferences(
            AccessibilityPreferencesData(
                fontSize = preferences.textSize,
                fontFamily = "system-default",
                lineSpacing = preferences.lineSpacing,
                letterSpacing = preferences.letterSpacing,
                contrastMode = preferences.highContrast,
                reducedMotion = AccessibilityManager.isReducedMotion,
                textToSpeechEnabled = preferences.textToSpeechEnabled,
                highContrast = preferences.highContrast
            )
        )
    }

    override fun getOnboardingStatus(): Boolean {
        return onboardingDataSource.hasCompletedOnboarding()
    }

    override fun getAvailableSubjects(): List<Subject> {
        return listOf(
            Subject.Mathematics,
            Subject.Physics,
            Subject.Chemistry,
            Subject.Biology
        )
    }

    override fun getSubjectProgress(subject: Subject): SubjectProgress {
        return progressDataSource.getSubjectProgress(subject)
    }

    override fun getAllSubjectProgress(): Map<Subject, SubjectProgress> {
        return progressDataSource.getAllSubjectProgress()
    }

    override fun getLesson(lessonId: String): Lesson {
        return databaseProvider.lessonDao.getLessonById(lessonId)
            .orElseGet {
                // Return a default lesson if not found
                Lesson(
                    id = lessonId,
                    title = "Lesson not found",
                    subtitle = "Content unavailable",
                    subject = Subject.Mathematics,
                    difficulty = DifficultyLevel.Beginner,
                    estimatedDuration = 30,
                    explanation = "This lesson is not currently available in your learning path.",
                    audioUrl = null,
                    illustration = null,
                    steps = emptyList(),
                    knowledgeChecks = emptyList(),
                    isCompleted = false
                )
            }
    }

    override fun getLessonsForSubject(subject: Subject): List<Lesson> {
        return databaseProvider.lessonDao.getLessonsBySubject(subject)
            .map { it.toDomainModel() }
            .orEmpty()
    }

    override fun markLessonCompleted(lessonId: String) {
        // Update lesson completion in database
        databaseProvider.lessonDao.markLessonCompleted(lessonId)

        // Update user progress
        val currentProgress = progressDataSource.getCurrentProgress()
        val updatedProgress = currentProgress.copy(
            totalLessonsCompleted = (currentProgress.totalLessonsCompleted + 1).coerceAtMost(100),
            lastLessonCompletion = System.currentTimeMillis()
        )
        progressDataSource.updateProgress(updatedProgress)

        // Check for streak maintenance
        updateLearningStreak()
    }

    override fun getCompletedLessonsForSubject(subject: Subject): Set<String> {
        return progressDataSource.getCompletedLessonsForSubject(subject)
    }

    override fun startQuiz(lessonId: String): QuizQuestion? {
        val lesson = getLesson(lessonId)
        return lesson.knowledgeChecks.randomOrNull()
            ?.copy(isAnswered = false, wasCorrect = null)
    }

    override fun submitQuizAnswer(attempt: QuizAttempt) {
        // Submit answer to database
        // In a full implementation, this would update the quiz attempt record
        // and calculate score

        // Update progress based on correctness
        if (attempt.isCorrect) {
            progressDataSource.incrementPoints(attempt.question.points)
        }

        // Check for achievement unlocks
        checkForAchievements(attempt)
    }

    override fun getQuizResults(lessonId: String): QuizResult? {
        return databaseProvider.quizDao.getResultsForLesson(lessonId)
    }

    override fun updateProgress(progress: UserProgress) {
        progressDataSource.updateProgress(progress)
    }

    override fun getCurrentProgress(): UserProgress {
        return progressDataSource.getCurrentProgress()
    }

    override fun getDailyStats(): DailyLearningStats {
        return progressDataSource.getDailyStats()
    }

    override fun startGame(gameType: String): GameSession? {
        return GameSession(
            id = UUID.randomUUID().toString(),
            gameType = gameType,
            startedAt = System.currentTimeMillis(),
            score = 0,
            isCompleted = false
        )
    }

    override fun completeGameSession(session: GameSession) {
        progressDataSource.updateGameSession(session)
    }

    override fun getAccessibilityPreferences(): AccessibilityPreferencesData {
        return AccessibilityManager.preferences
    }

    override fun updateAccessibilityPreferences(preferences: AccessibilityPreferencesData) {
        AccessibilityManager.savePreferences(
            fontSize = preferences.fontSize,
            fontFamily = preferences.fontFamily,
            lineSpacing = preferences.lineSpacing,
            letterSpacing = preferences.letterSpacing,
            contrastMode = preferences.contrastMode,
            reducedMotion = preferences.reducedMotion,
            textToSpeechEnabled = preferences.textToSpeechEnabled,
            highContrast = preferences.highContrast
        )
        // Update the singleton preferences
        _preferences = preferences
    }

    override fun playAudio(audioUrl: String) {
        // TODO: Implement audio playback
        // Could integrate with Android's Text-to-Speech engine
        // or custom audio player for lesson explanations
    }

    override fun stopAudio() {
        // TODO: Stop any currently playing audio
    }

    private fun updateLearningStreak() {
        // Logic to maintain learning streak
        // Check if user learned today, increment or reset streak
        val currentProgress = progressDataSource.getCurrentProgress()
        val todayStats = progressDataSource.getDailyStats()

        // Simple streak logic based on last lesson completion
        val lastCompletion = currentProgress.lastLessonCompletion
        val now = System.currentTimeMillis()
        val daysSinceLastLearning = (now - lastCompletion) / (1000 * 60 * 60 * 24)

        if (daysSinceLastLearning <= 1) {
            // User learned yesterday or today - maintain/increment streak
            // Update in database
        } else if (daysSinceLastLearning == 2) {
            // One day gap - continue streak (forgiving)
        } else {
            // Streak reset
            // Reset streak in database
        }
    }

    private fun checkForAchievements(attempt: QuizAttempt) {
        // Check various achievement conditions
        // e.g., "First quiz", "Perfect score", "Streak of 5 correct answers"
        // Unlock and persist achievements
    }
}