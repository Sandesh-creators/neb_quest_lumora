// Quiz Screen - Educational quiz interface
// Supports multiple choice and true/false questions with immediate feedback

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
import com.inclusivelearning.platform.feature.quizzes.*
import hilt.android.lifecycle.compose.hiltViewModel
import kotlinx.coroutines.flow.*
import kotlin.random.Random

@Composable
fun QuizScreen(
    lessonId: String = "mathematics_basic_arithmetic",
    navController: androidx.compose.navigation.NavHostController = rememberNavController()
) {
    val viewModel: QuizViewModel = hiltViewModel()

    // Collect state from ViewModel
    val state by viewModel.state.collectAsStateWithFragment(
        initialValue = QuizState()
    )

    // Collect effects for navigation
    val effects by viewModel.effects.collectAsStateWithFragment(initialValue = emptyList())

    // Extract navigation effects
    val navigateBack by effects.firstOrNull(
        QuizEffect.NavigateBack::class.java
    )?.let { _ -> navController.popBackStack() } ?: false

    val navigateToResults by effects.firstOrNull(
        QuizEffect.NavigateToResults::class.java
    )?.let { _ -> navController.navigate("quiz_results") } ?: false

    // Reduced motion support
    val reducedMotion = AccessibilityManager.isReducedMotion

    // Quiz color based on subject
    val quizColor = when (lessonId) {
        "physics_" -> PhysicsBlue.first
        "chemistry_" -> ChemistryPurple.first
        else -> MathOrange.first
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                _calmingBackground.first,
                contentScale = ContentScale.FillBounds
            ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        // Scrollable quiz content
        ScrollableColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            state = rememberScrollState()
        ) {
            // Header
            quizHeader(lessonId, reducedMotion)

            // Divider
            if (!reducedMotion) {
                Divider(modifier = Modifier.height(8.dp), color = _divider.first)
            }

            // Quiz state display
            quizStateDisplay(state, reducedMotion)

            // Question display
            if (state.question != null) {
                questionDisplay(state.question!!, reducedMotion)
            } else {
                Text(
                    text = "Loading quiz question...",
                    style = bodyMedium.copy(color = _mediumText.first),
                    textAlign = TextAlign.Center
                )
            }

            // Answer options
            if (state.question != null && !state.isQuizCompleted && !state.isAnswered) {
                answerOptions(state.question, reducedMotion, viewModel)
            }

            // Feedback area
            if (state.showFeedback && state.question != null) {
                feedbackDisplay(
                    isCorrect = state.isCorrect,
                    message = state.feedbackMessage,
                    reducedMotion
                )
            }

            // Navigation controls
            if (state.isQuizCompleted) {
                completionControls(navController, reducedMotion, viewModel)
            }
        }
    }
}

/** Quiz header */
@Composable
fun quizHeader(lessonId: String, reducedMotion: Boolean) {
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
                text = "Quiz",
                style = headlineMedium.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Text(
                text = "Test your understanding",
                style = bodyMedium.copy(color = _mediumText.first)
            )
        }
    }
}

/** Quiz state display */
@Composable
fun quizStateDisplay(
    state: QuizState,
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
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Question ${state.currentQuestionIndex + 1} of ${state.totalQuestions}",
                style = bodyMedium.copy(
                    color = _accentBlue.first,
                    fontWeight = FontWeight.SemiBold
                )
            )

            // Score display
            HStack(verticalAlignment = Alignment.Center) {
                Text(
                    text = "Score: ${state.score}",
                    style = bodySmall.copy(color = _gentleGreen.first)
                )

                Spacer(Modifier.width(16.dp))

                Text(
                    text = "${if (state.isCorrect) "✓" else "✗"}",
                    style = bodySmall.copy(
                        color = if (state.isCorrect) _gentleGreen.first else _mutedRed.first
                    )
                )
            }
        }
    }
}

/** Question display */
@Composable
fun questionDisplay(
    question: QuizQuestion,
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
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            // Question text with accessibility
            Text(
                text = question.question,
                style = bodyLarge.copy(
                    color = _darkText.first,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 20.sp
                )
            )

            Spacer(Modifier.height(12.dp))

            // Question type indicator
            Text(
                text = question.displayName,
                style = bodySmall.copy(color = _mediumText.first, fontStyle = italic)
            )
        }
    }
}

