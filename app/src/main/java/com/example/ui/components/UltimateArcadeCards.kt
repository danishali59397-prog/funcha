package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DecisionWheelState
import com.example.model.EmojiGuessState
import com.example.model.RpsState
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Secret Rock-Paper-Scissors: both players lock hidden picks that reveal simultaneously
 * with a live score counter.
 */
@Composable
fun SecretRpsCard(
    state: RpsState,
    fgColor: Color,
    accentColor: Color,
    onPick: (String) -> Unit,
    onNextRound: () -> Unit
) {
    val bothPicked = state.myPick.isNotBlank() && state.friendPick.isNotBlank()
    val options = listOf("ROCK" to "🪨", "PAPER" to "📄", "SCISSORS" to "✂️")
    val emojiFor: (String) -> String = { p -> options.firstOrNull { it.first == p }?.second ?: "❓" }

    val outcomeText = if (bothPicked) {
        when {
            state.myPick == state.friendPick -> "🤝 Draw! Great minds!"
            (state.myPick == "ROCK" && state.friendPick == "SCISSORS") ||
                (state.myPick == "PAPER" && state.friendPick == "ROCK") ||
                (state.myPick == "SCISSORS" && state.friendPick == "PAPER") -> "🎉 You won Round ${state.round}!"
            else -> "😅 Friend won Round ${state.round}!"
        }
    } else if (state.myPick.isNotBlank()) {
        "Locked ${emojiFor(state.myPick)} — waiting for friend..."
    } else {
        "Pick secretly — reveals together!"
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "🪨 Secret RPS • Rd ${state.round}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = fgColor
            )
            Text(
                "You ${state.myScore} : ${state.friendScore} Friend",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
        }

        if (bothPicked) {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(emojiFor(state.myPick), fontSize = 34.sp)
                    Text("You", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.78f))
                }
                Text("VS", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = accentColor)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(emojiFor(state.friendPick), fontSize = 34.sp)
                    Text("Friend", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.78f))
                }
            }
            Text(outcomeText, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = fgColor)
            OutlinedButton(onClick = onNextRound) { Text("Next Round") }
        } else {
            Text(outcomeText, style = MaterialTheme.typography.bodySmall, color = fgColor.copy(alpha = 0.85f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                options.forEach { (key, emo) ->
                    val picked = state.myPick == key
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (picked) accentColor.copy(alpha = 0.35f) else fgColor.copy(alpha = 0.14f),
                        border = if (picked) BorderStroke(1.5.dp, accentColor) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clickable(enabled = state.myPick.isBlank()) { onPick(key) }
                            .testTag("rps_pick_$key")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(emo, fontSize = 26.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom Spin-the-Decision-Wheel card (2–6 custom options).
 */
@Composable
fun DecisionWheelCard(
    state: DecisionWheelState,
    fgColor: Color,
    accentColor: Color,
    onSpinWinner: (Int, String) -> Unit
) {
    val opts = state.options.ifEmpty { listOf("Option 1", "Option 2") }
    val sliceColors = remember {
        listOf(
            Color(0xFFFF5E7E), Color(0xFFFFB830), Color(0xFF2EC4B6),
            Color(0xFF7B61FF), Color(0xFFFF7B00), Color(0xFF00B4D8)
        )
    }
    val rotation = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            "🎡 ${state.title}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = fgColor,
            textAlign = TextAlign.Center
        )
        Box(modifier = Modifier.size(148.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val sweep = 360f / opts.size
                val diameter = minOf(size.width, size.height)
                val tl = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                rotate(rotation.value) {
                    opts.forEachIndexed { idx, _ ->
                        drawArc(
                            color = sliceColors[idx % sliceColors.size],
                            startAngle = idx * sweep - 90f,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = tl,
                            size = Size(diameter, diameter)
                        )
                    }
                    drawCircle(Color.White, radius = diameter * 0.11f)
                }
            }
            Canvas(modifier = Modifier.align(Alignment.TopCenter).size(18.dp)) {
                val p = Path().apply {
                    moveTo(size.width / 2f, size.height)
                    lineTo(0f, 0f)
                    lineTo(size.width, 0f)
                    close()
                }
                drawPath(p, Color.White)
            }
        }
        // Compact color-coded legend
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
            opts.forEachIndexed { idx, label ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = RoundedCornerShape(4.dp), color = sliceColors[idx % sliceColors.size], modifier = Modifier.size(10.dp)) {}
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (idx == state.selectedIndex) FontWeight.ExtraBold else FontWeight.Normal
                        ),
                        color = if (idx == state.selectedIndex) accentColor else fgColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (state.selectedIndex in opts.indices) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.22f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Winner: ${opts[state.selectedIndex]}! 🏆",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = fgColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 10.dp)
                )
            }
        }
        Button(
            onClick = {
                if (spinning) return@Button
                spinning = true
                val chosen = Random.nextInt(opts.size)
                val sweep = 360f / opts.size
                val target = rotation.value + 1080f + (360f - (chosen * sweep + sweep / 2f))
                scope.launch {
                    rotation.animateTo(target, tween(1450, easing = FastOutSlowInEasing))
                    onSpinWinner(chosen, opts[chosen])
                    spinning = false
                }
            },
            enabled = !spinning,
            modifier = Modifier.testTag("decision_wheel_spin_button")
        ) {
            Text(if (spinning) "Spinning..." else "Spin Decision Wheel")
        }
    }
}

