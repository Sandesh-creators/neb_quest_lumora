// Lesson Screen - Interactive learning engine
// The core of the Inclusive Learning Platform - delivers engaging educational content

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.GraphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.importantForAccessibility
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.size
import androidx.compose.ui.util.rememberedCanvasVelocity
import com.inclusivelearning.platform.R
import com.inclusivelearning.platform.core.accessibility.AccessibilityManager
import com.inclusivelearning.platform.core.colors.*
import com.inclusivelearning.platform.core.typography.*
import com.inclusivelearning.platform.feature.lessons.*
import hilt.android.lifecycle.compose.hiltViewModel
import kotlinx.coroutines.flow.*
import kotlin.math.abs

@Composable
fun LessonScreen(
    lessonId: String = "mathematics_basic_arithmetic",
    navController: androidx.compose.navigation.NavHostController = rememberNavController()
) {
    val viewModel: LessonViewModel = hiltViewModel()

    // Collect state from ViewModel
    val state by viewModel.state.collectAsStateWithFragment(
        initialValue = LessonState()
    )

    // Collect effects for navigation
    val effects by viewModel.effects.collectAsStateWithFragment(initialValue = emptyList())

    // Extract navigation effects
    val navigateBack by effects.firstOrNull(
        LessonEffect.NavigateBack::class.java
    )?.let { _ -> navController.popBackStack() } ?: false

    // Reduced motion support
    val reducedMotion = AccessibilityManager.isReducedMotion

    // Load the lesson data
    var lesson by remember { mutableStateOf(Lesson(lessonId)) }

    // Initialize lesson when screen is composed
    // In full implementation, this would fetch from database/repository
    DisposableEffect(Unit) {
        loadLessonData(lessonId, viewModel, lesson)
    }

    // Background with calming color
    val lessonBackground = when (lesson.subject) {
        Subject.Mathematics -> MathOrange.first.withAlpha(5)
        Subject.Physics -> PhysicsBlue.first.withAlpha(5)
        Subject.Chemistry -> ChemistryPurple.first.withAlpha(5)
        else -> _calmingBackground.first
    }

    // Main content area
    GraphicsLayer(
        alpha = if (reducedMotion) 1f else 1f,
        clip = ClipShape.RoundedRectangleShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(lessonBackground,
                    contentScale = ContentScale.FillBounds),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.Start
        ) {
            // Lesson header with navigation back
            lessonHeader(lesson, reducedMotion, navigateBack)

            // Divider
            if (!reducedMotion) {
                Divider(modifier = Modifier.height(8.dp), color = _divider.first)
            }

            // Lesson content area
            lessonContentArea(lesson, reducedMotion)

            // Navigation bar at bottom
            lessonNavigationBar(lesson, reducedMotion, navController, viewModel)
        }
    }
}

