// Material 3 theming for the Inclusive Learning Platform
// Light and dark themes with accessibility extensions

import androidx.compose.material3.darkColorPalette
import androidx.compose.material3.lightColorPalette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightTheme
import androidx.compose.material3.darkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.inclusivelearning.platform.core.colors.*
import com.inclusivelearning.platform.core.typography.*

// Theme mode preferences persisted via DataStore
object ThemeModePreference {
    const val Light = "theme_light"
    const val Dark = "theme_dark"
    const val SystemDefault = "theme_system_default"
}

// Accessibility contrast preferences
object ContrastPreference {
    const val Normal = "contrast_normal"
    const val High = "contrast_high"
}

// Reduced motion preference
object ReducedMotionPreference {
    const val Enabled = "reduced_motion_enabled"
    const val Disabled = "reduced_motion_disabled"
}

// Base learning theme composable
@Composable
fun LearningTheme(
    reducedMotion: Boolean = reducedMotionPreference(),
    content: @Composable () -> Unit
) {
    val fadeIn = remember { Animatable(1f, if (reducedMotion) 0f else 1f) }
    val contentScale = if (reducedMotion) {
        ContentScale.Crop
    } else {
        ContentScale.Fit
    }

    if (reducedMotion) {
        // Immediate appearance without animation
        MaterialTheme { content() }
    } else {
        // Smooth transitions for normal operation
        Box(modifier = Modifier.alpha(fadeIn.value)) {
            content()
        }
    }
}

// Light theme definition
val LearningLightTheme = lightTheme(
    colorScheme = lightColorScheme(
        // Calming off-white background reduces visual stress
        backgroundColor = _calmingBackground.first,
        surfaceColor = _cardBackground.first,
        primaryColor = _accentBlue.first,
        onPrimaryColor = _darkText.first,
        secondaryColor = _warmOrange.first,
        onSecondaryColor = _darkText.first,
        errorColor = _mutedRed.first,
        onErrorColor = _cardBackground.first,
        surfaceVariantColor = _calmingBackground.first,
        onSurfaceVariantColor = _mediumText.first,
        onSurfaceColor = _darkText.first,
        // Border and divider colors
        dividerColor = _divider.first
    ) {
        // Typography overrides for dyslexia-friendly reading
        titleLarge = dyslexiaHeadingLarge.copy(
            color = _darkText.first,
            letterSpacing = 0.3.em
        )
        titleMedium = dyslexiaHeadingMedium.copy(
            color = _darkText.first,
            letterSpacing = 0.2.em
        )
        titleSmall = dyslexiaHeadingSmall.copy(
            color = _darkText.first,
            letterSpacing = 0.15.em
        )
        bodyLarge = bodyLarge.copy(
            color = _darkText.first,
            lineHeight = 24.sp,
            letterSpacing = 0.5.em
        )
        bodyMedium = bodyMedium.copy(
            color = _mediumText.first,
            lineHeight = 20.sp,
            letterSpacing = 0.25.em
        )
        labelLarge = bodyMedium.copy(
            fontWeight = FontWeight.SemiBold
        )
    }
)

// Dark theme definition
val LearningDarkTheme = darkTheme(
    colorScheme = darkColorScheme(
        backgroundColor = _calmingBackground.first,
        surfaceColor = _cardBackground.first,
        primaryColor = _accentBlue.first,
        onPrimaryColor = _darkText.first,
        secondaryColor = _warmOrange.first,
        onSecondaryColor = _darkText.first,
        errorColor = _mutedRed.first,
        onErrorColor = _cardBackground.first,
        surfaceVariantColor = _calmingBackground.first,
        onSurfaceVariantColor = _mediumText.first,
        onSurfaceColor = _lightText.first,
        dividerColor = _divider.first
    ) {
        // Typography overrides for dyslexia-friendly reading in dark mode
        titleLarge = dyslexiaHeadingLarge.copy(
            color = _darkText.first,
            letterSpacing = 0.3.em
        )
        titleMedium = dyslexiaHeadingMedium.copy(
            color = _darkText.first,
            letterSpacing = 0.2.em
        )
        titleSmall = dyslexiaHeadingSmall.copy(
            color = _darkText.first,
            letterSpacing = 0.15.em
        )
        bodyLarge = bodyLarge.copy(
            color = _darkText.first,
            lineHeight = 24.sp,
            letterSpacing = 0.5.em
        )
        bodyMedium = bodyMedium.copy(
            color = _mediumText.first,
            lineHeight = 20.sp,
            letterSpacing = 0.25.em
        )
        labelLarge = bodyMedium.copy(
            fontWeight = FontWeight.SemiBold
        )
    }
)

// System theme that follows OS settings
val LearningSystemTheme = if (/* system prefers dark */) {
    LearningDarkTheme
} else {
    LearningLightTheme
}

// Theme toggle composable with accessibility
@Composable
fun ThemeToggleButton(
    selected: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean = true
) {
    Button(
        onClick = if (enabled) onToggle else {},
        enabled = enabled,
        // Accessible content description
        contentDescription = if (selected) "Switch to light theme" else "Switch to dark theme"
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .padding(8.dp),
            contentAlignment = Center,
            // Reduced motion support
            animateAlpha if (reducedMotionPreference()) else animateTintTransition
        ) {
            if (selected) {
                // Light theme visual
                Icon(
                    imageVector = androidx.compose.material.icons.two_tone.LightMode,
                    contentDescription = "Light mode",
                    tint = _calmingBackground.first
                )
            } else {
                // Dark theme visual
                Icon(
                    imageVector = androidx.compose.material.icons.two_tone.DarkMode,
                    contentDescription = "Dark mode",
                    tint = _accentBlue.first
                )
            }
        }
    }
}