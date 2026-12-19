// Subject Screen - Explorer for individual subjects
// Shows available topics, progress, and learning path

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
import androidx.compose.ui.unit.size
import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager
import com.inclusivelearning.platform.core.colors.*
import com.inclusivelearning.platform.core.typography.*
import com.inclusivelearning.platform.feature.subjects.*
import hilt.android.lifecycle.compose.hiltViewModel
import kotlinx.coroutines.flow.collectAsStateWithFragment

@Composable
fun SubjectScreen(
    subjectId: String = "mathematics",
    navController: androidx.compose.navigation.NavHostController = rememberNavController()
) {
    val viewModel: SubjectExplorationViewModel = hiltViewModel()

    // Collect state from ViewModel
    val state by viewModel.state.collectAsStateWithFragment(
        initialValue = SubjectExplorationState()
    )

    // Collect effects for navigation
    val effects by viewModel.effects.collectAsStateWithFragment(initialValue = emptyList())

    // Extract navigation effects
    val navigateToLesson by effects.firstOrNull(
        SubjectExplorationEffect.NavigateToLesson::class.java
    )?.let { lessonId ->
        navController.navigate(SubjectScreen.route + "?lesson=$lessonId")
    } ?: false

    // Determine subject from ID
    val subject = when (subjectId) {
        "mathematics" -> Subject.Mathematics
        "physics" -> Subject.Physics
        "chemistry" -> Subject.Chemistry
        "biology" -> Subject.Biology
        else -> Subject.Mathematics
    }

    // Reduced motion support
    val reducedMotion = AccessibilityManager.isReducedMotion

    // Subject-specific colors
    val subjectColor = when (subject) {
        Subject.Mathematics -> MathOrange.first
        Subject.Physics -> PhysicsBlue.first
        Subject.Chemistry -> ChemistryPurple.first
        Subject.Biology -> GentleGreen.first
        else -> _accentBlue.first
    }

    // Background tint for this subject
    val subjectBackground = subjectColor.withAlpha(15)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                subjectBackground,
                contentScale = ContentScale.FillBounds
            ),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.Start
    ) {
        // Scrollable content
        ScrollableColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            state = rememberScrollState()
        ) {
            // Header with subject title and progress
            subjectHeader(subject, state.progress, reducedMotion)

            // Topics grid or list
            topicsList(subject, state.topicProgress, reducedMotion)

            // See all topics button
            seeAllTopicsButton(subject, navController, reducedMotion)

            // Quick start CTA
            quickStartCTA(subject, navController, reducedMotion)
        }
    }

    /** Subject header with title and progress */
    @Composable
    fun subjectHeader(
        subject: Subject,
        progress: Float,
        _reducedMotion: Boolean
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = MediumElevation,
            shape = RoundedCornerShape(16.dp),
            // Subject background
            background = subjectColor.withAlpha(10)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                // Subject title with color
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = subject.displayName,
                        style = dyslexiaHeadingLarge.copy(
                            color = subjectColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    )

                    Spacer(Modifier.width(8.dp))

                    // Progress indicator
                    ProgressBar(
                        progress = progress,
                        target = 1.0f,
                        // Accessible description
                        contentDescription = "${subject.displayName} progress: ${(progress * 100).toInt()}% complete"
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Tagline/description
                Text(
                    text = _getSubjectTagline(subject),
                    style = bodyMedium.copy(
                        color = _mediumText.first
                    )
                )
            }
        }
    }

    /** Get tagline for each subject */
    @Composable
    fun _getSubjectTagline(subject: Subject): String {
        return when (subject) {
            Subject.Mathematics -> "Master mathematical thinking through interactive problems"
            Subject.Physics -> "Explore the fundamental laws of our universe"
            Subject.Chemistry -> "Discover the building blocks of matter"
            Subject.Biology -> "Explore life and living systems"
            else -> "Learn and explore"
        }
    }

    /** Topics list showing available lessons */
    @Composable
    fun topicsList(
        subject: Subject,
        topicProgress: List<TopicProgress>,
        _reducedMotion: Boolean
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
                    text = "Topics",
                    style = bodyMedium.copy(
                        color = _darkText.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Spacer(Modifier.height(12.dp))

                // Topic cards
                if (topicProgress.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        topicProgress.forEachIndexed { index, topic ->
                            topicCard(
                                subject = subject,
                                topic = topic,
                                index = index,
                                reducedMotion = _reducedMotion
                            )
                        }
                    }
                } else {
                    // No topics message
                    Text(
                        text = "No topics available yet",
                        style = bodySmall.copy(color = _mediumText.first)
                    )
                }
            }
        }
    }

    /** Individual topic/progress card */
    @Composable
    fun topicCard(
        subject: Subject,
        topic: TopicProgress,
        index: Int,
        reducedMotion: Boolean
    ) {
        val isCompleted = topic.completed
        val progressPercent = topic.progress * 100

        OutlinedButton(
            onClick = {
                // Navigate to lesson
                viewModel.handleIntent(SubjectExplorationEffect.NavigateToLesson(
                    lessonId = topic.lessonId,
                    subjectId = subject.id
                ))
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(_reducedMotion ? 48.dp : 72.dp),
            // Background with subject color adaptation
            background = if (isCompleted) {
                _calmingBackground.first
            } else {
                subjectColor.withAlpha(15)
            },
            border = BorderStroke(
                2.dp,
                if (isCompleted) _gentleGreen.first else subjectColor
            ),
            // Accessibility content description
            contentDescription = "${topic.topicName} - ${topic.lessonTitle}",
            importantForAccessibility = ImportantForAccessibility.Ayes
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Topic information
                Column(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = topic.topicName,
                        style = bodyMedium.copy(
                            color = if (isCompleted) _gentleGreen.first else _darkText.first,
                            fontWeight = FontWeight.SemiBold
                        )
                    )

                    Text(
                        text = topic.lessonTitle,
                        style = bodySmall.copy(
                            color = if (isCompleted) _mediumText.first else _mediumText.first,
                            fontWeight = FontWeight.Normal
                        )
                    )
                }

                // Progress indicator on right
                if (!isCompleted) {
                    Column(
                        alignment = Alignment.CenterEnd,
                        verticalArrangement = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${progressPercent.toInt()}%",
                            style = bodySmall.copy(
                                color = subjectColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        )

                        // Visual progress bar
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .background(subjectColor.first,
                                    shape = RoundedCornerShape(2.dp))
                                .if (!isCompleted) {
                                    // Animate fill
                                }
                        )
                    }
                }
            }
        }
    }

    /** See all topics button */
    @Composable
    fun seeAllTopicsButton(
        subject: Subject,
        navController: androidx.compose.navigation.NavHostController,
        _reducedMotion: Boolean
    ) {
        Button(
            onClick = {
                // Navigate to full topic list
            },
            modifier = Modifier
                .width(140.dp)
                .height(40.dp)
                .padding(vertical = 8.dp),
            elevation = ButtonElevation,
            background = _calmingBackground.first,
            textColor = subjectColor,
            border = BorderStroke(1.dp, subjectColor),
            contentDescription = "View all \(subject.displayName) topics",
            importantForAccessibility = ImportantForAccessibility.Ayes
        ) {
            Text(
                text = "See All",
                style = bodySmall.copy(
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }

    /** Quick start CTA - start first lesson */
    @Composable
    fun quickStartCTA(
        subject: Subject,
        navController: androidx.compose.navigation.NavHostController,
        _reducedMotion: Boolean
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = LargeElevation,
            shape = RoundedCornerShape(16.dp),
            background = subjectColor.withAlpha(15)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                // Icon/visual
                Icon(
                    imageVector = _getSubjectIcon(subject),
                    tint = subjectColor,
                    contentDescription = "${subject.displayName} icon",
                    modifier = Modifier.size(48.dp)
                )

                Spacer(Modifier.height(12.dp))

                // CTA text
                Text(
                    text = "Start Learning",
                    style = bodyLarge.copy(
                        color = subjectColor,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.em
                    )
                )

                Spacer(Modifier.height(4.dp))

                // Subtitle
                Text(
                    text = "Begin with a \(subject.displayName.lowercase()) lesson",
                    style = bodySmall.copy(
                        color = _mediumText.first
                    )
                )

                Spacer(Modifier.height(12.dp))

                // Start button
                Button(
                    onClick = {
                        // Navigate to first lesson of this subject
                        navController.navigate(
                            SubjectScreen.route + "?lesson=\(subject.id\)_basic_arithmetic"
                        )
                    },
                    modifier = Modifier.width(160.dp).height(44.dp),
                    elevation = ButtonElevation,
                    background = subjectColor,
                    contentDescription = "Start \(subject.displayName) lessons",
                    importantForAccessibility = ImportantForAccessibility.Ayes
                ) {
                    Text(
                        text = "Begin",
                        style = bodySmall.copy(
                            color = _calmingBackground.first,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }

    /** Get subject icon resource */
    @Composable
    fun _getSubjectIcon(subject: Subject): Int {
        return when (subject) {
            Subject.Mathematics -> androidx.compose.material.icons.two_tone.Functions
            Subject.Physics -> androidx.compose.material.icons.two_tone.Polymer
            Subject.Chemistry -> androidx.compose.material.icons.two_tone.Molecule
            Subject.Biology -> androidx.compose.material.icons.two_tone.Leaf
            else -> androidx.compose.material.icons.two_tone.Book
        }
    }
}