/** Load lesson data from repository */
@Composable
fun loadLessonData(
    lessonId: String,
    viewModel: LessonViewModel,
    lesson: MutableState<Lesson>
) {
    // In a full implementation, this would fetch from the repository
    // For demo purposes, create sample lesson content
    val sampleLesson = when (lessonId) {
        "physics_motion" -> Lesson(
            id = "physics_motion",
            title = "Motion and Velocity",
            subtitle = "Understanding speed and direction",
            subject = Subject.Physics,
            difficulty = DifficultyLevel.Beginner,
            estimatedDuration = 20,
            explanation = "Motion is the change in position of an object over time. Velocity includes both speed and direction.",
            audioUrl = null,
            illustration = "motion_illustration",
            steps = listOf(
                LearningStep(
                    id = "step_1",
                    title = "Understanding Motion",
                    description = "Objects in motion change their position relative to a reference point.",
                    isInteractive = true,
                    interactiveContent = "motion_simulation"
                ),
                LearningStep(
                    id = "step_2",
                    title = "Velocity Concepts",
                    description = "Velocity is speed with a direction. A car moving 60 mph east has a specific velocity.",
                    isInteractive = true,
                    interactiveContent = "velocity_simulation"
                )
            ),
            knowledgeChecks = listOf(
                KnowledgeCheck(
                    id = "q_1",
                    question = "What is velocity?",
                    options = ["Speed only", "Speed with direction", "Distance only", "Time only"],
                    correctAnswer = 1,
                    explanation = "Velocity includes both magnitude (speed) and direction."
                )
            )
        )
        "mathematics_equations" -> Lesson(
            id = "mathematics_equations",
            title = "Linear Equations",
            subtitle = "Solving for unknown values",
            subject = Subject.Mathematics,
            difficulty = DifficultyLevel.Beginner,
            estimatedDuration = 25,
            explanation = "A linear equation states that two expressions are equal. Solving involves finding the value of the unknown variable.",
            audioUrl = null,
            illustration = "equations_illustration",
            steps = listOf(
                LearningStep(
                    id = "step_1",
                    title = "Equation Basics",
                    description = "An equation like x + 5 = 12 asks 'what number plus 5 equals 12?'",
                    isInteractive = true
                ),
                LearningStep(
                    id = "step_2",
                    title = "Solving Steps",
                    description = "To solve x + 5 = 12, subtract 5 from both sides: x = 12 - 5 = 7",
                    isInteractive = true
                )
            ),
            knowledgeChecks = listOf(
                KnowledgeCheck(
                    id = "q_2",
                    question = "Solve: x + 3 = 10",
                    options = ["7", "13", "30", "7"],
                    correctAnswer = 0,
                    explanation = "10 - 3 = 7, so x = 7"
                )
            )
        )
        "chemistry_atomic" -> Lesson(
            id = "chemistry_atomic",
            title = "Atomic Structure",
            subtitle = "Understanding atoms and electrons",
            subject = Subject.Chemistry,
            difficulty = DifficultyLevel.Intermediate,
            estimatedDuration = 30,
            explanation = "Atoms are the basic units of matter. They consist of a nucleus (protons and neutrons) surrounded by electrons.",
            audioUrl = null,
            illustration = "atomic_structure",
            steps = listOf(
                LearningStep(
                    id = "step_1",
                    title = "The Nucleus",
                    description = "The atom's center contains protons (positive) and neutrons (neutral).",
                    isInteractive = true
                ),
                LearningStep(
                    id = "step_2",
                    title = "Electron Orbitals",
                    description = "Electrons orbit the nucleus in shells. The outer shell determines chemical behavior.",
                    isInteractive = true
                )
            ),
            knowledgeChecks = listOf(
                KnowledgeCheck(
                    id = "q_3",
                    question = "Where are protons located?",
                    options = ["Orbiting electrons", "The nucleus", "Outside the atom", "In the shell"],
                    correctAnswer = 1,
                    explanation = "Protons are located in the atom's nucleus."
                )
            )
        )
        else -> Lesson(
            id = lessonId,
            title = "Lesson",
            subtitle = "Content loading...",
            subject = Subject.Mathematics,
            difficulty = DifficultyLevel.Beginner,
            estimatedDuration = 15,
            explanation = "Lesson content is loading. Please try again.",
            audioUrl = null,
            illustration = null,
            steps = emptyList(),
            knowledgeChecks = emptyList()
        )
    }

    lesson.value = sampleLesson
}

