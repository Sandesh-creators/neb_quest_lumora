// Domain model representing user learning progress and achievements
// Persisted locally via Room database and DataStore

import com.inclusivelearning.platform.core.colors.*
import com.inclusivelearning.platform.core.typography.*

data class UserProgress(
    /** Unique user identifier */
    val userId: String = "default_user",
    
    /** Current learning streak (consecutive days) */
    val learningStreak: Int = 0,
    
    /** Total lessons completed across all subjects */
    val totalLessonsCompleted: Int = 0,
    
    /** Total quiz points earned */
    val totalPoints: Int = 0,
    
    /** Subject-specific progress */
    val subjectProgress: Map<Subject, SubjectProgress> = emptyMap(),
    
    /** Total learning time in minutes */
    val totalLearningTimeMinutes: Int = 0,
    
    /** Last lesson completion timestamp */
    val lastLessonCompletion: Long = 0L,
    
    /** Today's learning goal achieved */
    val todayGoalAchieved: Boolean = false,
    
    /** Custom learning goal for today */
    val todayLearningGoal: Int = 30,  // minutes
    
    /** Unlocked achievements */
    val unlockedAchievements: List<String> = emptyList(),
    
    /** Last app launch timestamp */
    val lastAppLaunch: Long = 0L
)

data class SubjectProgress(
    /** The subject */
    val subject: Subject,
    
    /** Topics completed within this subject */
    val completedTopics: Set<String> = emptySet(),
    
    /** Lessons completed within this subject */
    val completedLessons: Set<String> = emptySet(),
    
    /** Current progress percentage (0.0 to 1.0) */
    val progressPercentage: Float = 0f,
    
    /** Star rating for this subject (0-3) */
    val starRating: Int = 0,
    
    /** Whether the subject is currently selected/active */
    val isActive: Boolean = false
)

data class LearningAchievement(
    /** Unique achievement identifier */
    val id: String,
    
    /** Human-readable achievement name */
    val name: String,
    
    /** Description of what was achieved */
    val description: String,
    
    /** Icon/resource identifier */
    val icon: String,
    
    /** Whether the achievement has been unlocked */
    val isUnlocked: Boolean = false,
    
    /** Timestamp when unlocked (0 if not unlocked) */
    val unlockedAt: Long = 0L
)

data class DailyLearningStats(
    /** Date for these stats (YYYY-MM-DD format) */
    val date: String,
    
    /** Lessons completed today */
    val lessonsCompleted: Int = 0,
    
    /** Quiz points earned today */
    val quizPoints: Int = 0,
    
    /** Time spent learning today (minutes) */
    val learningTimeMinutes: Int = 0,
    
    /** Streak update information */
    val streakState: StreakState
)

enum class StreakState {
    NewStreak,     // Just started a new streak
    Maintaining,   // Streak continues
    Broken,        // Streak was broken
    Reset          // Streak reset due to inactivity
)