// Settings Screen - Accessibility and preference management
// Allows users to customize their learning experience

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.importantForAccessibility
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager
import com.inclusivelearning.platform.core.colors.*
import com.inclusivelearning.platform.core.typography.*
import com.inclusivelearning.platform.feature.settings.*
import hilt.android.lifecycle.compose.hiltViewModel
import kotlinx.coroutines.flow.collectAsStateWithFragment

@Composable
fun SettingsScreen(
    navController: androidx.compose.navigation.NavHostController = rememberNavController()
) {
    val viewModel: SettingsViewModel = hiltViewModel()

    // Collect state from ViewModel
    val state by viewModel.state.collectAsStateWithFragment(
        initialValue = SettingsState()
    )

    // Collect effects for navigation
    val effects by viewModel.effects.collectAsStateWithFragment(initialValue = emptyList())

    // Extract navigation effects
    val navigateBack by effects.firstOrNull(
        SettingsEffect.NavigateBack::class.java
    )?.let { _ -> navController.popBack_stack() } ?: false

    // Reduced motion support
    val reducedMotion = AccessibilityManager.isReducedMotion

    // High contrast mode state
    val isHighContrast = AccessibilityManager.preferences.highContrast

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isHighContrast) _mutedRed.first else _calmingBackground.first,
                contentScale = ContentScale.FillBounds
            ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        // Scrollable settings content
        ScrollableColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            state = rememberScrollState()
        ) {
            // Header
            settingsHeader(reducedMotion)

            // Accessibility preferences section
            accessibilitySection(reducedMotion)

            // Appearance preferences section
            appearanceSection(reducedMotion)

            // Theme preferences section
            themeSection(reducedMotion)

            // Button to reset all preferences
            resetPreferencesButton(viewModel, reducedMotion)

            // Back button
            if (!reducedMotion) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        viewModel.handleIntent(SettingsEffect.NavigateBack)
                    },
                    modifier = Modifier.width(80.dp).height(36.dp),
                    elevation = ButtonElevation,
                    background = _accentBlue.first,
                    textColor = _calmingBackground.first,
                    border = BorderStroke(1.dp, _accentBlue.first),
                    contentDescription = "Back to dashboard",
                    importantForAccessibility = ImportantForAccessibility.Ayes
                ) {
                    Text(
                        text = "Back",
                        style = bodySmall.copy(
                            color = _calmingBackground.first,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }
}

/** Settings header */
@Composable
fun settingsHeader(reducedMotion: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = MediumElevation,
        shape = RoundedCornerShape(16.dp),
        background = _calmingBackground.first
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Settings",
                style = dyslexiaHeadingLarge.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            if (!reducedMotion) {
                Text(
                    text = "Customize your learning experience",
                    style = bodyMedium.copy(color = _mediumText.first)
                )
            }
        }
    }
}

/** Accessibility preferences section */
@Composable
fun accessibilitySection(reducedMotion: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = SmallElevation,
        shape = RoundedCornerShape(12.dp),
        background = _calmingBackground.first
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Accessibility",
                style = bodyMedium.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Spacer(Modifier.height(12.dp))

            // Text-to-Speech toggle
            preferenceToggleRow(
                label = "Text-to-Speech",
                isOn = state.textToSpeechEnabled,
                onToggle = {
                    viewModel.handleIntent(SettingsIntent.ToggleTextToSpeech)
                },
                subtitle = "Audio explanations for learning materials",
                reducedMotion = reducedMotion
            )

            // High contrast mode toggle
            preferenceToggleRow(
                label = "High Contrast Mode",
                isOn = state.highContrast,
                onToggle = {
                    viewModel.handleIntent(SettingsIntent.ToggleHighContrast)
                },
                subtitle = "Increase contrast for better readability",
                reducedMotion = reducedMotion
            )

            // Reduced motion toggle
            preferenceToggleRow(
                label = "Reduced Motion",
                isOn = state.reducedMotion,
                onToggle = {
                    viewModel.handleIntent(SettingsIntent.ToggleReducedMotion)
                },
                subtitle = "Minimize animations for comfort",
                reducedMotion = reducedMotion
            )
        }
    }
}

/** Appearance preferences section */
@Composable
fun appearanceSection(reducedMotion: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = SmallElevation,
        shape = RoundedCornerShape(12.dp),
        background = _calmingBackground.first
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Appearance",
                style = bodyMedium.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Spacer(Modifier.height(12.dp))

            // Text size selector
            textSizeSelector(reducedMotion) { size ->
                viewModel.handleIntent(SettingsIntent.UpdateFontSize(size))
            }

            // Line spacing selector
            lineSpacingSelector(reducedMotion) { spacing ->
                viewModel.handleIntent(SettingsIntent.UpdateLineSpacing(spacing))
            }

            // Letter spacing selector
            letterSpacingSelector(reducedMotion) { spacing ->
                viewModel.handleIntent(SettingsIntent.UpdateLetterSpacing(spacing))
            )
        }
    }
}