/** Lesson header with back navigation */
@Composable
fun lessonHeader(
    lesson: Lesson,
    reducedMotion: Boolean,
    navigateBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Back button
        Button(
            onClick = navigateBack,
            modifier = Modifier.width(40.dp).height(40.dp),
            elevation = 0.dp,
            // Accessibility content description
            contentDescription = "Go back",
            importantForAccessibility = ImportantForAccessibility.Ayes
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.two_tone.ArrowBack,
                tint = _darkText.first,
                contentDescription = "Back button",
                modifier = Modifier.size(24.dp)
            )
        }

        // Lesson title with subject color
        Column(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = lesson.title,
                style = dyslexiaHeadingLarge.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Text(
                text = lesson.subtitle,
                style = bodyMedium.copy(
                    color = _mediumText.first
                )
            )
        }

        // Favorite/remark button
        Button(
            onClick = {},
            modifier = Modifier.width(40.dp).height(40.dp),
            elevation = 0.dp,
            // Accessibility content description
            contentDescription = "Add to favorites",
            importantForAccessibility = ImportantForAccessibility.Ayes
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.two_tone.Favorite,
                tint = _accentBlue.first,
                contentDescription = "Favorite button",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/** Main lesson content area */
@Composable
fun lessonContentArea(
    lesson: Lesson,
    reducedMotion: Boolean
) {
    // Scrollable content
    ScrollableColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        state = rememberScrollState()
    ) {
        // Explanation text
        explanationSection(lesson.explanation, reducedMotion)

        // Divider
        if (!reducedMotion) {
            Divider(modifier = Modifier.height(8.dp), color = _divider.first)
        }

        // Steps/learning path
        if (lesson.steps.isNotEmpty()) {
            stepsSection(lesson.steps, reducedMotion)
        }

        // Divider
        if (!reducedMotion && lesson.steps.isNotEmpty()) {
            Divider(modifier = Modifier.height(8.dp), color = _divider.first)
        }

        // Knowledge checks/quiz
        if (lesson.knowledgeChecks.isNotEmpty()) {
            knowledgeCheckSection(lesson.knowledgeChecks, reducedMotion, viewModel :: LessonViewModel::class.java)
        }
    }
}

/** Explanation text section */
@Composable
fun explanationSection(
    explanation: String,
    _reducedMotion: Boolean
) {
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
            Text(
                text = explanation,
                style = bodyLarge.copy(
                    color = _darkText.first,
                    lineHeight = 24.sp,
                    letterSpacing = 0.5.em
                )
            )
        }
    }
}

/** Steps learning path section */
@Composable
fun stepsSection(
    steps: List<LearningStep>,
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
                text = "Learn Step by Step",
                style = bodyMedium.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Spacer(Modifier.height(12.dp))

            // Each step
            steps.forEachIndexed { index, step ->
                StepCard(step = step, index = index, reducedMotion = _reducedMotion)
            }
        }
    }
}

/** Individual step card */
@Composable
fun StepCard(
    step: LearningStep,
    index: Int,
    reducedMotion: Boolean
) {
    OutlinedButton(
        onClick = {},
        modifier = Modifier
            .fillMaxWidth()
            .height(reducedMotion ? 48.dp : 64.dp),
        background = _calmingBackground.first,
        border = BorderStroke(
            1.dp,
            if (index % 2 == 0) _accentBlue.first else _physicsBlue.first
        ),
        contentDescription = step.title,
        importantForAccessibility = ImportantForAccessibility.Ayes
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Step info
            Column(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = step.title,
                    style = bodyMedium.copy(
                        color = _darkText.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                if (step.description != null) {
                    Text(
                        text = step.description,
                        style = bodySmall.copy(
                            color = _mediumText.first
                        )
                    )
                }
            }

            // Step indicator
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(24.dp)
                    .background(
                        _accentBlue.first,
                        shape = RoundedCornerShape(4.dp)
                    ),
                contentAlignment = Center,
                contentDescription = "Step \(index + 1)",
                importantForAccessibility = ImportantForAccessibility.Ayes
            ) {
                Text(
                    text = "${index + 1}",
                    style = caption.copy(color = _calmingBackground.first)
                )
            }
        }
    }
}

/** Knowledge check/quiz section */
@Composable
fun knowledgeCheckSection(
    checks: List<KnowledgeCheck>,
    reducedMotion: Boolean,
    viewModelRef: KClass<LessonViewModel>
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
                text = "Knowledge Check",
                style = bodyMedium.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Spacer(Modifier.height(12.dp))

            // Each knowledge check
            checks.forEach { check ->
                KnowledgeCheckCard(check = check, reducedMotion = reducedMotion)
            }
        }
    }
}

