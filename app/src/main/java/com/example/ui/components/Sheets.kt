package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppConfig
import com.example.data.FunPacks
import com.example.model.AiPersona
import com.example.model.DoodlePoint
import com.example.model.DoodleStroke
import com.example.model.GhostwriterOption
import com.example.model.LiveRoomConfig
import com.example.model.MessageEffect
import com.example.model.MoodStatus
import com.example.model.NewsState
import com.example.model.SoundEffectType
import com.example.model.TruthsState
import com.example.model.VibeType
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.network.FirebaseRestSync
import com.example.security.RoomCrypto
import com.example.ui.theme.LocalFunPalette
import com.example.ui.theme.avatarGradients
import com.example.ui.theme.presetAvatarEmojis
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EffectsPickerSheet(
    selectedEffect: MessageEffect,
    selectedCapsuleMinutes: Int,
    onSelect: (MessageEffect) -> Unit,
    onSelectCapsuleMinutes: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("✨ Secret & Drama Message Modes", style = MaterialTheme.typography.titleLarge)
            Text(
                "Pick a magic style for your next message — or long-press Send!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MessageEffect.entries.forEach { eff ->
                    FilterChip(
                        selected = eff == selectedEffect,
                        onClick = {
                            onSelect(eff)
                            if (eff != MessageEffect.TIME_CAPSULE) onDismiss()
                        },
                        label = { Text("${eff.emoji} ${eff.label}") },
                        modifier = Modifier.testTag("effect_chip_${eff.name.lowercase()}")
                    )
                }
            }
            if (selectedEffect == MessageEffect.TIME_CAPSULE) {
                Text("Unlock Time", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5 to "5 min", 60 to "1 hour", -1 to "Tomorrow 9 AM").forEach { (mins, lbl) ->
                        FilterChip(
                            selected = selectedCapsuleMinutes == mins,
                            onClick = { onSelectCapsuleMinutes(mins); onDismiss() },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VibeBombDrawerSheet(
    onSendVibe: (VibeType) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("🎆 Full-Screen Vibe Bombs", style = MaterialTheme.typography.titleLarge)
            val rows = VibeType.entries.chunked(3)
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    row.forEach { vibe ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(vibe.accentHex).copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color(vibe.accentHex).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSendVibe(vibe); onDismiss() }
                                .testTag("vibe_btn_${vibe.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 14.dp)
                            ) {
                                Text(vibe.emoji, fontSize = 30.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(vibe.label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundboardDrawerSheet(
    onSendSound: (SoundEffectType) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("🥁 Offline Funny Soundboard", style = MaterialTheme.typography.titleLarge)
            Text(
                "100% locally synthesized — works offline, zero MP3 downloads!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SoundEffectType.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { sfx ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSendSound(sfx); onDismiss() }
                                .testTag("sound_btn_${sfx.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(sfx.emoji, fontSize = 24.sp)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sfx.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    Text(sfx.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiWingmanSheet(
    currentPersona: AiPersona,
    ghostwriterTarget: String?,
    ghostwriterOptions: List<GhostwriterOption>,
    ghostwriterLoading: Boolean,
    ghostwriterLiveBadge: Boolean,
    onSelectPersona: (AiPersona) -> Unit,
    onAskAi: (String, AiPersona) -> Unit,
    onPickGhostwriterReply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalFunPalette.current
    var prompt by remember { mutableStateOf("") }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.sparkColor)
                Text("@AI Wingman & Sidekick", style = MaterialTheme.typography.titleLarge)
            }

            if (!ghostwriterTarget.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.aiBubble,
                    border = BorderStroke(1.dp, palette.sparkColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "✍️ Reply Ghostwriter",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.onAiBubble
                            )
                            Text(
                                if (ghostwriterLiveBadge) "Sent to AI" else "Offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.sparkColor
                            )
                        }
                        Text(
                            "\"${ghostwriterTarget.take(90)}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onAiBubble.copy(alpha = 0.8f)
                        )
                        if (ghostwriterLoading) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Cooking up 3 replies...", style = MaterialTheme.typography.bodySmall, color = palette.onAiBubble)
                            }
                        } else {
                            ghostwriterOptions.forEach { opt ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Black.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPickGhostwriterReply(opt.text); onDismiss() }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("${opt.emoji} ${opt.tone}", style = MaterialTheme.typography.labelMedium, color = palette.sparkColor)
                                        Text(opt.text, style = MaterialTheme.typography.bodyMedium, color = palette.onAiBubble)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text("Pick Persona", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AiPersona.entries.forEach { p ->
                    FilterChip(
                        selected = p == currentPersona,
                        onClick = { onSelectPersona(p) },
                        label = { Text("${p.emoji} ${p.label}") },
                        modifier = Modifier.testTag("persona_chip_${p.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Ask ${currentPersona.label} (only this text is sent)") },
                placeholder = { Text("e.g. roast my late replies or write chai shayari") },
                modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onAskAi("surprise me with ${currentPersona.hint}", currentPersona); onDismiss() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Surprise Me")
                }
                Button(
                    onClick = {
                        onAskAi(prompt.ifBlank { currentPersona.hint }, currentPersona)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).testTag("ai_send_button")
                ) {
                    Text("Summon @AI")
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesArcadeSheet(
    onLaunchWheel: () -> Unit,
    onLaunchTtt: () -> Unit,
    onLaunchRps: () -> Unit = {},
    onOpenDecisionWheel: () -> Unit = {},
    onOpenEmojiGuess: () -> Unit = {},
    onLaunchLikely: () -> Unit,
    onLaunchQuiz: () -> Unit,
    onLaunchTruths: (TruthsState) -> Unit,
    onOpenNewsMaker: () -> Unit,
    onOpenPollMaker: () -> Unit = {},
    onOpenDeck: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var showTruthsBuilder by remember { mutableStateOf(false) }
    var t1 by remember { mutableStateOf("") }
    var t2 by remember { mutableStateOf("") }
    var t3 by remember { mutableStateOf("") }
    var lieIdx by remember { mutableStateOf(2) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!showTruthsBuilder) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Casino, contentDescription = null)
                    Text("🎮 In-Chat Games Arcade", style = MaterialTheme.typography.titleLarge)
                }
                val items = listOf(
                    Triple("🪨 Secret Rock-Paper-Scissors", "Simultaneous hidden reveal with live score") { onLaunchRps(); onDismiss() },
                    Triple("🎡 Spin the Decision Wheel", "Enter 2–6 custom options & spin live") { onDismiss(); onOpenDecisionWheel() },
                    Triple("🎭 Emoji Guess Duel", "Drop an emoji clue & guess for XP") { onDismiss(); onOpenEmojiGuess() },
                    Triple("⚔️ Emoji Tic-Tac-Toe", "Live 3×3 board right inside the chat bubble") { onLaunchTtt(); onDismiss() },
                    Triple("🃏 Truth, Dare & Rapid-Fire Deck", "45+ Roman Urdu & English cards — tap to draw") { onDismiss(); onOpenDeck() },
                    Triple("📊 Live In-Chat Poll", "2–4 options with animated live vote bars") { onDismiss(); onOpenPollMaker() },
                    Triple("🎡 Spin the Fun Wheel", "Truth, Dare, Free Chai, Roast, Compliment") { onLaunchWheel(); onDismiss() },
                    Triple("⚖️ Who's More Likely?", "18+ hilarious prompts with reveal") { onLaunchLikely(); onDismiss() },
                    Triple("💞 Couple / Bestie Match Quiz", "5 rapid questions + Match % burst") { onLaunchQuiz(); onDismiss() },
                    Triple("🕵️ Two Truths & a Lie", "Write your own or drop a Zoya pack") { showTruthsBuilder = true },
                    Triple("📺 Breaking News Maker", "Post a dramatic red/yellow TV card") { onDismiss(); onOpenNewsMaker() }
                )
                items.forEach { (title, sub, action) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { action() }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                Text("🕵️ Create Two Truths & a Lie", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = t1, onValueChange = { t1 = it }, label = { Text("Statement 1") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = t2, onValueChange = { t2 = it }, label = { Text("Statement 2") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = t3, onValueChange = { t3 = it }, label = { Text("Statement 3") }, modifier = Modifier.fillMaxWidth())
                Text("Which one is the Lie?", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 1, 2).forEach { i ->
                        FilterChip(selected = lieIdx == i, onClick = { lieIdx = i }, label = { Text("#${i + 1} is Lie") })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onLaunchTruths(FunPacks.randomTruthsPack()); onDismiss() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Use Random Pack") }
                    Button(
                        onClick = {
                            val lines = listOf(t1.trim(), t2.trim(), t3.trim())
                            if (lines.all { it.isNotEmpty() }) {
                                onLaunchTruths(TruthsState(lines, lieIdx, authorLabel = "You"))
                                onDismiss()
                            }
                        },
                        enabled = t1.isNotBlank() && t2.isNotBlank() && t3.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Post Card") }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawDoodleSheet(
    initialStrokes: List<DoodleStroke> = emptyList(),
    onSendDoodle: (List<DoodleStroke>, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val swatches = listOf(0xFFFF5E7E, 0xFF4FFFB0, 0xFFFFB830, 0xFF00E5FF, 0xFFB388FF, 0xFFFFFFFF)
    var activeColor by remember { mutableLongStateOf(swatches.first()) }
    var brushWidth by remember { mutableFloatStateOf(7f) }
    val strokes = remember(initialStrokes) { mutableStateListOf<DoodleStroke>().apply { addAll(initialStrokes) } }
    var activePoints by remember { mutableStateOf<List<DoodlePoint>>(emptyList()) }
    var strokeStartTime by remember { mutableLongStateOf(0L) }
    var caption by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (initialStrokes.isEmpty()) "🎨 Live Doodle Bubble" else "🎨 Pass-the-Doodle Collab",
                    style = MaterialTheme.typography.titleLarge
                )
                Row {
                    IconButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke")
                    }
                    IconButton(onClick = { strokes.clear() }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear doodle")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF101325))
                    .border(1.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activeColor, brushWidth) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    strokeStartTime = System.currentTimeMillis()
                                    val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height).coerceIn(0f, 1f)
                                    activePoints = listOf(DoodlePoint(nx, ny, 0L))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                                    val ny = (change.position.y / size.height).coerceIn(0f, 1f)
                                    val dt = System.currentTimeMillis() - strokeStartTime
                                    activePoints = activePoints + DoodlePoint(nx, ny, dt)
                                },
                                onDragEnd = {
                                    if (activePoints.isNotEmpty()) {
                                        strokes.add(DoodleStroke(activeColor, brushWidth, activePoints))
                                        activePoints = emptyList()
                                    }
                                },
                                onDragCancel = { activePoints = emptyList() }
                            )
                        }
                        .testTag("doodle_draw_canvas")
                ) {
                    val all = if (activePoints.isNotEmpty()) strokes + DoodleStroke(activeColor, brushWidth, activePoints) else strokes
                    all.forEach { st ->
                        if (st.points.size >= 2) {
                            val path = Path().apply {
                                moveTo(st.points[0].x * size.width, st.points[0].y * size.height)
                                for (i in 1 until st.points.size) {
                                    lineTo(st.points[i].x * size.width, st.points[i].y * size.height)
                                }
                            }
                            drawPath(
                                path = path,
                                color = Color(st.colorHex),
                                style = Stroke(width = st.widthDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        } else if (st.points.size == 1) {
                            drawCircle(
                                color = Color(st.colorHex),
                                radius = st.widthDp.dp.toPx() / 2f,
                                center = Offset(st.points[0].x * size.width, st.points[0].y * size.height)
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                swatches.forEach { hex ->
                    val selected = activeColor == hex
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color.Gray, CircleShape)
                            .clickable { activeColor = hex }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Brush ${brushWidth.toInt()}dp", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(12.dp))
                Slider(value = brushWidth, onValueChange = { brushWidth = it }, valueRange = 3f..16f, modifier = Modifier.weight(1f))
            }

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Optional caption") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (strokes.isNotEmpty()) {
                        onSendDoodle(strokes.toList(), caption.ifBlank { "Live doodle! Tap to replay ✨" })
                        onDismiss()
                    }
                },
                enabled = strokes.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().testTag("send_doodle_button")
            ) {
                Text("Send Live Replay Doodle")
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreakingNewsMakerSheet(
    onSendNews: (NewsState) -> Unit,
    onDismiss: () -> Unit
) {
    var tag by remember { mutableStateOf("BREAKING NEWS") }
    var headline by remember { mutableStateOf("EMERGENCY CHAI ALERT DECLARED") }
    var sub by remember { mutableStateOf("Experts demand samosas and immediate replies!") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("📺 Breaking News Maker", style = MaterialTheme.typography.titleLarge)
            BreakingNewsCardContent(NewsState(headline.ifBlank { "HEADLINE" }, sub.ifBlank { "Details here..." }, tag.ifBlank { "LIVE" }))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("BREAKING NEWS", "EXCLUSIVE", "TRENDING").forEach { t ->
                    FilterChip(selected = tag == t, onClick = { tag = t }, label = { Text(t) })
                }
            }
            OutlinedTextField(value = headline, onValueChange = { headline = it }, label = { Text("Headline") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = sub, onValueChange = { sub = it }, label = { Text("Yellow ticker text") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val tpl = FunPacks.randomNewsTemplate()
                        tag = tpl.tag; headline = tpl.headline; sub = tpl.subheadline
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Random Template") }
                Button(
                    onClick = {
                        onSendNews(NewsState(headline.trim(), sub.trim(), tag))
                        onDismiss()
                    },
                    enabled = headline.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) { Text("Broadcast") }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MoodPickerSheet(
    currentMood: MoodStatus,
    onSelect: (MoodStatus) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Set Your Live Mood", style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MoodStatus.entries.forEach { mood ->
                    FilterChip(
                        selected = mood == currentMood,
                        onClick = { onSelect(mood); onDismiss() },
                        label = { Text("${mood.emoji} ${mood.label}") }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectPhonesSheet(
    currentConfig: LiveRoomConfig,
    onSaveConfig: (LiveRoomConfig) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dbUrl by remember { mutableStateOf(currentConfig.databaseUrl.ifBlank { AppConfig.DEFAULT_FIREBASE_RTDB_URL }) }
    var displayName by remember { mutableStateOf(currentConfig.displayName.ifBlank { "You" }) }
    var roomId by remember { mutableStateOf(currentConfig.roomId.ifBlank { RoomCrypto.generateRoomId(12) }) }
    var passphrase by remember { mutableStateOf(currentConfig.passphrase) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var copiedRules by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Connect 2 Phones (Live Room)", style = MaterialTheme.typography.titleLarge)
            }
            Text(
                "Messages, doodles, moods & games are AES-256-GCM encrypted on-device before syncing via Firebase RTDB REST API.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = dbUrl,
                onValueChange = { dbUrl = it; statusError = null },
                label = { Text("Firebase RTDB Base URL") },
                placeholder = { Text(AppConfig.DEFAULT_FIREBASE_RTDB_URL) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Your Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = roomId,
                    onValueChange = { roomId = it.trim() },
                    label = { Text("12-Char Room ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { roomId = RoomCrypto.generateRoomId(12) }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Generate new Room ID")
                }
            }
            OutlinedTextField(
                value = passphrase,
                onValueChange = { passphrase = it; statusError = null },
                label = { Text("Room Secret Passphrase") },
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                placeholder = { Text("Share only with your friend!") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (statusError != null) {
                Text(statusError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (currentConfig.enabled) {
                    OutlinedButton(onClick = { onDisconnect(); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text("Demo Mode")
                    }
                }
                Button(
                    onClick = {
                        val validUrl = FirebaseRestSync.sanitizeAndValidateBaseUrl(dbUrl)
                        when {
                            validUrl.isFailure -> statusError = validUrl.exceptionOrNull()?.message
                            !FirebaseRestSync.isValidRoomId(roomId) -> statusError = "Room ID must be 8–24 letters/numbers."
                            passphrase.trim().length < 4 -> statusError = "Use a passphrase of at least 4 characters."
                            else -> {
                                onSaveConfig(
                                    LiveRoomConfig(
                                        enabled = true,
                                        databaseUrl = validUrl.getOrThrow(),
                                        roomId = roomId.trim(),
                                        passphrase = passphrase.trim(),
                                        displayName = displayName.trim().ifBlank { "You" }
                                    )
                                )
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("connect_room_button")
                ) {
                    Text(if (currentConfig.enabled) "Update Room" else "Connect Live")
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Strict Firebase RTDB Rules JSON", style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("RTDB Rules", FirebaseRestSync.STRICT_RTDB_RULES_SNIPPET))
                            copiedRules = true
                        }) {
                            Icon(
                                if (copiedRules) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Firebase rules"
                            )
                        }
                    }
                    Text(
                        text = FirebaseRestSync.STRICT_RTDB_RULES_SNIPPET,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Tip: Keep your RTDB URL private and enable Firebase Auth if sharing publicly.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePollSheet(
    onCreatePoll: (String, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var question by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var opt4 by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("📊 Create Live Poll", style = MaterialTheme.typography.titleLarge)
            Text(
                "Drop a quick vote inside the chat (2–4 options).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Poll Question") },
                placeholder = { Text("Tonight's plan?") },
                modifier = Modifier.fillMaxWidth().testTag("poll_question_input")
            )
            OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Option 1 *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Option 2 *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("Option 3 (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = opt4, onValueChange = { opt4 = it }, label = { Text("Option 4 (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            val validOpts = listOf(opt1, opt2, opt3, opt4).map { it.trim() }.filter { it.isNotEmpty() }
            Button(
                onClick = {
                    onCreatePoll(question.trim(), validOpts)
                    onDismiss()
                },
                enabled = question.isNotBlank() && validOpts.size >= 2,
                modifier = Modifier.fillMaxWidth().testTag("create_poll_button")
            ) {
                Text("Post Live Poll")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditAvatarSheet(
    chatId: String,
    currentEmoji: String,
    currentColorIndex: Int,
    currentPhotoPath: String?,
    onSave: (emoji: String, colorIndex: Int, photoPath: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedEmoji by remember { mutableStateOf(currentEmoji) }
    var selectedColor by remember { mutableStateOf(currentColorIndex.coerceIn(0, avatarGradients.lastIndex)) }
    var photoPath by remember { mutableStateOf(currentPhotoPath) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val saved = copyAvatarToLocal(context, chatId, uri)
            if (saved != null) photoPath = saved
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🎨 Customize Chat Avatar", style = MaterialTheme.typography.titleLarge, modifier = Modifier.align(Alignment.Start))

            // Live Avatar Preview
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(avatarGradients[selectedColor % avatarGradients.size]))
                    .border(3.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!photoPath.isNullOrBlank() && File(photoPath!!).exists()) {
                    AsyncImage(
                        model = File(photoPath!!),
                        contentDescription = "Selected avatar photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Text(selectedEmoji, fontSize = 36.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Photo")
                }
                if (!photoPath.isNullOrBlank()) {
                    OutlinedButton(onClick = { photoPath = null }) {
                        Text("Use Emoji")
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Badge Gradient", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    avatarGradients.forEachIndexed { idx, cols ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(cols))
                                .border(
                                    width = if (idx == selectedColor) 3.dp else 1.dp,
                                    color = if (idx == selectedColor) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = idx; photoPath = null }
                        )
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Emoji Icon", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presetAvatarEmojis.forEach { emo ->
                        val active = emo == selectedEmoji && photoPath.isNullOrBlank()
                        Surface(
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (active) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedEmoji = emo; photoPath = null }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emo, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSave(selectedEmoji, selectedColor, photoPath)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Avatar")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

private fun copyAvatarToLocal(context: Context, chatId: String, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "avatars").apply { mkdirs() }
    val outFile = File(dir, "${chatId}_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        outFile.outputStream().use { output -> input.copyTo(output) }
    }
    if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
}.getOrNull()