/** Theme preferences section */
@Composable
fun themeSection(reducedMotion: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = SmallElevation,
        shape = RoundedCornerShape(12.dp),
        background = _calmingBackground.first
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Theme",
                style = bodyMedium.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Spacer(Modifier.height(12.dp))

            // Theme mode selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = ArrangementEvenly
            ) {
                themeModeButton(
                    mode = "light",
                    isSelected = state.themeMode == "light",
                    onSelect = {
                        viewModel.handleIntent(SettingsIntent.SelectThemeMode("light"))
                    },
                    reducedMotion = reducedMotion
                )

                themeModeButton(
                    mode = "dark",
                    isSelected = state.themeMode == "dark",
                    onSelect = {
                        viewModel.handleIntent(SettingsIntent.SelectThemeMode("dark"))
                    },
                    reducedMotion = reducedMotion
                )

                themeModeButton(
                    mode = "system",
                    isSelected = state.themeMode == "system_default",
                    onSelect = {
                        viewModel.handleIntent(SettingsIntent.SelectThemeMode("system_default"))
                    },
                    reducedMotion = reducedMotion
                )
            }
        }
    }
}

/** Theme mode button */
@Composable
fun themeModeButton(
    mode: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    reducedMotion: Boolean
) {
    OutlinedButton(
        onClick = onSelect,
        modifier = Modifier.width(80.dp).height(36.dp),
        background = if (isSelected) _accentBlue.first.withAlpha(30) else _calmingBackground.first,
        border = BorderStroke(
            1.dp,
            if (isSelected) _accentBlue.first else _lightText.first
        ),
        contentDescription = "Select $mode mode",
        importantForAccessibility = ImportantForAccessibility.Ayes
    ) {
        Text(
            text = mode.capitalize(),
            style = bodySmall.copy(
                color = if (isSelected) _accentBlue.first else _darkText.first,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

/** Preference toggle row */
@Composable
fun preferenceToggleRow(
    label: String,
    isOn: Boolean,
    onToggle: () -> Unit,
    subtitle: String?,
    reducedMotion: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = ArrangementBetween
    ) {
        Text(
            text = label,
            style = bodyMedium,
            // Ensure readability
            if (isHighContrast) {
                modifier = modifier
                    .foreground(_darkText.first)
                    .background(_mutedRed.first)
            }
        )

        Spacer(Modifier.width(16.dp))

        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    if (isOn) _accentBlue.first else _lightText.first,
                    shape = RoundedCornerShape(8.dp)
                ),
            contentAlignment = Center,
            onClick = onToggle,
            importantForAccessibility = ImportantForAccessibility.Ayes,
            contentDescription = if (isOn) "Enabled" else "Disabled"
        )
    }

    // Subtitle
    if (subtitle != null && !reducedMotion) {
        Text(
            text = subtitle,
            style = caption.copy(color = _mediumText.first)
        )
    }

    Spacer(Modifier.height(8.dp))
}

/** Text size selector */
@Composable
fun textSizeSelector(
    reducedMotion: Boolean,
    onSizeSelected: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = ArrangementEvenly
    ) {
        val sizes = listOf("Small", "Medium", "Large", "Extra Large")
        for (size in sizes) {
            val isSelected = state.textSize == when (size) {
                "Small" -> 14f
                "Large" -> 20f
                "Extra Large" -> 24f
                else -> 16f
            }
            OutlinedButton(
                onClick = {
                    onSizeSelected(size)
                },
                modifier = Modifier.width(80.dp),
                contentDescription = "Select $size text size"
            ) {
                Text(text = size)
                    .if (isSelected) {
                        .copy(
                            fontWeight = FontWeight.SemiBold,
                            color = _calmingBackground.first
                        )
                    }
            }
        }
    }
}

/** Line spacing selector */
@Composable
fun lineSpacingSelector(
    reducedMotion: Boolean,
    onSpacingSelected: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = ArrangementEvenly
    ) {
        val spacings = listOf("Tight", "Normal", "Relaxed", "Open")
        for (spacing in spacings) {
            val isSelected = state.lineSpacing == when (spacing) {
                "Tight" -> 1.2f
                "Relaxed" -> 1.8f
                "Open" -> 2.5f
                else -> 1.5f
            }
            OutlinedButton(
                onClick = {
                    onSpacingSelected(spacing)
                },
                modifier = Modifier.width(80.dp),
                contentDescription = "Select $spacing line spacing"
            ) {
                Text(text = spacing)
                    .if (isSelected) {
                        .copy(
                            fontWeight = FontWeight.SemiBold
                        )
                    }
            }
        }
    }
}

/** Letter spacing selector */
@Composable
fun letterSpacingSelector(
    reducedMotion: Boolean,
    onSpacingSelected: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = ArrangementEvenly
    ) {
        val options = listOf("Tight", "Normal", "Wide", "Open")
        for (option in options) {
            val isSelected = state.letterSpacing == when (option) {
                "Tight" -> -0.25f
                "Wide" -> 0.5f
                "Open" -> 1.0f
                else -> 0f
            }
            OutlinedButton(
                onClick = {
                    onSpacingSelected(option)
                },
                modifier = Modifier.width(80.dp),
                contentDescription = "Select $option letter spacing"
            ) {
                Text(text = option)
                    .if (isSelected) {
                        .copy(
                            fontWeight = FontWeight.SemiBold
                        )
                    }
            }
        }
    }
}

/** Reset preferences button */
@Composable
fun resetPreferencesButton(
    viewModel: SettingsViewModel,
    reducedMotion: Boolean
) {
    Button(
        onClick = {
            viewModel.handleIntent(SettingsIntent.ResetPreferences)
        },
        modifier = Modifier.fillMaxWidth().height(44.dp),
        elevation = ButtonElevation,
        background = _mutedRed.first,
        textColor = _calmingBackground.first,
        contentDescription = "Reset all preferences",
        importantForAccessibility = ImportantForAccessibility.Ayes
    ) {
        Text(
            text = "Reset Preferences",
            style = bodySmall.copy(
                color = _calmingBackground.first,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}