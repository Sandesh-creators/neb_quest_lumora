// Onboarding Screen - Polished welcome and preference configuration
// First-time user experience for the Inclusive Learning Platform

import androidx.compose.foundation.Background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Mayor.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.px
import androidx.compose.ui.unit.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.importantForAccessibility
import androidx.compose.ui.unit.size
import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager
import com.inclusivelearning.platform.core.colors.*
import com.inclusivelearning.platform.core.typography.*
import com.inclusivelearning.platform.feature.onboarding.OnboardingIntent
import com.inclusivelearning.platform.feature.onboarding.OnboardingViewModel
import com.inclusivelearning.platform.feature.onboarding.OnboardingState
import com.inclusivelearning.platform.feature.onboarding.OnboardingEffect
import com.inclusivelearning.platform.di.ApplicationContainer
import hilt.android.lifecycle.compose.hiltViewModel
import kotlinx.coroutines.flow.collectAsStateWithFragment

@Composable
fun OnboardingScreen(
    navController: androidx.compose.navigation.NavHostController = rememberNavController()
) {
    val viewModel: OnboardingViewModel = hiltViewModel()

    // Collect state from ViewModel
    val state by viewModel.state.collectAsStateWithFragment(
        initialValue = OnboardingState()
    )

    // Collect effects for navigation
    val effects by viewModel.effects.collectAsStateWithFragment(initialValue = emptyList())

    // Extract navigation effects
    val navigateToDashboard by effects.firstOrNull(
        OnboardingEffect.NavigateToDashboard::class.java
    )?.let { _ -> true } ?: false

    // Reduced motion support
    val reducedMotion = AccessibilityManager.isReducedMotion

    // Screen background with calming color
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                LearningCalmingBackground(),
                contentScale = ContentScale.FillBounds
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Main content card
        Card(
            modifier = Modifier
                .width(350.dp)
                .padding(24.dp)
                .shadow(mediumElevation),
            elevation = MediumElevation,
            shape = RoundedCornerShape(20.dp),
            // Accessibility: high contrast adaptation
            if (AccessibilityManager.preferences.highContrast) {
                modifier = modifier
                    .background(_calmingBackground.first, _mutedRed.first)
            }
        ) {
            // Page steps - each step is a section
            pagesContent(state.currentStep, viewModel, navController, reducedMotion)
        }

        // Navigation indicators at bottom
        if (state.currentStep < 6) {
            stepIndicators(state.currentStep, reducedMotion)
        }

        // Complete button shown at final step
        if (state.currentStep == 6) {
            completeButton(navigator = { /* navigate */ }, reducedMotion = reducedMotion)
        }
    }

    /** Content for each onboarding page */
    @Composable
    fun pagesContent(
        step: Int,
        viewModel: OnboardingViewModel,
        navController: androidx.compose.navigation.NavHostController,
        reducedMotion: Boolean
    ) {
        when (step) {
            1 -> page1Welcome()
            2 -> page2LearningPreferences()
            3 -> page3SubjectInterests()
            4 -> page4AccessibilityPreferences()
            5 -> page5TextCustomization()
            6 -> page6Completion()
            else -> page1Welcome()
        }
    }

    /** Page 1: Welcome screen */
    @Composable
    fun page1Welcome() {
        Column(
            modifier = Modifier.padding(vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App logo/identifier
            Icon(
                imageVector = androidx.compose.material.icons.two_tone.BookOutline,
                "Inclusive Learning Platform",
                contentDescription = "Inclusive Learning Platform",
                tint = _accentBlue.first,
                modifier = Modifier.size(80.dp)
            )

            Spacer(Modifier.height(24.dp))

            // Welcome title with dyslexia-friendly typography
            Text(
                text = "Welcome to Inclusive Learning",
                style = dyslexiaHeadingLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Subtitle explaining the platform
            Text(
                text = "A platform designed to make learning accessible\nand engaging for everyone.",
                style = bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 32.dp)
            )

            // Continue button
            OutlinedButton(
                onClick = {
                    viewModel.handleIntent(OnboardingIntent.NextStep)
                },
                modifier = Modifier.width(200.dp),
                elevation = ButtonElevation,
                border = BorderStroke(2.dp, _accentBlue.first),
                // Accessibility content description
                contentDescription = "Continue to learning preferences"
            ) {
                Text(
                    text = "Continue",
                    style = bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }

    /** Page 2: Learning preferences */
    @Composable
    fun page2LearningPreferences() {
        Column(
            modifier = Modifier.padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Learning Preferences",
                style = dyslexiaHeadingMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Subject interest selection
            SubjectInterestSelector(
                selectedSubjects = state.selectedSubjects,
                onSubjectSelected = { subject ->
                    // Handle subject selection - would need to track across steps
                    viewModel.handleIntent(OnboardingIntent.SelectSubject)
                },
                reducedMotion = reducedMotion
            )

            Spacer(Modifier.height(32.dp))

            // Continue button
            OutlinedButton(
                onClick = {
                    viewModel.handleIntent(OnboardingIntent.NextStep)
                },
                modifier = Modifier.width(200.dp),
                contentDescription = "Continue to subject interests"
            ) {
                Text(text = "Continue")
            }
        }
    }

    /** Page 3: Subject interests */
    @Composable
    fun page3SubjectInterests() {
        Column(
            modifier = Modifier.padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Select Your Subjects",
                style = dyslexiaHeadingMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                // Subject cards with distinct colors
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = ArrangementEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mathematics subject card
                    SubjectInterestCard(
                        subject = Subject.Mathematics,
                        isSelected = state.selectedSubjects.contains("Mathematics"),
                        onSelect = {
                            // Toggle selection
                        },
                        subjectColor = MathOrange.first,
                        reducedMotion = reducedMotion
                    )

                    // Physics subject card
                    SubjectInterestCard(
                        subject = Subject.Physics,
                        isSelected = state.selectedSubjects.contains("Physics"),
                        onSelect = {
                            // Toggle selection
                        },
                        subjectColor = PhysicsBlue.first,
                        reducedMotion = reducedMotion
                    )

                    // Chemistry subject card
                    SubjectInterestCard(
                        subject = Subject.Chemistry,
                        isSelected = state.selectedSubjects.contains("Chemistry"),
                        onSelect = {
                            // Toggle selection
                        },
                        subjectColor = ChemistryPurple.first,
                        reducedMotion = reducedMotion
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            // Continue button
            OutlinedButton(
                onClick = {
                    viewModel.handleIntent(OnboardingIntent.NextStep)
                },
                modifier = Modifier.width(200.dp),
                contentDescription = "Continue to accessibility preferences"
            ) {
                Text(text = "Continue")
            }
        }
    }

    /** Page 4: Accessibility preferences */
    @Composable
    fun page4AccessibilityPreferences() {
        Column(
            modifier = Modifier.padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Accessibility Preferences",
                style = dyslexiaHeadingMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Checkboxes/toggles for accessibility features
            preferenceToggle(
                label = "Text-to-Speech",
                isOn = state.textToSpeechEnabled,
                onToggle = {
                    viewModel.handleIntent(OnboardingIntent.ToggleTextToSpeech)
                },
                reducedMotion = reducedMotion
            )

            preferenceToggle(
                label = "High Contrast Mode",
                isOn = state.highContrast,
                onToggle = {
                    viewModel.handleIntent(OnboardingIntent.ToggleHighContrast)
                },
                reducedMotion = reducedMotion
            )

            Spacer(Modifier.height(32.dp))

            // Continue button
            OutlinedButton(
                onClick = {
                    viewModel.handleIntent(OnboardingIntent.NextStep)
                },
                modifier = Modifier.width(200.dp),
                contentDescription = "Continue to text customization"
            ) {
                Text(text = "Continue")
            }
        }
    }

    /** Page 5: Text customization */
    @Composable
    fun page5TextCustomization() {
        Column(
            modifier = Modifier.padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Text Customization",
                style = dyslexiaHeadingMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Text size selector
            textSizeSelector(reducedMotion = reducedMotion) { size ->
                viewModel.handleIntent(OnboardingIntent.SelectTextSize(size))
            }

            // Line spacing selector
            lineSpacingSelector(reducedMotion = reducedMotion) { spacing ->
                viewModel.handleIntent(OnboardingIntent.SelectLineSpacing(spacing))
            }

            // Letter spacing selector
            letterSpacingSelector(reducedMotion = reducedMotion) { spacing ->
                viewModel.handleIntent(OnboardingIntent.SelectLetterSpacing(spacing))
            }

            Spacer(Modifier.height(32.dp))

            // Continue button
            OutlinedButton(
                onClick = {
                    viewModel.handleIntent(OnboardingIntent.NextStep)
                },
                modifier = Modifier.width(200.dp),
                contentDescription = "Complete onboarding"
            ) {
                Text(text = "Complete")
            }
        }
    }

    /** Page 6: Completion */
    @Composable
    fun page6Completion() {
        Column(
            modifier = Modifier.padding(vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Checkmark/confimation icon
            Icon(
                imageVector = androidx.compose.material.icons.two_tone.CheckCircle,
                "Onboarding Complete",
                contentDescription = "Onboarding Complete",
                tint = _gentleGreen.first,
                modifier = Modifier.size(80.dp)
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "All Set!",
                style = dyslexiaHeadingLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Text(
                text = "Your preferences have been saved and\nare applied across all lessons.",
                style = bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 32.dp)
            )

            // Complete button - navigates to dashboard
            Button(
                onClick = {
                    viewModel.handleIntent(OnboardingIntent.CompleteOnboarding)
                },
                modifier = Modifier.width(200.dp),
                elevation = ButtonElevation
            ) {
                Text(
                    text = "Start Learning",
                    style = bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }

    /** Step indicator dots at bottom */
    @Composable
    fun stepIndicators(currentStep: Int, reducedMotion: Boolean) {
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .align(Alignment.CenterHorizontal),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val totalSteps = 6
            for (i in 1..totalSteps) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .if (i <= currentStep) {
                            .background(_accentBlue.first)
                        } else {
                            .background(_lightText.first)
                        }
                        .if (reducedMotion) {
                            // In reduced motion, just show static dots
                        }
                )
                if (i < totalSteps) {
                    Spacer(Modifier.width(8.dp))
                }
            }
        }
    }

    /** Complete navigation button */
    @Composable
    fun completeButton(
        navigator: () -> Unit,
        reducedMotion: Boolean
    ) {
        Button(
            onClick = {
                navigator()
            },
            modifier = Modifier.width(200.dp).padding(vertical = 16.dp),
            elevation = ButtonElevation
        ) {
            Text(
                text = "Start Learning",
                style = bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }

    /** Preference toggle UI component */
    @Composable
    fun preferenceToggle(
        label: String,
        isOn: Boolean,
        onToggle: () -> Unit,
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
                // Accessibility: ensure readable text
                if (AccessibilityManager.preferences.highContrast) {
                    modifier = modifier
                        .foreground(_darkText.first)
                        .background(_calmingBackground.first)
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
                // Accessibility: important for screen readers
                importantForAccessibility = ImportantForAccessibility.Ayes,
                contentDescription = if (isOn) "Enabled" else "Disabled"
            )
        }

        Spacer(Modifier.height(8.dp))
    }

    /** Text size selector component */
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
            val sizes = ["Small", "Medium", "Large", "Extra Large"]
            for (size in sizes) {
                val isSelected = state.textSize == size
                FilledButton(
                    onClick = {
                        onSizeSelected(size)
                    },
                    modifier = Modifier.width(80.dp),
                    // Visual feedback for selection
                    enabled = true,
                    // Accessibility content description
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
            val spacings = ["Tight", "Normal", "Relaxed", "Open"]
            for (spacing in spacings) {
                val isSelected = state.lineSpacing == spacing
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
            val options = ["Tight", "Normal", "Wide", "Open"]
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

    /** Subject interest card component */
    @Composable
    fun SubjectInterestCard(
        subject: Subject,
        isSelected: Boolean,
        onSelect: () -> Unit,
        subjectColor: Int,
        reducedMotion: Boolean
    ) {
        OutlinedButton(
            onClick = onSelect,
            modifier = Modifier.width(120.dp).height(120.dp),
            // Background with subject color
            background = if (isSelected) subjectColor.withAlpha(120) else _calmingBackground.first,
            border = BorderStroke(2.dp, subjectColor),
            // Reduced motion handling
            if (reducedMotion) {
                modifier = modifier
                    .background(_calmingBackground.first)
                    .border(BorderStroke(2.dp, subjectColor))
            },
            // Accessibility content description
            contentDescription = "${subject.displayName} subject",
            // Semantic labeling
            importantForAccessibility = ImportantForAccessibility.Ayes
        ) {
            // Subject identifier text
            Text(
                text = subject.displayName,
                style = dyslexiaHeadingSmall.copy(
                    color = subjectColor,
                    fontWeight = FontWeight.SemiBold
                ),
                textAlign = TextAlign.Center,
                // Vertical and horizontal centering
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = if (reducedMotion) 0.dp else -8.dp)
            }

            // Optional icon or visual indicator
            Icon(
                imageVector = subject.iconVector,
                tint = subjectColor,
                contentDescription = "${subject.displayName} icon"
            ).offset(x = 60.dp, y = -60.dp)
        }
    }

    /** Subject interest selector component */
    @Composable
    fun SubjectInterestSelector(
        selectedSubjects: List<String>,
        onSubjectSelected: (Subject) -> Unit,
        reducedMotion: Boolean
    ) {
        // Implementation for selecting subject interests
        // This would track selections across onboarding steps
    }
}

/** Calming background color composition */
@Composable
fun LearningCalmingBackground(): Color {
    return _calmingBackground.first
}