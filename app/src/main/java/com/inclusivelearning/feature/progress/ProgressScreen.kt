// Progress Screen - Learning progress and achievements dashboard
// Visualizes user progress, streaks, and accomplishments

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
import com.inclusivelearning.platform.feature.progress.*
import hilt.android.lifecycle.compose.hiltViewModel
import kotlinx.coroutines.flow.collectAsStateWithFragment

@Composable
fun ProgressScreen(
    navController: androidx.compose.navigation.NavHostController = rememberNavController()
) {
    val viewModel: ProgressViewModel = hiltViewModel()

    // Collect state from ViewModel
    val state by viewModel.state.collectAsStateWithFragment(
        initialValue = ProgressState()
    )

    // Collect effects for navigation
    val effects by viewModel.effects.collectAsStateWithFragment(initialValue = emptyList())

    // Extract navigation effects
    val navigateBack by effects.firstOrNull(
        ProgressEffect.NavigateBack::class.java
    )?.let { _ -> navController.popBackStack() } ?: false

    // Reduced motion support
    val reducedMotion = AccessibilityManager.isReducedMotion

    // Color theme based on accessibility preferences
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
        // Scrollable progress content
        ScrollableColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            state = rememberScrollState()
        ) {
            // Header
            progressHeader(reducedMotion)

            // User progress summary
            userProgressSummary(state.userProgress, reducedMotion)

            // Subject progress sections
            if (state.subjectProgresses.isNotEmpty()) {
                subjectProgressSections(state.subjectProgresses, reducedMotion)
            } else {
                Text(
                    text = "No progress data available",
                    style = bodyMedium.copy(color = _mediumText.first),
                    textAlign = TextAlign.Center
                )
            }

            // Achievements section
            achievementSection(state.unlockedAchievements, reducedMotion)

            // Back button
            if (!reducedMotion) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        viewModel.handleIntent(ProgressIntent.DismissAchievementPopup)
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

/** Progress header */
@Composable
fun progressHeader(reducedMotion: Boolean) {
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
                text = "My Progress",
                style = dyslexiaHeadingLarge.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            if (!reducedMotion) {
                Text(
                    text = "Track your learning journey and achievements",
                    style = bodyMedium.copy(color = _mediumText.first)
                )
            }
        }
    }
}

