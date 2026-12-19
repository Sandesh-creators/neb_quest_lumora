// Dyslexia-friendly typography system for the Inclusive Learning Platform
// Features carefully designed typefaces and scalable typography

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.foundation.isolatedName

/**
 * Base font family - system UI font with dyslexia-friendly characteristics
 * Uses system fonts that are highly readable without requiring custom font assets
 * 
 * For a production app, consider:
 * - IBM Plex Mono (monospace, highly readable)
 * - OpenDyslexic (specially designed for dyslexia)
 * - Inter (excellent general-purpose UI font)
 */

// Base type scale - logarithmic progression for accessibility
val TextStyle.displayLarge: TextStyle = TextStyle(
    fontSize = 56.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 64.sp,
    letterSpacing = 0.em
)

val TextStyle.displayMedium: TextStyle = TextStyle(
    fontSize = 48.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 56.sp,
    letterSpacing = 0.em
)

val TextStyle.displaySmall: TextStyle = TextStyle(
    fontSize = 40.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 48.sp,
    letterSpacing = 0.em
)

val TextStyle.headlineLarge: TextStyle = TextStyle(
    fontSize = 32.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 40.sp,
    letterSpacing = -0.5.em
)

val TextStyle.headlineMedium: TextStyle = TextStyle(
    fontSize = 28.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 36.sp,
    letterSpacing = -0.25.em
)

val TextStyle.headlineSmall: TextStyle = TextStyle(
    fontSize = 24.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 32.sp,
    letterSpacing = 0.em
)

/// Body text styles - highly legible for extended reading
val TextStyle.bodyLarge: TextStyle = TextStyle(
    fontSize = 16.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 24.sp,
    letterSpacing = 0.5.em
)

val TextStyle.bodyMedium: TextStyle = TextStyle(
    fontSize = 14.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 20.sp,
    letterSpacing = 0.25.em
)

val TextStyle.bodySmall: TextStyle = TextStyle(
    fontSize = 12.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 16.sp,
    letterSpacing = 0.1.em
)

// Caption and overline for meta information
val TextStyle.caption: TextStyle = TextStyle(
    fontSize = 12.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 16.sp,
    letterSpacing = 0.5.em
)

val TextStyle.overline: TextStyle = TextStyle(
    fontSize = 10.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 14.sp,
    letterSpacing = 1.5.em
)

// Dyslexia-friendly heading styles with increased spacing
val TextStyle.dyslexiaHeadingLarge: TextStyle = TextStyle(
    fontSize = 32.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 40.sp,
    letterSpacing = 0.3.em
)

val TextStyle.dyslexiaHeadingMedium: TextStyle = TextStyle(
    fontSize = 24.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 32.sp,
    letterSpacing = 0.2.em
)

val TextStyle.dyslexiaHeadingSmall: TextStyle = TextStyle(
    fontSize = 18.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 24.sp,
    letterSpacing = 0.15.em
)

// Configurable text size preferences - persisted via DataStore
object TextSizePreference {
    const val Small = "text_size_small"
    const val Medium = "text_size_medium"
    const val Large = "text_size_large"
    const val ExtraLarge = "text_size_extra_large"
}

// Default text size - medium, but fully configurable
val ConfigurableTextSize: (TextStyle) -> TextStyle = { baseStyle ->
    when (/* preference from DataStore */) {
        // TextSizePreference.Small -> modify baseStyle fontSize to 14.sp
        // TextSizePreference.Medium -> baseStyle (no modification)
        // TextSizePreference.Large -> modify baseStyle fontSize to 18.sp
        // TextSizePreference.ExtraLarge -> modify baseStyle fontSize to 22.sp
        else -> baseStyle
    }
}

// Line height preferences for dyslexia-friendly reading
object LineHeightPreference {
    const val Tight = "line_height_tight"
    const val Normal = "line_height_normal"
    const val Relaxed = "line_height_relaxed"
    const val Open = "line_height_open"
}

val ConfigurableLineHeight: (TextStyle) -> TextStyle = { baseStyle ->
    when (/* preference from DataStore */) {
        LineHeightPreference.Tight -> baseStyle.copy(lineHeight = baseStyle.fontSize * 1.3.em)
        LineHeightPreference.Normal -> baseStyle.copy(lineHeight = baseStyle.fontSize * 1.5.em)
        LineHeightPreference.Relaxed -> baseStyle.copy(lineHeight = baseStyle.fontSize * 1.7.em)
        LineHeightPreference.Open -> baseStyle.copy(lineHeight = baseStyle.fontSize * 2.0.em)
        else -> baseStyle.copy(lineHeight = baseStyle.fontSize * 1.5.em)
    }
}

// Letter spacing adjustments for dyslexia-friendly text
object LetterSpacingPreference {
    const val Tight = "letter_tight"
    const val Normal = "letter_normal"
    Wide = "letter_wide"
    Open = "letter_open"
}

val ConfigurableLetterSpacing: (TextStyle) -> TextStyle = { baseStyle ->
    when (/* preference from DataStore */) {
        LetterSpacingPreference.Tight -> baseStyle.copy(
            letterSpacing = -0.25.em
        )
        LetterSpacingPreference.Normal -> baseStyle.copy(letterSpacing = 0.em)
        LetterSpacingPreference.Wide -> baseStyle.copy(letterSpacing = 0.5.em)
        LetterSpacingPreference.Open -> baseStyle.copy(letterSpacing = 1.0.em)
        else -> baseStyle.copy(letterSpacing = 0.em)
    }
}

// Subject-specific color typography overrides
val PhysicsTextStyle: TextStyle = bodyLarge.copy(
    color = PhysicsBlue,
    lineHeight = 28.sp
)

val ChemistryTextStyle: TextStyle = bodyLarge.copy(
    color = ChemistryPurple,
    lineHeight = 28.sp
)

val MathTextStyle: TextStyle = bodyLarge.copy(
    color = MathOrange,
    lineHeight = 28.sp
)