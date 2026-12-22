package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.VoiceChangerEngine
import com.example.model.ChatType
import com.example.model.MessageEffect
import com.example.model.MessageSender
import com.example.model.VoicePreset
import com.example.ui.FunChatUiState
import com.example.ui.FunChatViewModel
import com.example.ui.canvas.ReactionBurstOverlay
import com.example.ui.components.AiWingmanSheet
import com.example.ui.components.BreakingNewsMakerSheet
import com.example.ui.components.ChatMessageRow
import com.example.ui.components.ChecklistSheet
import com.example.ui.components.CreatePollSheet
import com.example.ui.components.DedicationSheet
import com.example.ui.components.DrawDoodleSheet
import com.example.ui.components.EffectsPickerSheet
import com.example.ui.components.GamesArcadeSheet
import com.example.ui.components.GiftCouponSheet
import com.example.ui.components.MoodPickerSheet
import com.example.ui.components.SoundboardDrawerSheet
import com.example.ui.components.TruthDareDeckSheet
import com.example.ui.components.VibeBombDrawerSheet
import com.example.ui.theme.LocalFunPalette
import com.example.ui.theme.avatarGradients
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    state: FunChatUiState,
    viewModel: FunChatViewModel,
    onBackToChats: () -> Unit,
    onOpenConnectSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chat = state.activeChat ?: return
    val messages = state.activeMessages
    val isSoloAi = chat.type == ChatType.SOLO_AI
    val isGroup = chat.type == ChatType.GROUP_ROOM
    val isEncrypted = chat.type == ChatType.PRIVATE_ROOM || chat.type == ChatType.GROUP_ROOM
    val palette = LocalFunPalette.current
    val listState = rememberLazyListState()
    var inputText by remember(chat.id) { mutableStateOf("") }

    var showEffects by remember { mutableStateOf(false) }
    var showVibes by remember { mutableStateOf(false) }
    var showSounds by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }
    var showGames by remember { mutableStateOf(false) }
    var showDoodle by remember { mutableStateOf(false) }
    var showNews by remember { mutableStateOf(false) }
    var showPoll by remember { mutableStateOf(false) }
    var showMood by remember { mutableStateOf(false) }
    var showGift by remember { mutableStateOf(false) }
    var showDedication by remember { mutableStateOf(false) }
    var showChecklist by remember { mutableStateOf(false) }
    var showDeck by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val reversedMessages = remember(messages) { messages.asReversed() }
    val isAtBottom by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex <= 1 && listState.firstVisibleItemScrollOffset < 160
        }
    }
    var hasUnseenNewMessages by remember(chat.id) { mutableStateOf(false) }
    var lastSeenNewestId by remember(chat.id) { mutableStateOf(messages.lastOrNull()?.id) }

    val context = LocalContext.current
    var isRecording by remember { mutableStateOf(false) }
    var recordElapsedMs by remember { mutableLongStateOf(0L) }
    var selectedVoicePreset by remember { mutableStateOf(VoicePreset.NORMAL) }
    var micDeniedNote by remember { mutableStateOf(false) }

    fun beginRecording() {
        val started = VoiceChangerEngine.startRecording(context)
        if (started.isSuccess) {
            isRecording = true
            recordElapsedMs = 0L
            micDeniedNote = false
        } else {
            micDeniedNote = true
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) beginRecording() else micDeniedNote = true
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(250L)
            recordElapsedMs += 250L
            if (recordElapsedMs >= VoiceChangerEngine.MAX_DURATION_MS) {
                val clip = VoiceChangerEngine.stopRecording(discard = false)
                isRecording = false
                if (clip != null) {
                    viewModel.sendVoiceNote(clip.audioBase64, clip.durationMs, selectedVoicePreset)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) VoiceChangerEngine.stopRecording(discard = true)
            VoiceChangerEngine.stopPlayback()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.sendPhoto(uri.toString())
        }
    }

    LaunchedEffect(chat.id) {
        hasUnseenNewMessages = false
        lastSeenNewestId = messages.lastOrNull()?.id
        if (reversedMessages.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(isAtBottom) {
        if (isAtBottom) hasUnseenNewMessages = false
    }

    LaunchedEffect(messages.lastOrNull()?.id, messages.size) {
        val newest = messages.lastOrNull() ?: return@LaunchedEffect
        if (newest.id != lastSeenNewestId) {
            lastSeenNewestId = newest.id
            if (newest.sender == MessageSender.ME || isAtBottom) {
                hasUnseenNewMessages = false
                listState.animateScrollToItem(0)
            } else {
                hasUnseenNewMessages = true
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
    ) {
        // Header Card with smooth Back button, per-chat identity, lock/solo badge, mood pill, XP/streak
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            tonalElevation = 3.dp,
            border = BorderStroke(0.5.dp, palette.borderColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBackToChats,
                            modifier = Modifier.testTag("chat_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Chats"
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        when (chat.type) {
                                            ChatType.SOLO_AI -> listOf(Color(0xFF7B61FF), Color(0xFFFF6B9D))
                                            else -> avatarGradients[chat.avatarColorIndex % avatarGradients.size]
                                        }
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!chat.avatarPhotoPath.isNullOrBlank() && File(chat.avatarPhotoPath).exists()) {
                                AsyncImage(
                                    model = File(chat.avatarPhotoPath),
                                    contentDescription = "${chat.name} avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Text(
                                    text = chat.avatarEmoji,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(Modifier.size(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = chat.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isGroup) {
                                    Icon(
                                        Icons.Rounded.Groups,
                                        contentDescription = "Group Room",
                                        tint = palette.sparkColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.clickable(enabled = !isSoloAi) { onOpenConnectSheet() }
                            ) {
                                if (isEncrypted) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = "Encrypted room",
                                        tint = if (state.isActiveSyncOnline) palette.accentGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = state.activeSyncStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        isSoloAi -> palette.sparkColor
                                        isEncrypted && state.isActiveSyncOnline -> palette.accentGlow
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Live Mood Pill
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier
                            .clickable { showMood = true }
                            .testTag("mood_pill")
                    ) {
                        Text(
                            text = "${state.settings.myMood.emoji} ${state.settings.myMood.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                // Per-chat Streaks & XP bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp)
                ) {
                    Text(
                        text = "🔥 ${chat.stats.streakDays}d",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.sparkColor
                    )
                    Text(
                        text = chat.stats.levelTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { chat.stats.progressFraction },
                        color = palette.colorScheme.primary,
                        trackColor = palette.borderColor.copy(alpha = 0.4f),
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "${chat.stats.xp} XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Anti-Boredom Radar floating pill (per-chat)
        AnimatedVisibility(visible = state.isBoredomAlertActive && !isSoloAi) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.sparkColor,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .clickable { viewModel.triggerIcebreaker() }
                        .testTag("boredom_alert_pill")
                ) {
                    Text(
                        text = "🚨 Boredom Alert! Tap for an icebreaker",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF281800),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Message List + Mini Reaction Burst overlay
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                reverseLayout = true,
                contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.isTypingActive) {
                    item(key = "typing_indicator") {
                        TypingDotsBubble()
                    }
                }

                items(reversedMessages, key = { it.id }) { msg ->
                    ChatMessageRow(
                        message = msg,
                        playingSoundId = state.playingSoundId,
                        playingVoiceId = state.playingVoiceId,
                        showSenderName = isGroup,
                        onReact = { emoji -> viewModel.toggleReaction(msg.id, emoji) },
                        onReply = { viewModel.setReplyTarget(msg) },
                        onTogglePin = { viewModel.togglePin(msg.id) },
                        onOpenGhostwriter = {
                            viewModel.openGhostwriterFor(msg.text)
                            showAiSheet = true
                        },
                        onRoastThis = { viewModel.roastOrHypeMessage(msg, isRoast = true) },
                        onHypeThis = { viewModel.roastOrHypeMessage(msg, isRoast = false) },
                        onPlaySound = { sfx -> viewModel.playSoundEffect(msg.id, sfx) },
                        onPlayVoice = { vn, preset -> viewModel.playVoiceNote(msg.id, vn, preset) },
                        onStopVoice = viewModel::stopVoicePlayback,
                        onVoicePresetChange = { preset -> viewModel.updateVoiceNotePreset(msg.id, preset) },
                        onPollVote = { idx -> viewModel.votePoll(msg.id, idx) },
                        onOpenGift = { viewModel.openGift(msg.id) },
                        onToggleChecklistItem = { itemId -> viewModel.toggleChecklistItem(msg.id, itemId) },
                        onTriggerVibe = { vibe -> viewModel.triggerVibeOverlay(vibe) },
                        onScratchRevealed = { viewModel.markScratchRevealed(msg.id) },
                        onWheelSpin = { idx, label, ch -> viewModel.updateWheelResult(msg.id, idx, label, ch) },
                        onTttMove = { cell -> viewModel.playTttMove(msg.id, cell) },
                        onTttReset = { viewModel.resetTtt(msg.id) },
                        onLikelyVote = { vote -> viewModel.voteLikely(msg.id, vote) },
                        onQuizAnswer = { idx -> viewModel.answerQuiz(msg.id, idx) },
                        onQuizReset = { viewModel.resetQuiz(msg.id) },
                        onTruthGuess = { idx -> viewModel.guessTruth(msg.id, idx) }
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = hasUnseenNewMessages && !isAtBottom,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.colorScheme.primary,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            hasUnseenNewMessages = false
                            coroutineScope.launch { listState.animateScrollToItem(0) }
                        }
                        .testTag("new_messages_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ArrowDownward,
                            contentDescription = "Scroll to newest messages",
                            tint = palette.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "New messages",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.colorScheme.onPrimary
                        )
                    }
                }
            }

            ReactionBurstOverlay(
                emoji = state.reactionBurstEmoji,
                triggerKey = state.reactionBurstKey,
                onFinished = viewModel::clearReactionBurst
            )
        }

        // Reply Preview Bar
        AnimatedVisibility(visible = state.activeReplyTarget != null) {
            state.activeReplyTarget?.let { target ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Replying to ${target.senderName}", style = MaterialTheme.typography.labelSmall, color = palette.colorScheme.primary)
                            Text(target.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { viewModel.setReplyTarget(null) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel reply")
                        }
                    }
                }
            }
        }

        // Quick Action Strip + Composer
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
            border = BorderStroke(0.5.dp, palette.borderColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FunToolPill(Icons.Rounded.Celebration, "Vibe") { showVibes = true }
                    FunToolPill(Icons.Rounded.CardGiftcard, "Gift") { showGift = true }
                    FunToolPill(Icons.Rounded.MusicNote, "Dedicate") { showDedication = true }
                    FunToolPill(Icons.Rounded.Checklist, "List") { showChecklist = true }
                    FunToolPill(Icons.Rounded.Style, "Deck") { showDeck = true }
                    FunToolPill(Icons.Rounded.GraphicEq, "Sound") { showSounds = true }
                    FunToolPill(Icons.Rounded.Brush, "Doodle") { showDoodle = true }
                    FunToolPill(Icons.Rounded.Casino, "Games") { showGames = true }
                    FunToolPill(Icons.Rounded.Poll, "Poll") { showPoll = true }
                    FunToolPill(Icons.Rounded.Newspaper, "News") { showNews = true }
                    FunToolPill(Icons.Rounded.PhotoLibrary, "Photo") {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }

                AnimatedVisibility(visible = micDeniedNote) {
                    Text(
                        text = "Microphone permission needed to record voice notes.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                    )
                }

                Spacer(Modifier.height(4.dp))

                if (isRecording) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            VoicePreset.entries.forEach { preset ->
                                val selected = preset == selectedVoicePreset
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) palette.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedVoicePreset = preset }
                                ) {
                                    Text(
                                        text = "${preset.emoji} ${preset.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) palette.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = {
                                    VoiceChangerEngine.stopRecording(discard = true)
                                    isRecording = false
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel recording", tint = MaterialTheme.colorScheme.error)
                            }
                            Text(
                                text = "● Recording ${(recordElapsedMs / 1000L)}s / 60s • ${selectedVoicePreset.emoji} ${selectedVoicePreset.label}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                            )
                            Surface(
                                shape = CircleShape,
                                color = palette.colorScheme.primary,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val clip = VoiceChangerEngine.stopRecording(discard = false)
                                        isRecording = false
                                        if (clip != null) {
                                            viewModel.sendVoiceNote(clip.audioBase64, clip.durationMs, selectedVoicePreset)
                                        }
                                    }
                                    .testTag("send_voice_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send voice note",
                                        tint = palette.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { showEffects = true },
                            modifier = Modifier.testTag("magic_wand_button")
                        ) {
                            Icon(
                                Icons.Rounded.AutoFixHigh,
                                contentDescription = "Message effects",
                                tint = if (state.selectedEffect != MessageEffect.NORMAL) palette.sparkColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                val hint = when {
                                    state.selectedEffect != MessageEffect.NORMAL -> "${state.selectedEffect.emoji} ${state.selectedEffect.label} message..."
                                    isSoloAi -> "Ask ${state.settings.defaultPersona.label}..."
                                    else -> "Message or @AI..."
                                }
                                Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            singleLine = false,
                            maxLines = 3,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.colorScheme.primary,
                                unfocusedBorderColor = palette.borderColor.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input")
                        )

                        IconButton(
                            onClick = {
                                viewModel.clearGhostwriterTarget()
                                showAiSheet = true
                            },
                            modifier = Modifier.testTag("ai_spark_button")
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = "AI Wingman",
                                tint = palette.sparkColor
                            )
                        }

                        if (inputText.isBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = palette.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) beginRecording()
                                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                    .testTag("voice_record_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Mic,
                                        contentDescription = "Record voice note",
                                        tint = palette.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = palette.colorScheme.primary,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = {
                                            if (inputText.isNotBlank()) {
                                                viewModel.sendUserText(inputText)
                                                inputText = ""
                                            }
                                        },
                                        onLongClick = { showEffects = true }
                                    )
                                    .testTag("send_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send message",
                                        tint = palette.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEffects) {
        EffectsPickerSheet(
            selectedEffect = state.selectedEffect,
            onSelect = viewModel::selectEffect,
            onDismiss = { showEffects = false }
        )
    }
    if (showVibes) {
        VibeBombDrawerSheet(
            onSendVibe = viewModel::sendVibeBomb,
            onDismiss = { showVibes = false }
        )
    }
    if (showSounds) {
        SoundboardDrawerSheet(
            onSendSound = viewModel::sendSound,
            onDismiss = { showSounds = false }
        )
    }
    if (showAiSheet) {
        AiWingmanSheet(
            currentPersona = state.settings.defaultPersona,
            ghostwriterTarget = state.ghostwriterTarget,
            ghostwriterOptions = state.ghostwriterOptions,
            ghostwriterLoading = state.ghostwriterLoading,
            ghostwriterLiveBadge = state.ghostwriterLiveBadge,
            onSelectPersona = viewModel::setDefaultPersona,
            onAskAi = viewModel::summonAi,
            onPickGhostwriterReply = { reply -> inputText = reply },
            onDismiss = { showAiSheet = false }
        )
    }
    if (showGames) {
        GamesArcadeSheet(
            onLaunchWheel = viewModel::launchWheelGame,
            onLaunchTtt = viewModel::launchTttGame,
            onLaunchLikely = viewModel::launchLikelyGame,
            onLaunchQuiz = viewModel::launchQuizGame,
            onLaunchTruths = viewModel::launchTruthsGame,
            onOpenNewsMaker = { showNews = true },
            onOpenPollMaker = { showPoll = true },
            onOpenDeck = { showDeck = true },
            onDismiss = { showGames = false }
        )
    }
    if (showGift) {
        GiftCouponSheet(
            onSendGift = viewModel::sendGift,
            onDismiss = { showGift = false }
        )
    }
    if (showDedication) {
        DedicationSheet(
            onSendDedication = viewModel::sendDedication,
            onDismiss = { showDedication = false }
        )
    }
    if (showChecklist) {
        ChecklistSheet(
            onSendChecklist = viewModel::sendChecklist,
            onDismiss = { showChecklist = false }
        )
    }
    if (showDeck) {
        TruthDareDeckSheet(
            onPostCard = viewModel::sendTruthDareCard,
            onDismiss = { showDeck = false }
        )
    }
    if (showPoll) {
        CreatePollSheet(
            onCreatePoll = viewModel::launchPoll,
            onDismiss = { showPoll = false }
        )
    }
    if (showDoodle) {
        DrawDoodleSheet(
            onSendDoodle = viewModel::sendDoodle,
            onDismiss = { showDoodle = false }
        )
    }
    if (showNews) {
        BreakingNewsMakerSheet(
            onSendNews = viewModel::sendBreakingNews,
            onDismiss = { showNews = false }
        )
    }
    if (showMood) {
        MoodPickerSheet(
            currentMood = state.settings.myMood,
            onSelect = viewModel::setMyMood,
            onDismiss = { showMood = false }
        )
    }
}

@Composable
private fun FunToolPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalFunPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp),
                tint = palette.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TypingDotsBubble() {
    val transition = rememberInfiniteTransition(label = "typing")
    val a1 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "d1")
    val a2 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, delayMillis = 140), RepeatMode.Reverse), label = "d2")
    val a3 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, delayMillis = 280), RepeatMode.Reverse), label = "d3")
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(LocalFunPalette.current.friendBubble)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(a1, a2, a3).forEach { a ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(a)
                    .clip(CircleShape)
                    .background(LocalFunPalette.current.onFriendBubble)
            )
        }
    }
}
