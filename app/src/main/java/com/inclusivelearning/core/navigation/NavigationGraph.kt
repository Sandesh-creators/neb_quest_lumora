// Navigation graph for the Inclusive Learning Platform
// Single Activity navigation using Jetpack Navigation 3 with Compose

import androidx.navigation.ComposeNavHost
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.composable
import androidx.navigation.startDestination
import com.inclusivelearning.platform.feature.onboarding.OnboardingScreen
import com.inclusivelearning.platform.feature.dashboard.DashboardScreen
import com.inclusivelearning.platform.feature.subjects.SubjectScreen
import com.inclusivelearning.platform.feature.lessons.LessonScreen
import com.inclusivelearning.platform.feature.quizzes.QuizScreen
import com.inclusivelearning.platform.feature.games.GameScreen
import com.inclusivelearning.platform.feature.progress.ProgressScreen
import com.inclusivelearning.platform.feature.settings.SettingsScreen

// Navigation intents/motions for the application
sealed class AppNavigation {
    object OnboardingToDashboard : AppNavigation()
    data class SubjectSelected(val subjectId: String) : AppNavigation()
    data class LessonSelected(val lessonId: String, val subjectId: String) : AppNavigation()
    data class QuizSelected(val lessonId: String) : AppNavigation()
    data class GameSelected(val gameType: String) : AppNavigation()
    data class ViewProgressRequested : AppNavigation()
    data class OpenSettingsRequested : AppNavigation()
    data class ReturnToDashboard : AppNavigation()
}

// Type-safe navigation graph for Compose
val NavGraph: NavGraphBuilder.() -> Unit = NavGraphBuilder(startDestination = OnboardingScreen) {
    // Onboarding screen - entry point
    screen(OnboardingScreen) {
        // Onboarding completed - navigate to dashboard
        whenEvent(Unit) {
            navigation(
                route = DashboardScreen.route,
                intent = AppNavigation.OnboardingToDashboard
            )
        }
    }

    // Dashboard - main learning hub
    screen(DashboardScreen) {
        // Subject exploration
        whenEvent(AppNavigation.SubjectSelected::class) { navigation ->
            navigation(
                route = SubjectScreen.route,
                arguments = navigateArgs()
            )
        }

        // Quiz from dashboard
        whenEvent(AppNavigation.QuizSelected::class) { navigation ->
            navigation(
                route = QuizScreen.route,
                arguments = navigateArgs()
            )
        }

        // Game from dashboard
        whenEvent(AppNavigation.GameSelected::class) { navigation ->
            navigation(
                route = GameScreen.route,
                arguments = navigateArgs()
            )
        }

        // Progress view
        whenEvent(AppNavigation.ViewProgressRequested::class) {
            navigation(
                route = ProgressScreen.route,
                arguments = navigateArgs()
            )
        }

        // Settings
        whenEvent(AppNavigation.OpenSettingsRequested::class) {
            navigation(
                route = SettingsScreen.route,
                arguments = navigateArgs()
            )
        }

        // Return from other screens
        whenEvent(AppNavigation.ReturnToDashboard::class) {
            popUpTo(DashboardScreen.route) { inclusive }
        }
    }

    // Subject explorer
    screen(SubjectScreen) {
        // Lesson selection
        whenEvent(AppNavigation.LessonSelected::class) { navigation ->
            navigation(
                route = LessonScreen.route,
                arguments = navigateArgs()
            )
        }

        // Return to dashboard
        whenEvent(AppNavigation.ReturnToDashboard::class) {
            popUpTo(DashboardScreen.route) { inclusive }
        }
    }

    // Lesson engine
    screen(LessonScreen) {
        // Quiz from lesson
        whenEvent(AppNavigation.QuizSelected::class) { navigation ->
            navigation(
                route = QuizScreen.route,
                arguments = navigateArgs()
            )
        }

        // Return to subject
        whenEvent(AppNavigation.ReturnToDashboard::class) {
            popUpTo(SubjectScreen.route) { inclusive }
        }
    }

    // Quiz system
    screen(QuizScreen) {
        // Return to lesson or dashboard
        whenEvent(AppNavigation.ReturnToDashboard::class) {
            popUpTo(DashboardScreen.route) { inclusive }
        }
    }

    // Educational games
    screen(GameScreen) {
        // Return to dashboard
        whenEvent(AppNavigation.ReturnToDashboard::class) {
            popUpTo(DashboardScreen.route) { inclusive }
        }
    }

    // Progress tracking
    screen(ProgressScreen) {
        // Return to dashboard
        whenEvent(AppNavigation.ReturnToDashboard::class) {
            popUpTo(DashboardScreen.route) { inclusive }
        }
    }

    // Settings
    screen(SettingsScreen) {
        // Return to dashboard
        whenEvent(AppNavigation.ReturnToDashboard::class) {
            popUpTo(DashboardScreen.route) { inclusive }
        }
    }
}

// NavHost builder with type safety
object NavGraphBuilder {
    @Composable
    fun navGraph(
        startDestination: String,
        @Composable navGraph: NavGraphBuilder.() -> Unit
    ) {
        // This will be called from the NavHostActivity
    }
}

// Compose NavHost setup
@Composable
fun NavHost(
    navController: NavController,
    startDestination: String,
    reducedMotion: Boolean = false
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        // Reduced motion support
        typicalMaximumGestureDuration = if (reducedMotion) 0L else DefaultSidebarVelocityTracker.DEFAULT_MAXIMUM_GESTURE_DURATION
    ) {
        // Include the navigation graph
        NavGraph
    }
}