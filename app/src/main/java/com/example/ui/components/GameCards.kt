package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FunPacks
import com.example.model.LikelyState
import com.example.model.QuizState
import com.example.model.TruthsState
import com.example.model.TttState
import com.example.model.WheelState
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * 1. Animated rotating Compose Canvas Spin the Fun Wheel card.
 */
@Composable
fun SpinWheelCard(
    state: WheelState,
    onSpinResult: (Int, String, String) -> Unit
) {
    val slices = FunPacks.wheelSlices
    val sliceColors = listOf(
        Color(0xFFFF5E7E), Color(0xFFFFB830), Color(0xFF2EC4B6),
        Color(0xFF7B61FF), Color(0xFFFF7B00), Color(0xFF00B4D8)
    )
    val rotation = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            "🎡 Spin the Fun Wheel",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )
        Box(
            modifier = Modifier.size(164.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val sweep = 360f / slices.size
                val diameter = minOf(size.width, size.height)
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                rotate(rotation.value) {
                    slices.forEachIndexed { idx, _ ->
                        drawArc(
                            color = sliceColors[idx % sliceColors.size],
                            startAngle = idx * sweep - 90f,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = topLeft,
                            size = Size(diameter, diameter)
                        )
                    }
                    drawCircle(color = Color.White, radius = diameter * 0.11f)
                }
            }
            // Pointer triangle at top
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(20.dp)
            ) {
                val path = Path().apply {
                    moveTo(size.width / 2f, size.height)
                    lineTo(0f, 0f)
                    lineTo(size.width, 0f)
                    close()
                }
                drawPath(path, Color.White)
            }
        }

        if (state.resultLabel.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.2f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Landed on: ${state.resultLabel}!",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = state.challengeText,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Button(
            onClick = {
                if (spinning) return@Button
                spinning = true
                val chosen = Random.nextInt(slices.size)
                val sweep = 360f / slices.size
                val targetAngle = rotation.value + 1080f + (360f - (chosen * sweep + sweep / 2f))
                scope.launch {
                    rotation.animateTo(
                        targetValue = targetAngle,
                        animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
                    )
                    val pair = slices[chosen]
                    onSpinResult(chosen, pair.first, pair.second)
                    spinning = false
                }
            },
            enabled = !spinning,
            modifier = Modifier.testTag("spin_wheel_button")
        ) {
            Text(if (spinning) "Spinning..." else "Spin Again")
        }
    }
}

/**
 * 2. Playable 3x3 Tic-Tac-Toe Duel inside the chat bubble.
 */
@Composable
fun TicTacToeCard(
    state: TttState,
    onCellTap: (Int) -> Unit,
    onReset: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = when (state.winner) {
                "X" -> "🎉 X Wins the Duel!"
                "O" -> "🎉 O Wins the Duel!"
                "DRAW" -> "🤝 Classic Draw!"
                else -> "⚔️ Tic-Tac-Toe • Turn: ${state.turn}"
            },
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val mark = state.board.getOrNull(idx) ?: ' '
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .size(58.dp)
                                .clickable(enabled = mark == ' ' && state.winner.isEmpty()) {
                                    onCellTap(idx)
                                }
                                .testTag("ttt_cell_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (mark == ' ') "" else mark.toString(),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (mark == 'X') Color(0xFF4FFFB0) else Color(0xFFFF758F)
                                )
                            }
                        }
                    }
                }
            }
        }
        if (state.winner.isNotEmpty()) {
            OutlinedButton(onClick = onReset) {
                Text("Rematch")
            }
        }
    }
}

/**
 * 3. "Who's More Likely?" interactive vote & reveal card.
 */
@Composable
fun LikelyVoteCard(
    state: LikelyState,
    fgColor: Color,
    onVote: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "⚖️ Who's More Likely?",
            style = MaterialTheme.typography.labelMedium,
            color = fgColor.copy(alpha = 0.8f)
        )
        Text(
            state.prompt,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = fgColor
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf("ME" to "Me", "FRIEND" to "Friend", "BOTH" to "Both").forEach { (key, label) ->
                val selected = state.myVote == key
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) fgColor else fgColor.copy(alpha = 0.14f),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { onVote(key) }
                        .testTag("likely_vote_$key")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color(0xFF1A1426) else fgColor
                        )
                    }
                }
            }
        }
        if (state.myVote.isNotEmpty()) {
            val friendLabel = when (state.friendVote) {
                "ME" -> "Me"
                "FRIEND" -> "Friend"
                "BOTH" -> "Both"
                else -> "waiting..."
            }
            Text(
                text = "Your vote: ${state.myVote.lowercase().replaceFirstChar { it.uppercase() }} • Friend: $friendLabel",
                style = MaterialTheme.typography.bodySmall,
                color = fgColor.copy(alpha = 0.85f)
            )
        }
    }
}

/**
 * 4. Rapid 5-question Bestie / Couple Match Quiz card.
 */
@Composable
fun MatchQuizCard(
    state: QuizState,
    fgColor: Color,
    onAnswer: (Int) -> Unit,
    onReset: () -> Unit
) {
    val total = 5
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "💞 Match Quiz (${state.myAnswers.size.coerceAtMost(total)}/$total)",
            style = MaterialTheme.typography.labelMedium,
            color = fgColor.copy(alpha = 0.8f)
        )
        LinearProgressIndicator(
            progress = { state.myAnswers.size.toFloat() / total.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        if (state.completed) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Text(
                    "${state.matchPercent}% MATCH!",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = fgColor
                )
                Text(
                    text = when {
                        state.matchPercent >= 80 -> "Certified Chai Soulmates! ☕💖"
                        state.matchPercent >= 60 -> "Iconic duo energy! 🔥"
                        else -> "Opposites attract — maximum chaos! 😂"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = fgColor.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = onReset) {
                    Text("Play Again")
                }
            }
        } else {
            val q = FunPacks.quizQuestions[state.currentIndex % FunPacks.quizQuestions.size]
            Text(
                q.question,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = fgColor
            )
            q.options.forEachIndexed { idx, opt ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = fgColor.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAnswer(idx) }
                        .testTag("quiz_opt_$idx")
                ) {
                    Text(
                        opt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fgColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

/**
 * 5. Two Truths & a Lie interactive guessing card.
 */
@Composable
fun TwoTruthsCard(
    state: TruthsState,
    fgColor: Color,
    onGuess: (Int) -> Unit
) {
    val answered = state.guessedIndex >= 0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "🕵️ Two Truths & a Lie (${state.authorLabel})",
            style = MaterialTheme.typography.labelMedium,
            color = fgColor.copy(alpha = 0.8f)
        )
        state.statements.forEachIndexed { idx, line ->
            val isLie = idx == state.lieIndex
            val isPicked = idx == state.guessedIndex
            val chipBg = when {
                !answered -> fgColor.copy(alpha = 0.12f)
                isLie -> Color(0xFFD90429).copy(alpha = 0.85f)
                isPicked -> Color(0xFFFF9F1C).copy(alpha = 0.7f)
                else -> Color(0xFF2EC4B6).copy(alpha = 0.35f)
            }
            val textColor = if (answered && isLie) Color.White else fgColor
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = chipBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !answered) { onGuess(idx) }
                    .testTag("truth_opt_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                    if (answered && isLie) {
                        Text("  LIE!", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                    }
                }
            }
        }
        if (answered) {
            Text(
                text = if (state.guessedIndex == state.lieIndex) "🎯 Nailed it! You spotted the lie!" else "😅 Tricked! Red line was the lie.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = fgColor
            )
        }
    }
}
