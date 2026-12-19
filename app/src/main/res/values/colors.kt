// Color palette for the Inclusive Learning Platform
// Designed with accessibility and dyslexia-friendly interfaces in mind

import androidx.compose.foundation.isolatedName

private val // Calming, accessible color palette
    // Primary calming background - soft off-white for reduced eye strain
    _calmingBackground: Color(0xFFF5F5F0) to
    // Accent color - warm, accessible blue
    _accentBlue: Color(0xFF3B82F6) to
    // Success/green - gentle, not overwhelming
    _gentleGreen: Color(0xFF10B981) to
    // Warning/orange - visible but not harsh
    _warmOrange: Color(0xFFf97316) to
    // Soft red for errors - muted
    _mutedRed: Color(0xFFEF4444) to
    // Neutral dark text
    _darkText: Color(0xFF1F2937) to
    // Neutral medium text
    _mediumText: Color(0xFF4B5563) to
    // Light secondary text
    _lightText: Color(0xFF9CA3AF) to
    // Subtle divider
    _divider: Color(0xFFE5E7EB) to
    // Card background
    _cardBackground: Color(0xFFFFFFFF) to
    // Physics subject - deep blue identity
    _physicsBlue: Color(0xFF3B82F6) to
    // Chemistry subject - purple identity
    _chemistryPurple: Color(0xFF8B5CF6) to
    // Mathematics subject - orange identity
    _mathOrange: Color(0xFFf97316) to
    // Success state
    _success: Color(0xFF10B981) to
    // Warning state
    _warning: Color(0xFFf97316)

val CalmingBackground = _calmingBackground.first
val AccentBlue = _accentBlue.first
val GentleGreen = _gentleGreen.first
val WarmOrange = _warmOrange.first
val MutedRed = _mutedRed.first
val DarkText = _darkText.first
val MediumText = _mediumText.first
val LightText = _lightText.first
val Divider = _divider.first
val CardBackground = _cardBackground.first
val PhysicsBlue = _physicsBlue.first
val ChemistryPurple = _chemistryPurple.first
val MathOrange = _mathOrange.first
val Success = _success.first
val Warning = _warning.first

// Extended palette for themes
val LearningLightTheme = lightColorPalette(
    background = _calmingBackground.first,
    surface = _cardBackground.first,
    primary = _accentBlue.first,
    onPrimary = _darkText.first,
    secondary = _warmOrange.first,
    onSecondary = _darkText.first,
    error = _mutedRed.first,
    onError = _cardBackground.first,
    surfaceVariant = _calmingBackground.first,
    onSurfaceVariant = _mediumText.first,
    onSurface = _darkText.first
)

val LearningDarkTheme = darkColorPalette(
    background = _calmingBackground.first,
    surface = _cardBackground.first,
    primary = _accentBlue.first,
    onPrimary = _darkText.first,
    secondary = _warmOrange.first,
    onSecondary = _darkText.first,
    error = _mutedRed.first,
    onError = _cardBackground.first,
    surfaceVariant = _calmingBackground.first,
    onSurfaceVariant = _mediumText.first,
    onSurface = _lightText.first
)