/** Answer option button */
@Composable
fun answerOptionButton(
    optionText: String,
    isSelected: Boolean,
    isCorrect: Boolean?,
    onSelect: () -> Unit,
    reducedMotion: Boolean
) {
    OutlinedButton(
        onClick = onSelect,
        modifier = Modifier.width(80.dp).height(36.dp),
        background = when {
            isSelected -> when (isCorrect) {
                true -> _gentleGreen.first.withAlpha(30)
                false -> _mutedRed.first.withAlpha(30)
                null -> _accentBlue.first.withAlpha(30)
            }
            else -> _calmingBackground.first
        },
        border = BorderStroke(
            1.dp,
            when (isSelected) {
                true -> if (isCorrect) _gentleGreen.first else _mutedRed.first
                false -> _accentBlue.first
                null -> _accentBlue.first
            }
        ),
        contentDescription = optionText,
        importantForAccessibility = ImportantForAccessibility.Ayes
    ) {
        Text(
            text = optionText,
            style = bodySmall.copy(
                color = when (isSelected) {
                    true -> if (isCorrect) _gentleGreen.first else _mutedRed.first
                    false -> _accentBlue.first
                    null -> _darkText.first
                },
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

/** Answer options grid */
@Composable
fun answerOptions(
    question: QuizQuestion,
    reducedMotion: Boolean,
    viewModel: QuizViewModel
) {
    when (question.questionType) {
        QuizQuestion.QuestionType.MultipleChoice -> {
            // Display multiple choice options
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = ArrangementEvenly
            ) {
                question.options.forEachIndexed { index, option ->
                    answerOptionButton(
                        optionText = option,
                        isSelected = state.isAnswered,
                        isCorrect = index == question.correctAnswer,
                        onSelect = {
                            viewModel.handleIntent(QuizIntent.SelectAnswer(index))
                        },
                        reducedMotion = reducedMotion
                    )
                }
            }
        }
        QuizQuestion.QuestionType.TrueFalse -> {
            // Display True/False options
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = ArrangementEvenly
            ) {
                answerOptionButton(
                    optionText = "True",
                    isSelected = state.isAnswered,
                    isCorrect = question.correctAnswer == 0,
                    onSelect = {
                        viewModel.handleIntent(QuizIntent.SelectTrue)
                    },
                    reducedMotion = reducedMotion
                )

                answerOptionButton(
                    optionText = "False",
                    isSelected = state.isAnswered,
                    isCorrect = question.correctAnswer == 1,
                    onSelect = {
                        viewModel.handleIntent(QuizIntent.SelectFalse)
                    },
                    reducedMotion = reducedMotion
                )
            }
        }
    }
}

/** Feedback display */
@Composable
fun feedbackDisplay(
    isCorrect: Boolean?,
    message: String,
    reducedMotion: Boolean
) {
    val bgColor = when (isCorrect) {
        true -> _gentleGreen.first.withAlpha(20)
        false -> _mutedRed.first.withAlpha(20)
        else -> _accentBlue.first.withAlpha(20)
    }
    val textColor = when (isCorrect) {
        true -> _gentleGreen.first
        false -> _mutedRed.first
        else -> _accentBlue.first
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = SmallElevation,
        shape = RoundedCornerShape(12.dp),
        background = bgColor
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = when (isCorrect) {
                    true -> androidx.compose.material.icons.two_tone.CheckCircle
                    false -> androidx.compose.material.icons.two_tone.Error
                    else -> androidx.compose.material.icons.two_tone.Info
                },
                tint = textColor,
                contentDescription = when (isCorrect) {
                    true -> "Correct answer"
                    false -> "Incorrect answer"
                    else -> "Information"
                },
                modifier = Modifier.size(40.dp)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = message,
                style = bodyMedium.copy(
                    color = textColor,
                    fontWeight = FontWeight.SemiBold
                ),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            // Explanation
            Text(
                text = "Why: ${question.explanation}",
                style = bodySmall.copy(color = _mediumText.first),
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Completion controls */
@Composable
fun completionControls(
    navController: androidx.compose.navigation.NavHostController,
    reducedMotion: Boolean,
    viewModel: QuizViewModel
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // Retry button
        Button(
            onClick = {
                viewModel.handleIntent(QuizIntent.RetryQuiz)
            },
            modifier = Modifier.width(100.dp).height(44.dp),
            elevation = ButtonElevation,
            background = _calmingBackground.first,
            textColor = _accentBlue.first,
            border = BorderStroke(1.dp, _accentBlue.first),
            contentDescription = "Retry quiz",
            importantForAccessibility = ImportantForAccessibility.Ayes
        ) {
            Text(
                text = "Retry",
                style = bodySmall.copy(
                    color = _accentBlue.first,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }

        Spacer(Modifier.width(16.dp))

        // Submit/Next button
        if (/* has more questions */ false) {
            Button(
                onClick = {
                    // Navigate to next question
                },
                modifier = Modifier.width(100.dp).height(44.dp),
                elevation = ButtonElevation,
                background = _accentBlue.first,
                contentDescription = "Next question",
                importantForAccessibility = ImportantForAccessibility.Ayes
            ) {
                Text(
                    text = "Next",
                    style = bodySmall.copy(
                        color = _calmingBackground.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        } else {
            // Results button
            Button(
                onClick = {
                    viewModel.handleIntent(QuizEffect.NavigateToResults)
                },
                modifier = Modifier.width(100.dp).height(44.dp),
                elevation = ButtonElevation,
                background = _gentleGreen.first,
                contentDescription = "View results",
                importantForAccessibility = ImportantForAccessibility.Ayes
            ) {
                Text(
                    text = "Results",
                    style = bodySmall.copy(
                        color = _calmingBackground.first,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}