/** User progress summary card */
@Composable
fun userProgressSummary(
    progress: UserProgress,
    reducedMotion: Boolean
) {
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
            // Streak indicator
            HStack(verticalAlignment = Alignment.Center) {
                // Streak badge
                Box(
                    modifier = Modifier.width(60.dp).height(60.dp),
                    background = _accentBlue.first,
                    shape = RoundedCornerShape(30.dp),
                    contentAlignment = Center,
                    contentDescription = "Learning streak badge",
                    importantForAccessibility = ImportantForAccessibility.Ayes
                ) {
                    Text(
                        text = "\(progress.learningStreak)+",
                        style = headlineMedium.copy(
                            color = _calmingBackground.first,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }

                Spacer(Modifier.width(16.dp))

                // Streak description
                Column(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Learning Streak",
                        style = bodyMedium.copy(
                            color = _mediumText.first,
                            fontWeight = FontWeight.SemiBold
                        )
                    )

                    Text(
                        text = "\(progress.learningStreak) consecutive days",
                        style = bodySmall.copy(color = _lightText.first)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Total points
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "\(progress.totalPoints) pts",
                    style = bodyMedium.copy(
                        color = _accentBlue.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Text(
                    text = "Total Points",
                    style = caption.copy(color = _lightText.first)
                )
            }

            // Completed lessons
            Spacer(Modifier.height(4.dp))

            Text(
                text = "\(progress.totalLessonsCompleted) lessons completed",
                style = bodySmall.copy(color = _mediumText.first)
            )
        }
    }
}

/** Subject progress sections */
@Composable
fun subjectProgressSections(
    subjects: List<SubjectProgress>,
    reducedMotion: Boolean
) {
    // Each subject gets a progress card
    subjects.forEachIndexed { index, subjectProgress ->
        subjectProgressCard(
            subject = subjectProgress.subject,
            progress = subjectProgress.progressPercentage,
            completed = subjectProgress.completedTopics.size(),
            total = /* total topics for subject */ 10,
            isActive = subjectProgress.isActive,
            reducedMotion = reducedMotion
        )

        // Separator between subjects
        if (index < subjects.size - 1) {
            Divider(modifier = Modifier.height(8.dp), color = _divider.first)
        }
    }
}

/** Individual subject progress card */
@Composable
fun subjectProgressCard(
    subject: Subject,
    progress: Float,
    completed: Int,
    total: Int,
    isActive: Boolean,
    reducedMotion: Boolean
) {
    val progressPercent = (progress * 100).toInt()
    val subjectColor = when (subject) {
        Subject.Mathematics -> MathOrange.first
        Subject.Physics -> PhysicsBlue.first
        Subject.Chemistry -> ChemistryPurple.first
        Subject.Biology -> GentleGreen.first
        else -> _accentBlue.first
    }

    OutlinedButton(
        onClick = {},
        modifier = Modifier.fillMaxWidth().height(reducedMotion ? 60.dp : 80.dp),
        background = if (isActive) subjectColor.first.withAlpha(30) else _calmingBackground.first,
        border = BorderStroke(
            2.dp,
            if (isActive) subjectColor.first else _lightText.first
        ),
        contentDescription = "${subject.displayName} progress",
        importantForAccessibility = ImportantForAccessibility.Ayes
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterStart
        ) {
            // Subject title
            Text(
                text = subject.displayName,
                style = dyslexiaHeadingMedium.copy(
                    color = subjectColor,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Spacer(Modifier.height(4.dp))

            // Progress bar
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$progressPercent%",
                    style = bodyMedium.copy(
                        color = subjectColor,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                // Visual progress bar
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(8.dp)
                        .background(_calmingBackground.first)
                        .clip(RoundedCornerShape(4.dp)),
                    contentAlignment = Center,
                    // Progress fill
                    content = Box(
                        modifier = Modifier
                            .width((progressPercent / 100) * 120.dp)
                            .height(8.dp)
                            .background(subjectColor.first)
                            .clip(RoundedCornerShape(4.dp))
                    )
                )

                Spacer(Modifier.height(4.dp))

                // Completed/total
                Text(
                    text = "$completed of $total topics",
                    style = bodySmall.copy(color = _mediumText.first)
                )
            }

            Spacer(Modifier.height(4.dp))

            // Accessibility label
            Text(
                text = "Progress: $progressPercent% complete",
                style = caption.copy(color = _mediumText.first)
            )
        }
    }
}

/** Achievements section */
@Composable
fun achievementSection(
    achievements: List<LearningAchievement>,
    reducedMotion: Boolean
) {
    if (achievements.isEmpty()) return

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
                text = "Achievements",
                style = bodyMedium.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Spacer(Modifier.height(8.dp))

            // Display unlocked achievements
            if (achievements.isNotEmpty()) {
                // Show first few achievements
                achievements.take(3).forEach { achievement ->
                    achievementRow(achievement)
                }
            } else {
                Text(
                    text = "No achievements yet",
                    style = bodySmall.copy(color = _mediumText.first)
                )
            }
        }
    }
}

/** Individual achievement row */
@Composable
fun achievementRow(
    achievement: LearningAchievement
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Achievement icon
        Box(
            modifier = Modifier.width(32.dp).height(32.dp),
            background = _accentBlue.first,
            shape = RoundedCornerShape(8.dp),
            contentAlignment = Center,
            contentDescription = achievement.name,
            importantForAccessibility = ImportantForAccessibility.Ayes
        ) {
            Text(
                text = achievement.icon.isNotEmpty() ? "A" : "●",
                style = bodySmall.copy(color = _calmingBackground.first)
            )
        }

        // Achievement details
        Column(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.Center
        ) {
            Text(
                text = achievement.name,
                style = bodySmall.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Text(
                text = achievement.description,
                style = caption.copy(color = _lightText.first),
                // Truncate long descriptions
                overflow = TextOverflow.Ellipsis,
                maxLines = 1
            )
        }

        // Unlock date
        Text(
            text = /* unlock date formatting */ "",
            style = caption.copy(color = _mediumText.first)
        )
    }
}