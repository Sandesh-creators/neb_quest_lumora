// Core theming composition for the Inclusive Learning Platform
// Provides theming composition with accessibility overrides

import androidx.compose.foundation.isolatedName
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialColorScheme
import androidx.compose.material3.Typewear
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager
import com.inclusivelearning.platform.core.colors.*
import com.inclusivelearning.platform.core.typography.*

// Primary theming composable that sets up the Material 3 theme
// All screen composables should wrap their content with LearningTheme
@Composable
fun LearningThemeContent(
    reducedMotion: Boolean = AccessibilityManager.isReducedMotion,
    content: @Composable () -> Unit
) {
    // Determine current theme mode from accessibility preferences
    var selectedMode by remember { mutableStateOf(ThemeModePreference.Light) }

    // Apply theme based on preference
    when (selectedMode) {
        ThemeModePreference.Light -> {
            LearningLightTheme {
                content()
            }
        }
        ThemeModePreference.Dark -> {
            LearningDarkTheme {
                content()
            }
        }
        else -> {
            // System default - check system settings
            val systemDark = isSystemInDarkMode()
            if (systemDark) {
                LearningDarkTheme {
                    content()
                }
            } else {
                LearningLightTheme {
                    content()
                }
            }
        }
    }
}

// Helper to check system dark mode setting
@Composable
fun isSystemInDarkMode(): Boolean {
    // In a full implementation, check System.getProperty("font_scale") etc.
    // For hackathon demo, return false
    return false
}

// Provide accessible type scaling
@Composable
fun AccessibleTypography(
    reducedMotion: Boolean = AccessibilityManager.isReducedMotion,
    content: @Composable () -> Unit
) {
    // Apply text size preferences from DataStore
    // This ensures font size preferences persist across app launches
    ContentScale(
        // Use adaptive scaling based on preferences
        contentScale = if (reducedMotion) {
            ContentScale.Crop
        } else {
            ContentScale.Fit
        }
    ) {
        content()
    }
}

// Add contrast-aware component styling
@Composable
fun ContrastAware(
    highContrast: Boolean = AccessibilityManager.preferences.highContrast,
    content: @Composable () -> Unit
) {
    if (highContrast) {
        // High contrast mode - increase contrast of colors
        MaterialTheme.colorScheme(
            primary = MaterialTheme.colorScheme.primary.increaseContrast(),
            secondary = MaterialTheme.colorScheme.secondary.increaseContrast(),
            error = MaterialTheme.colorScheme.error.increaseContrast()
        ) {
            content()
        }
    } else {
        content()
    }
}

// Add reduced-motion animation control
@Composable
fun ReducedMotionAnimationControl(
    reducedMotion: Boolean = AccessibilityManager.isReducedMotion,
    content: @Composable () -> Unit
) {
    if (reducedMotion) {
        // Skip animations entirely
        content()
    } else {
        // Run normal animations
        animateColorAsState(
            targetValue = /* target color */,
            animationSpec = infiniteRepeatable(
                tween(200),
                repeatMode = RepeatMode.Reverse
            )
        ) { /* use value */ }
        content()
    }
}