/**
 * Emoji Guess Duel: guess the hidden movie/phrase/inside joke directly inside the bubble.
 */
@Composable
fun EmojiGuessCard(
    state: EmojiGuessState,
    fgColor: Color,
    accentColor: Color,
    onSubmitGuess: (String) -> Unit
) {
    var guessText by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            "🎭 Emoji Guess Duel",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = accentColor
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Black.copy(alpha = 0.2f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = state.clue,
                fontSize = 30.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
            )
        }
        if (state.solved) {
            Text(
                text = "🎉 Solved in ${state.attempts} try(s)! Answer: ${state.answer}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
        } else {
            if (state.lastGuess.isNotBlank()) {
                Text(
                    text = "Nope! '${state.lastGuess}' wasn't it — try again!",
                    style = MaterialTheme.typography.labelSmall,
                    color = fgColor.copy(alpha = 0.8f)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = guessText,
                    onValueChange = { guessText = it },
                    placeholder = { Text("Type guess...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("emoji_guess_input")
                )
                Button(
                    onClick = {
                        if (guessText.isNotBlank()) {
                            onSubmitGuess(guessText.trim())
                            guessText = ""
                        }
                    },
                    enabled = guessText.isNotBlank()
                ) {
                    Text("Guess")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DecisionWheelBuilderSheet(
    onCreateWheel: (title: String, options: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("Chai kaun pilayega?") }
    var rawOptions by remember { mutableStateOf("Me, Friend, Toss Coin, Skip Today") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("🎡 Decision Wheel Maker", style = MaterialTheme.typography.titleLarge)
            Text(
                "Enter 2–6 options separated by commas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Question / Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = rawOptions,
                onValueChange = { rawOptions = it },
                label = { Text("Options (comma-separated, 2–6)") },
                modifier = Modifier.fillMaxWidth()
            )
            val parsed = rawOptions.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(6)
            Button(
                onClick = {
                    onCreateWheel(title.trim().ifBlank { "Decision Wheel" }, parsed)
                    onDismiss()
                },
                enabled = parsed.size >= 2,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Post Decision Wheel (${parsed.size} options)")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmojiGuessBuilderSheet(
    onCreateDuel: (clue: String, answer: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var clue by remember { mutableStateOf("☕🌧️🚗") }
    var answer by remember { mutableStateOf("Chai Drive") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("🎭 Emoji Guess Duel", style = MaterialTheme.typography.titleLarge)
            Text(
                "Drop an emoji clue for a movie, phrase, or inside joke!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = clue,
                onValueChange = { clue = it },
                label = { Text("Emoji Clue") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it },
                label = { Text("Hidden Answer") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val presets = listOf(
                            "🦁👑" to "Lion King",
                            "🌧️☕❤️" to "Baarish Chai",
                            "🚢❄️💔" to "Titanic",
                            "3️⃣🤪🎓" to "3 Idiots",
                            "🍕🔥🏠" to "Pizza Party"
                        )
                        val pick = presets.random()
                        clue = pick.first; answer = pick.second
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Random") }
                Button(
                    onClick = {
                        onCreateDuel(clue.trim(), answer.trim())
                        onDismiss()
                    },
                    enabled = clue.isNotBlank() && answer.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) { Text("Send Clue") }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