/** Individual knowledge check card */
@Composable
fun KnowledgeCheckCard(
    check: KnowledgeCheck,
    reducedMotion: Boolean
) {
    OutlinedButton(
        onClick = {},
        modifier = Modifier.fillMaxWidth().height(reducedMotion ? 64.dp : 80.dp),
        background = _calmingBackground.first,
        border = BorderStroke(1.dp, _accentBlue.first),
        contentDescription = check.question,
        importantForAccessibility = ImportantForAccessibility.Ayes
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            // Question text
            Text(
                text = check.question,
                style = bodyMedium.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Spacer(Modifier.height(8.dp))

            // Options (for multiple choice) or true/false
            when (check.options) {
                is List<*> -> {
                    // Multiple choice options
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = ArrangementEvenly
                    ) {
                        check.options.forEachIndexed { optionIndex, option ->
                            optionButton(
                                option = option,
                                isCorrect = optionIndex == check.correctAnswer,
                                reducedMotion = reducedMotion
                            )
                        }
                    }
                }
                else -> {
                    // True/False
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = ArrangementEvenly
                    ) {
                        optionButton(
                            option = "True",
                            isCorrect = check.correctAnswer == 0,
                            reducedMotion = reducedMotion
                        )

                        optionButton(
                            option = "False",
                            isCorrect = check.correctAnswer == 1,
                            reducedMotion = reducedMotion
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Explanation (always visible for accessibility)
            Text(
                text = "⚡ ${check.explanation}",
                style = caption.copy(
                    color = _accentBlue.first,
                    fontStyle = italic
                ),
                // Accessibility: collapsed by default, expandable
                // In full implementation, would be toggleable
                // Modifier = Modifier.if (!check.isAnswered) {
                //     .semantics { collapseableLineViaGroup() }
                // }
            )
        }
    }
}

/** Multiple choice / true-false option button */
@Composable
fun optionButton(
    option: String,
    isCorrect: Boolean,
    reducedMotion: Boolean
) {
    OutlinedButton(
        onClick = {},
        modifier = Modifier.width(80.dp).height(36.dp),
        background = if (isCorrect) _gentleGreen.first.withAlpha(20) else _calmingBackground.first,
        border = BorderStroke(
            1.dp,
            if (isCorrect) _gentleGreen.first else _accentBlue.first
        ),
        contentDescription = option,
        importantForAccessibility = ImportantForAccessibility.Ayes
    ) {
        Text(
            text = option,
            style = bodySmall.copy(
                color = if (isCorrect) _gentleGreen.first else _darkText.first,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

/** Step progress card UI */
@Composable
fun StepCardComposable(
    step: LearningStep,
    index: Int,
    reducedMotion: Boolean
) {
    // This is a composable version for use in different contexts
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = SmallElevation,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step \(index + 1): \(step.title)",
                    style = bodyMedium.copy(
                        color = _darkText.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier.width(32.dp).height(32.dp),
                    background = _accentBlue.first,
                    shape = RoundedCornerShape(8.dp),
                    contentAlignment = Center,
                    contentDescription = "Step \(index + 1) completed"
                ) {
                    Text(
                        text = "\(index + 1)",
                        style = caption.copy(color = _calmingBackground.first)
                    )
                }
            }

            if (step.description != null) {
                Text(
                    text = step.description,
                    style = bodySmall.copy(color = _mediumText.first)
                )
            }
        }
    }
}

/** Lesson navigation bar at bottom */
@Composable
fun lessonNavigationBar(
    lesson: Lesson,
    reducedMotion: Boolean,
    navController: androidx.compose.navigation.NavHostController,
    viewModel: LessonViewModel
) {
    Card(
        modifier = Modifier.fillMaxHeight(),
        elevation = SmallElevation,
        shape = RoundedCornerShape(16.dp),
        background = _calmingBackground.first
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterStart
        ) {
            // Progress info
            HStack(
                verticalAlignment = Alignment.Center
            ) {
                Text(
                    text = "\(lesson.progress * 100).toInt%",
                    style = bodyMedium.copy(
                        color = _accentBlue.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Text(
                    text = "/ 100%",
                    style = bodySmall.copy(color = _mediumText.first)
                )
            }

            Spacer(Modifier.height(8.dp))

            // Control buttons
            if (lesson.knowledgeChecks.isNotEmpty()) {
                // Quiz button
                Button(
                    onClick = {
                        // Navigate to quiz or start quiz
                        viewModel.handleIntent(LessonIntent.StartQuiz(lesson.id))
                    },
                    modifier = Modifier.width(120.dp).height(44.dp),
                    elevation = ButtonElevation,
                    background = _accentBlue.first,
                    contentDescription = "Take quiz on \(lesson.title)",
                    importantForAccessibility = ImportantForAccessibility.Ayes
                ) {
                    Text(
                        text = "Take Quiz",
                        style = bodySmall.copy(
                            color = _calmingBackground.first,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Complete button
            if (lesson.isCompleted) {
                Button(
                    onClick = {
                        // Mark as completed and navigate back
                        viewModel.handleIntent(LessonIntent.MarkCompleted(lesson.id))
                    },
                    modifier = Modifier.width(120.dp).height(44.dp),
                    elevation = ButtonElevation,
                    background = _gentleGreen.first,
                    contentDescription = "Lesson complete",
                    importantForAccessibility = ImportantForAccessibility.Ayes
                ) {
                    Text(
                        text = "Completed!",
                        style = bodySmall.copy(
                            color = _calmingBackground.first,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            } else {
                // Continue button
                Button(
                    onClick = {
                        // Mark progress and continue
                        // In full implementation, would update lesson progress
                    },
                    modifier = Modifier.width(120.dp).height(44.dp),
                    elevation = ButtonElevation,
                    background = _warmOrange.first,
                    contentDescription = "Continue lesson",
                    importantForAccessibility = ImportantForAccessibility.Ayes
                ) {
                    Text(
                        text = "Continue",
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

/** Lesson intent sealed interface */
sealed interface LessonIntent {
    data object Refresh : LessonIntent
    data class StartQuiz(val lessonId: String) : LessonIntent
    data class MarkCompleted(val lessonId: String) : LessonIntent
    data class NavigateBack : LessonIntent
}

/** Lesson effect sealed interface */
sealed interface LessonEffect {
    data class NavigateBack : LessonEffect
    data class ShowQuiz : LessonEffect
    data class LessonCompleted : LessonEffect
}

/** Lesson ViewModel following MVI architecture */
@HiltViewModel
class LessonViewModel @Inject constructor(
    private val repository: LearningRepository = LearningRepositoryImpl(
        databaseProvider = DatabaseProvider.getInstance(),
        onboardingDataSource = OnboardingDataSource(),
        progressDataSource = ProgressDataSource()
    )
) : ObservableViewModel() {

    private val _state = MutableStateFlow(LessonState())
    val state: StateFlow<LessonState> = _state.asStateFlow()

    init {
        // Load initial lesson state
    }

    /** Handle user intent from lesson screen */
    fun handleIntent(intent: LessonIntent) {
        when (intent) {
            is LessonIntent.Refresh -> loadLessonState()
            is LessonIntent.StartQuiz -> {
                // Navigate to quiz screen
                emitEffect(LessonEffect.ShowQuiz)
            }
            is LessonIntent.MarkCompleted -> {
                // Mark lesson as completed
                emitEffect(LessonEffect.LessonCompleted)
            }
            is LessonIntent.NavigateBack -> {
                emitEffect(LessonEffect.NavigateBack)
            }
        }
    }

    /** Load lesson state from repository */
    private fun loadLessonState() {
        // Fetch lesson from database
        // Update UI state
    }
}

/** Lesson UI State - immutable state for lesson composition */
data class LessonState(
    val lesson: Lesson = Lesson(
        id = "",
        title = "",
        subtitle = "",
        subject = Subject.Mathematics,
        difficulty = DifficultyLevel.Beginner,
        estimatedDuration = 15,
        explanation = "",
        audioUrl = null,
        illustration = null,
        steps = emptyList(),
        knowledgeChecks = emptyList(),
        isCompleted = false,
        progress = 0f
    ),
    val isLoading: Boolean = false,
    val showQuiz: Boolean = false,
    val quizCompleted: Boolean = false,
    val errorMessage: String? = null
)