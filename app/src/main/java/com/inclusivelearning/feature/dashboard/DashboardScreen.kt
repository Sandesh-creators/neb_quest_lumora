// Dashboard Screen - The main learning hub and home interface
// Provides quick access to lessons, progress, and activities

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.importantForAccessibility
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.size
import androidx.compose.foundation.layout.Arrangement
import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager
import com.inclusivelearning.platform.core.colors.*
import com.inclusivelearning.platform.core.typography.*
import com.inclusivelearning.platform.feature.dashboard.*
import com.inclusivelearning.platform.feature.subjects.*
import com.inclusivelearning.platform.feature.quizzes.*
import com.inclusivelearning.platform.feature.games.*
import com.inclusivelearning.platform.feature.progress.*
import com.inclusivelearning.platform.feature.settings.*
import hilt.android.lifecycle.compose.hiltViewModel
import kotlinx.coroutines.flow.collectAsStateWithFragment

@Composable
fun DashboardScreen(
    navController: androidx.compose.navigation.NavHostController = rememberNavController()
) {
    val viewModel: DashboardViewModel = hiltViewModel()

    // Collect state from ViewModel
    val state by viewModel.state.collectAsStateWithFragment(
        initialValue = DashboardState()
    )

    // Collect effects for navigation
    val effects by viewModel.effects.collectAsStateWithFragment(initialValue = emptyList())

    // Extract navigation effects
    val navigateToSubject by effects.firstOrNull(
        DashboardEffect.NavigateToSubject::class.java
    )?.let { subjectId -> navController.navigate(DashboardScreen.route + "?subject=$subjectId") } ?: false

    val navigateToProgress by effects.firstOrNull(
        DashboardEffect.NavigateToProgress::class.java
    )?.let { _ -> navController.navigate(ProgressScreen.route) } ?: false

    val navigateToSettings by effects.firstOrNull(
        DashboardEffect.NavigateToSettings::class.java
    )?.let { _ -> navController.navigate(SettingsScreen.route) } ?: false

    // Reduced motion support
    val reducedMotion = AccessibilityManager.isReducedMotion

    // Calming background
    var animateAlpha by remember { Animatable(1f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (reducedMotion) {
                    _calmingBackground.first
                } else {
                    AnimatedBackground(
                        targetAlpha = animateAlpha.value,
                        reducedMotion = reducedMotion
                    )
                }
            ),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.Start
    ) {
        // Scrollable content area
        ScrollableColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            state = rememberScrollState()
        ) {
            // Top greeting and stats row
            greetingAndStatsRow(state, reducedMotion)

            // Divider
            Divider(modifier = Modifier.height(8.dp), color = _divider.first)

            // Daily learning goal card
            learningGoalCard(reducedMotion)

            // Streaks and points summary
            if (!reducedMotion) {
                streaksAndPointsRow(state, reducedMotion)
            }

            // Divider
            Divider(modifier = Modifier.height(8.dp), color = _divider.first)

            // Recommended activities
            recommendedActivitiesRow(state, reducedMotion)

            // Divider
            Divider(modifier = Modifier.height(8.dp), color = _divider.first)

            // Subject shortcuts
            subjectShortcutsRow(reducedMotion)

            // Divider
            Divider(modifier = Modifier.height(8.dp), color = _divider.first)

            // Recently accessed lessons
            recentlyAccessedRow(state, reducedMotion)

            // Divider
            Divider(modifier = Modifier.height(8.dp), color = _divider.first)

            // Continue Learning prominent CTA
            continueLearningCta(navController, reducedMotion)

            // Divider
            Divider(modifier = Modifier.height(8.dp), color = _divider.first)

            // Quick access to games
            gamesSectionRow(reducedMotion)
        }

        // Floating animation for the CTA
        if (!reducedMotion) {
            animateAlpha.value = if (animateAlpha.value < 1f) animateAlpha.target(1f) else animateAlpha.target(0.9f)
        }
    }

    /** Greeting and quick stats row at top */
    @Composable
    fun greetingAndStatsRow(
        state: DashboardState,
        reducedMotion: Boolean
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Personalized greeting
            Column(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.greeting,
                    style = headlineMedium.copy(
                        color = _darkText.first,
                        letterSpacing = 0.3.em
                    ),
                    textAlign = TextAlign.Start
                )

                Text(
                    text = "Ready to learn something new today?",
                    style = bodyMedium.copy(
                        color = _mediumText.first
                    ),
                    textAlign = TextAlign.Start
                )
            }

            // Quick stats summary
            if (!reducedMotion) {
                StatsSummaryCard(
                    completedLessons = state.completedLessons,
                    learningStreak = state.learningStreak,
                    totalPoints = state.totalPoints
                )
            } else {
                // Simplified stats in reduced motion
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "\(state.completedLessons) lessons",
                        style = bodySmall.copy(color = _mediumText.first)
                    )
                }
            }
        }
    }

    /** Card showing daily learning goal */
    @Composable
    fun learningGoalCard(reducedMotion: Boolean) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = SmallElevation,
            shape = RoundedCornerShape(12.dp),
            // Accessibility adaptation
            if (AccessibilityManager.preferences.highContrast) {
                modifier = modifier
                    .background(_mutedRed.first)
            }
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "Daily Learning Goal",
                    style = bodyMedium.copy(
                        color = _mediumText.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Spacer(Modifier.height(8.dp))

                // Goal progress
                Text(
                    text = "Complete 1 lesson or quiz today",
                    style = bodyLarge.copy(
                        color = _darkText.first,
                        fontWeight = FontWeight.Normal
                    )
                )

                Spacer(Modifier.height(8.dp))

                // Progress bar
                ProgressBar(
                    progress = 0.5f,  // Placeholder - would be calculated from actual progress
                    target = 1.0f,
                    // Accessible progress description
                    contentDescription = "Learning progress: 50% complete"
                )

                Spacer(Modifier.height(8.dp))

                // Start button
                Button(
                    onClick = {
                        // Navigate to subject explorer or start a lesson
                    },
                    modifier = Modifier.width(120.dp),
                    elevation = ButtonElevation
                ) {
                    Text(
                        text = "Start Now",
                        style = bodySmall.copy(
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }

    /** Summary of streaks and points */
    @Composable
    fun streaksAndPointsRow(
        state: DashboardState,
        reducedMotion: Boolean
    ) {
        if (reducedMotion) return

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = SmallElevation,
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                // Streak info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "\(state.learningStreak) day streak!",
                            style = bodyMedium.copy(
                                color = _gentleGreen.first,
                                fontWeight = FontWeight.SemiBold
                            )
                        )

                        Text(
                            text = "Learning consecutive days",
                            style = caption.copy(color = _lightText.first)
                        )
                    }

                    // Points display
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterStart,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "\(state.totalPoints) pts",
                            style = bodyMedium.copy(
                                color = _accentBlue.first,
                                fontWeight = FontWeight.SemiBold
                            )
                        )

                        Text(
                            text = "Total learning points",
                            style = caption.copy(color = _lightText.first)
                        )
                    }
                }
            }
        }
    }

    /** Card showing recommended activities */
    @Composable
    fun recommendedActivitiesRow(
        state: DashboardState,
        reducedMotion: Boolean
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = SmallElevation,
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Recommended for You",
                    style = bodyMedium.copy(
                        color = _darkText.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Spacer(Modifier.height(12.dp))

                // Recommendation chips
                if (state.recommendedActivities.isNotEmpty()) {
                    FlowLayout(
                        modifier = Modifier.fillMaxWidth(),
                        verticalSpacing = 8.dp,
                        horizontalSpacing = 8.dp
                    ) {
                        state.recommendedActivities.forEach { activity ->
                            activityChip(activity)
                        }
                    }
                } else {
                    Text(
                        text = "No recommendations yet",
                        style = bodySmall.copy(color = _mediumText.first)
                    )
                }
            }
        }
    }

    /** Activity chip component */
    @Composable
    fun activityChip(
        text: String,
        enabled: Boolean = true
    ) {
        OutlinedButton(
            onClick = {},
            modifier = Modifier.wrapContentDimensions(),
            background = _calmingBackground.first,
            border = BorderStroke(1.dp, _accentBlue.first),
            contentDescription = "\(activity) activity",
            // Accessibility
            importantForAccessibility = ImportantForAccessibility.Ayes
        ) {
            Text(
                text = text,
                style = bodySmall.copy(
                    color = _accentBlue.first,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }

    /** Subject shortcuts row */
    @Composable
    fun subjectShortcutsRow(reducedMotion: Boolean) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = SmallElevation,
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Subjects",
                    style = bodyMedium.copy(
                        color = _darkText.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Spacer(Modifier.height(12.dp))

                // Subject shortcut buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = ArrangementEvenly
                ) {
                    subjectShortcutButton(Subject.Mathematics, MathOrange.first, reducedMotion)
                    subjectShortcutButton(Subject.Physics, PhysicsBlue.first, reducedMotion)
                    subjectShortcutButton(Subject.Chemistry, ChemistryPurple.first, reducedMotion)
                }
            }
        }
    }

    /** Subject shortcut button */
    @Composable
    fun subjectShortcutButton(
        subject: Subject,
        color: Int,
        _reducedMotion: Boolean
    ) {
        Button(
            onClick = {
                // Navigate to subject explorer
                viewModel.handleIntent(DashboardIntent.OpenSubject(subject.id))
            },
            modifier = Modifier.width(100.dp).height(40.dp),
            elevation = ButtonElevation,
            // Background with subject color
            background = color.withAlpha(20),
            // Text color
            textColor = color,
            // Border
            border = BorderStroke(1.dp, color),
            // Accessibility content description
            contentDescription = "${subject.displayName} subject",
            importantForAccessibility = ImportantForAccessibility.Ayes
        ) {
            Text(
                text = subject.displayName,
                style = bodySmall.copy(
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }

    /** Recently accessed lessons row */
    @Composable
    fun recentlyAccessedRow(
        state: DashboardState,
        reducedMotion: Boolean
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = SmallElevation,
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Recently Accessed",
                    style = bodyMedium.copy(
                        color = _darkText.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Spacer(Modifier.height(8.dp))

                // Placeholder for recently accessed lessons
                // In full implementation, would show list of lesson cards
                Text(
                    text = "No recent lessons",
                    style = bodySmall.copy(color = _mediumText.first)
                )
            }
        }
    }

    /** Prominent Continue Learning CTA */
    @Composable
    fun continueLearningCta(
        navController: androidx.compose.navigation.NavHostController,
        reducedMotion: Boolean
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = LargeElevation,
            shape = RoundedCornerShape(20.dp),
            // Accessibility: high contrast background
            if (AccessibilityManager.preferences.highContrast) {
                modifier = modifier
                    .background(_mutedRed.first)
            }
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterStart
            ) {
                // Animated pulse effect for CTA
                if (!reducedMotion) {
                    Modifier.then(
                        animateScale as Animatable<Float, Float>
                            .target(1f)
                    )
                }

                // Main CTA text
                Text(
                    text = "Continue Learning",
                    style = headlineLarge.copy(
                        color = _darkText.first,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.3.em
                    ),
                    textAlign = TextAlign.Start
                )

                Spacer(Modifier.height(8.dp))

                // Subtitle
                Text(
                    text = "Pick up where you left off",
                    style = bodyMedium.copy(
                        color = _mediumText.first
                    )
                )

                Spacer(Modifier.height(16.dp))

                // Start button - prominent
                Button(
                    onClick = {
                        // Navigate to subject explorer (first subject)
                        navController.navigate(DashboardScreen.route + "?subject=mathematics")
                    },
                    modifier = Modifier.width(200.dp).height(56.dp),
                    elevation = ButtonElevation
                ) {
                    Text(
                        text = "Get Started",
                        style = bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }

    /** Games section row */
    @Composable
    fun gamesSectionRow(reducedMotion: Boolean) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = SmallElevation,
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Educational Games",
                    style = bodyMedium.copy(
                        color = _darkText.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Spacer(Modifier.height(8.dp))

                // Game quick access buttons
                if (!reducedMotion) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = ArrangementEvenly
                    ) {
                        gameQuickAccessButton(
                            gameType = "equation_builder",
                            icon = "calculate",
                            color = MathOrange.first
                        )
                        gameQuickAccessButton(
                            gameType = "physics_challenge",
                            icon = "physics",
                            color = PhysicsBlue.first
                        )
                    }
                } else {
                    // Simplified single button in reduced motion
                    OutlinedButton(
                        onClick = {},
                        modifier = Modifier.width(150.dp),
                        contentDescription = "Educational games",
                        importantForAccessibility = ImportantForAccessibility.Ayes
                    ) {
                        Text(text = "Games")
                    }
                }
            }
        }
    }

    /** Game quick access button */
    @Composable
    fun gameQuickAccessButton(
        gameType: String,
        icon: String,
        color: Int
    ) {
        Button(
            onClick = {
                // Navigate to game screen
                viewModel.handleIntent(DashboardIntent.GameSelected(gameType))
            },
            modifier = Modifier.width(80.dp).height(80.dp),
            elevation = ButtonElevation,
            // Background color
            background = color.withAlpha(15),
            // Border
            border = BorderStroke(1.dp, color),
            // Accessibility content description
            contentDescription = "\(gameType) game",
            importantForAccessibility = ImportantForAccessibility.Ayes
        ) {
            // Game icon
            Icon(
                imageVector = when (icon) {
                    "calculate" -> androidx.compose.material.icons.two_tone.Functions
                    "physics" -> androidx.compose.material.icons.two_tone.Polymer
                    else -> androidx.compose.material.icons.two_tone.Book
                },
                tint = color,
                contentDescription = "\(gameType) game icon"
            ).offset(x = 0.dp, y = -30.dp)

            // Game name
            Text(
                text = gameType.replace("_", " "),
                style = bodySmall.copy(
                    color = color,
                    fontWeight = FontWeight.SemiBold
                ),
                textAlign = TextAlign.Center
            ).offset(x = 0.dp, y = 30.dp)
        }
    }

    /** Animated background composition */
    @Composable
    fun AnimatedBackground(
        targetAlpha: Float,
        reducedMotion: Boolean
    ): Color {
        val alpha = if (reducedMotion) {
            1f
        } else {
            remember { Animatable(targetAlpha, tween(500)) { targetAlpha } }
        }
        return _calmingBackground.first.copy(alpha = alpha)
    }
}