package com.wouldyouratherextreme.game.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wouldyouratherextreme.game.domain.Choice
import com.wouldyouratherextreme.game.domain.GameSession
import com.wouldyouratherextreme.game.domain.Question
import com.wouldyouratherextreme.game.ui.theme.WouldYouRatherExtremeTheme

@Composable
fun GameScreen(
    session: GameSession,
    onChoose: (Choice) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onBack) {
                Text(text = "← Home", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = "${session.number} / ${session.total}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // The animation only runs when the question itself changes, not when a pick is made.
        AnimatedContent(
            targetState = session.current,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                (fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 6 }) togetherWith
                    fadeOut(tween(150))
            },
            label = "question",
        ) { question ->
            Column(modifier = Modifier.fillMaxSize()) {
                if (question.intro == null) {
                    Text(
                        text = "Would you rather…",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    // Set-up questions start with a short story instead of "Would you rather…".
                    Text(
                        text = question.intro,
                        style = if (question.intro.length > 120) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
                AnswerCards(
                    question = question,
                    choice = session.choice,
                    onChoose = onChoose,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Goes back to the previous question; switched off on the first one.
            OutlinedButton(
                onClick = onPrevious,
                enabled = !session.isFirst,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(32.dp),
            ) {
                Text(
                    text = "← Back",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Button(
                onClick = onNext,
                modifier = Modifier
                    .weight(2f)
                    .height(64.dp),
                shape = RoundedCornerShape(32.dp),
            ) {
                Text(
                    text = if (session.isLast) "Finish" else "Next question",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/**
 * The two answers. Held upright, they are stacked on top of each other; held sideways,
 * they sit next to each other, so the cards keep a good shape instead of becoming thin strips.
 */
@Composable
private fun AnswerCards(
    question: Question,
    choice: Choice?,
    onChoose: (Choice) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val sideways = maxWidth > maxHeight
        if (sideways) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnswerCard(
                    text = question.optionA,
                    isSelected = choice == Choice.A,
                    onClick = { onChoose(Choice.A) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                OrLabel(modifier = Modifier.padding(horizontal = 12.dp))
                AnswerCard(
                    text = question.optionB,
                    isSelected = choice == Choice.B,
                    onClick = { onChoose(Choice.B) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                AnswerCard(
                    text = question.optionA,
                    isSelected = choice == Choice.A,
                    onClick = { onChoose(Choice.A) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                OrLabel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                )
                AnswerCard(
                    text = question.optionB,
                    isSelected = choice == Choice.B,
                    onClick = { onChoose(Choice.B) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun OrLabel(modifier: Modifier = Modifier) {
    Text(
        text = "OR",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 4.sp,
        color = MaterialTheme.colorScheme.secondary,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

/**
 * A large, rounded answer card. A picked card is shown with a thicker border,
 * a tinted background and a "✓ OUR PICK" label, so it never relies on colour alone.
 */
@Composable
private fun AnswerCard(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) colors.primaryContainer else colors.surface,
        label = "cardColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.primary else colors.outlineVariant,
        label = "borderColor",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 3.dp else 1.dp,
        label = "borderWidth",
    )

    Surface(
        onClick = onClick,
        modifier = modifier.semantics {
            stateDescription = if (isSelected) "Selected" else "Not selected"
        },
        shape = RoundedCornerShape(28.dp),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (isSelected) {
                Text(
                    text = "✓ OUR PICK",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = colors.primary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Text(
                text = text,
                // Long answers get a smaller size so they fit on the card.
                style = when {
                    text.length > 85 -> MaterialTheme.typography.titleLarge
                    text.length > 50 -> MaterialTheme.typography.headlineSmall
                    else -> MaterialTheme.typography.headlineMedium
                },
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private val previewQuestions = listOf(
    Question(
        id = "preview-1",
        optionA = "Sing everything you say with no way to speak normally",
        optionB = "Dance everywhere you go with no way to walk normally",
    ),
)

@Preview(showBackground = true)
@Preview(showBackground = true, widthDp = 800, heightDp = 380)
@Composable
private fun GameScreenPreview() {
    WouldYouRatherExtremeTheme {
        GameScreen(
            session = GameSession(previewQuestions, choice = Choice.A),
            onChoose = {},
            onNext = {},
            onPrevious = {},
            onBack = {},
        )
    }
}
