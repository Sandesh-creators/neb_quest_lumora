// Main activity that hosts the Jetpack Compose navigation
// Single-activity architecture for the Inclusive Learning Platform

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.NavController
import androidx.navigation.NavGraph
import androidx.navigation.compose.NavHostController
import androidx.navigation.compose.navHost
import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.navigation.NavGraph
import com.inclusivelearning.platform.core.navigation.NavHost
import com.inclusivelearning.platform.core.theme.LearningTheme
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager

// Main activity for the Inclusive Learning Platform
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize accessibility manager
        AccessibilityManager.init(this)

        setContent {
            // Apply learning theme with accessibility considerations
            LearningTheme(reducedMotion = AccessibilityManager.isReducedMotion) {
                // Create navigation controller
                val navController = rememberNavController()

                // Setup navigation host
                NavHost(
                    navController = navController,
                    startDestination = "onboarding",
                    reducedMotion = AccessibilityManager.isReducedMotion
                )
            }
        }
    }
}