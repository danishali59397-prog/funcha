package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.VoiceChangerEngine
import com.example.model.ChatListEntry
import com.example.model.ChatMessage
import com.example.model.ChatType
import com.example.model.DoodleStroke
import com.example.model.MessageEffect
import com.example.model.MessageKind
import com.example.model.MessageSender
import com.example.model.ScrollSmoothnessMode
import com.example.model.VoicePreset
import com.example.ui.FunChatUiState
import com.example.ui.FunChatViewModel
import com.example.ui.canvas.ReactionBurstOverlay
import com.example.ui.components.AiWingmanSheet
import com.example.ui.components.BreakingNewsMakerSheet
import com.example.ui.components.ChatMessageRow
import com.example.ui.components.ChecklistSheet
import com.example.ui.components.CreatePollSheet
import com.example.ui.components.DateDividerPill
import com.example.ui.components.DecisionWheelBuilderSheet
import com.example.ui.components.DedicationSheet
import com.example.ui.components.DrawDoodleSheet
import com.example.ui.components.EffectsPickerSheet
import com.example.ui.components.EmojiGuessBuilderSheet
import com.example.ui.components.FriendshipWrappedDialog
import com.example.ui.components.GamesArcadeSheet
import com.example.ui.components.GiftCouponSheet
import com.example.ui.components.MoodPickerSheet
import com.example.ui.components.SoundboardDrawerSheet
import com.example.ui.components.StickerStudioSheet
import com.example.ui.components.TruthDareDeckSheet
import com.example.ui.components.VibeBombDrawerSheet
import com.example.ui.components.buildMentionHighlightedText
import com.example.ui.theme.LocalFunPalette
import com.example.ui.theme.avatarGradients
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private data class ActiveMentionToken(
    val startIndex: Int,
    val endIndex: Int,
    val query: String
)

private data class MentionSuggestion(
    val handle: String,
    val displayTitle: String,
    val subtitle: String,
    val isAi: Boolean,
    val avatarEmoji: String
)

private fun findActiveMentionToken(value: TextFieldValue): ActiveMentionToken? {
    val text = value.text
    val cursor = value.selection.start.coerceIn(0, text.length)
    var i = cursor - 1
    while (i >= 0) {
        val ch = text[i]
        if (ch == '@') {
            val validStart = (i == 0 || text[i - 1].isWhitespace())
            if (validStart) {
                val query = text.substring(i + 1, cursor)
                return ActiveMentionToken(startIndex = i, endIndex = cursor, query = query)
            }
            return null
        }
        if (ch.isWhitespace()) return null
        i--
    }
    return null
}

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
    val myUid = state.settings.myFunChatId
    val myRealName = chat.roomConfig.displayName.trim()
        .takeUnless { it.isBlank() || it.equals("You", ignoreCase = true) }
        ?: state.settings.roomConfig.displayName.trim()
            .takeUnless { it.isBlank() || it.equals("You", ignoreCase = true) }
        ?: if (myUid.isNotBlank()) "User ${myUid.takeLast(4).uppercase()}" else "Member"
    val friendRealName = if (isSoloAi) "Friend" else chat.name.trim()
        .takeUnless { it.isBlank() || it.equals("You", ignoreCase = true) } ?: "Friend"
    fun resolveDisplayName(m: ChatMessage): String {
        val ai = m.sender == MessageSender.AI || m.kind == MessageKind.AI_REPLY || m.senderId == "funchat_ai"
        if (ai) return "@AI"
        val mine = if (myUid.isNotBlank() && m.senderId.isNotBlank()) {
            m.senderId.equals(myUid, ignoreCase = true)
        } else {
            m.sender == MessageSender.ME
        }
        val stored = m.senderName.trim()
        val isGeneric = stored.isBlank() || stored.equals("You", ignoreCase = true) || stored.equals("Encrypted Peer", ignoreCase = true)
        return if (mine) {
            if (!isGeneric) stored else myRealName
        } else {
            if (!isGeneric) stored else friendRealName
        }
    }
    val palette = LocalFunPalette.current
    val listState = rememberLazyListState()
    var inputValue by remember(chat.id) { mutableStateOf(TextFieldValue("")) }
    val inputText = inputValue.text
    fun setComposerAtEnd(updated: String) {
        inputValue = TextFieldValue(text = updated, selection = TextRange(updated.length))
        viewModel.onComposerTextChanged(updated)
    }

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
    var showStickers by remember { mutableStateOf(false) }
    var showDecisionWheelBuilder by remember { mutableStateOf(false) }
    var showEmojiGuessBuilder by remember { mutableStateOf(false) }
    var showWrappedDialog by remember { mutableStateOf(false) }
    var doodleInitialStrokes by remember { mutableStateOf<List<DoodleStroke>>(emptyList()) }
    var dismissedPinnedId by remember(chat.id) { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val entries = state.activeChatEntries
    val reversedEntries = remember(entries) { entries.asReversed() }
    var visibleLimit by remember(chat.id) { mutableIntStateOf(80) }
    val visibleEntries = remember(reversedEntries, visibleLimit) { reversedEntries.take(visibleLimit) }
    var highlightedMessageId by remember(chat.id) { mutableStateOf<String?>(null) }
    var highlightTrigger by remember(chat.id) { mutableIntStateOf(0) }

    // Safe API-gated frame-rate preference hint for Android 15+ (35+) without risking compile breaks
    val hostView = LocalView.current
    LaunchedEffect(state.settings.scrollSmoothness, hostView) {
        if (Build.VERSION.SDK_INT >= 35) {
            runCatching {
                val targetHz = when (state.settings.scrollSmoothness) {
                    ScrollSmoothnessMode.AUTO -> 0f
                    ScrollSmoothnessMode.POWER_SAVER_60 -> 60f
                    ScrollSmoothnessMode.HIGH_REFRESH_120 -> 120f
                }
                val method = hostView.javaClass.getMethod("setRequestedFrameRate", Float::class.javaPrimitiveType)
                method.invoke(hostView, targetHz)
            }
        }
    }

    fun scrollToAndHighlightMessage(targetId: String?) {
        if (targetId.isNullOrBlank()) return
        val idx = reversedEntries.indexOfFirst { it is ChatListEntry.MessageEntry && it.message.id == targetId }
        if (idx < 0) return
        val needsExpand = idx >= visibleLimit
        if (needsExpand) visibleLimit = idx + 25
        coroutineScope.launch {
            if (needsExpand) delay(60L)
            listState.animateScrollToItem(idx)
            highlightedMessageId = targetId
            highlightTrigger += 1
        }
    }

    LaunchedEffect(highlightTrigger) {
        if (highlightTrigger == 0) return@LaunchedEffect
        delay(1100L)
        highlightedMessageId = null
    }

    val pinnedBannerMsg = remember(messages, dismissedPinnedId) {
        messages.lastOrNull { it.isPinned && it.id != dismissedPinnedId }
    }
    val latestNonSystem = remember(messages) {
        messages.lastOrNull { it.sender != MessageSender.SYSTEM }
    }
    val isFriendTyping = chat.id in state.friendTypingChatIds
    val activeMentionToken = remember(inputValue) {
        findActiveMentionToken(inputValue)
    }
    val allMentionOptions = remember(isSoloAi, friendRealName, chat.avatarEmoji) {
        buildList {
            add(
                MentionSuggestion(
                    handle = "AI",
                    displayTitle = "@AI",
                    subtitle = "Ask FunChat AI",
                    isAi = true,
                    avatarEmoji = "✨"
                )
            )
            if (!isSoloAi && friendRealName.isNotBlank() && !friendRealName.equals("Friend", ignoreCase = true)) {
                add(
                    MentionSuggestion(
                        handle = friendRealName,
                        displayTitle = "@$friendRealName",
                        subtitle = "Tag friend",
                        isAi = false,
                        avatarEmoji = chat.avatarEmoji.ifBlank { friendRealName.first().uppercase() }
                    )
                )
            }
        }
    }
    val filteredMentionOptions = remember(activeMentionToken, allMentionOptions) {
        val token = activeMentionToken ?: return@remember emptyList()
        val q = token.query.trim().lowercase()
        if (q.isEmpty()) {
            allMentionOptions
        } else {
            allMentionOptions.filter {
                it.handle.lowercase().startsWith(q) || it.handle.lowercase().contains(q)
            }
        }
    }
    val showMentionBar = filteredMentionOptions.isNotEmpty()
    val replySuggestions = state.replySuggestionsByChat[chat.id].orEmpty()

    val isAtBottom by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex <= 1 && listState.firstVisibleItemScrollOffset < 160
        }
    }
    var unseenCount by remember(chat.id) { mutableIntStateOf(0) }
    var lastSeenNewestId by remember(chat.id) { mutableStateOf(messages.lastOrNull()?.id) }

    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val nudgeShake = remember { Animatable(0f) }
    val imeBottomPx = WindowInsets.ime.getBottom(density)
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

    DisposableEffect(chat.id) {
        onDispose {
            viewModel.clearMyTyping(chat.id)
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
        unseenCount = 0
        lastSeenNewestId = messages.lastOrNull()?.id
        if (reversedEntries.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(isAtBottom) {
        if (isAtBottom) unseenCount = 0
    }

    LaunchedEffect(messages.lastOrNull()?.id, messages.size) {
        val newest = messages.lastOrNull() ?: return@LaunchedEffect
        if (newest.id != lastSeenNewestId) {
            lastSeenNewestId = newest.id
            val isMyOutgoing = if (myUid.isNotBlank() && newest.senderId.isNotBlank()) {
                newest.senderId.trim().equals(myUid.trim(), ignoreCase = true)
            } else {
                newest.sender == MessageSender.ME
            }
            if (isMyOutgoing || isAtBottom) {
                unseenCount = 0
                listState.animateScrollToItem(0)
            } else {
                unseenCount += 1
            }
        }
    }

    // Keep latest message & "typing..." indicator clearly visible when keyboard opens or peer starts typing
    LaunchedEffect(imeBottomPx) {
        if (imeBottomPx > 0 && isAtBottom && (reversedEntries.isNotEmpty() || state.isTypingActive || isFriendTyping)) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(state.isTypingActive, isFriendTyping) {
        if ((state.isTypingActive || isFriendTyping) && isAtBottom) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(state.pendingNudgeEventId) {
        val eventId = state.pendingNudgeEventId ?: return@LaunchedEffect
        // Consume immediately so exiting/re-entering chat or recomposing never shakes twice
        viewModel.consumeNudgeEvent(eventId)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(180L)
            }
        }
        val offsets = listOf(-18f, 18f, -14f, 14f, -8f, 8f, 0f)
        for (offset in offsets) {
            nudgeShake.animateTo(offset, tween(42))
        }
    }

    LaunchedEffect(state.nudgeBannerText) {
        if (state.nudgeBannerText != null) {
            delay(3000L)
            viewModel.clearNudgeBanner()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .graphicsLayer { translationX = nudgeShake.value }
    ) {
        // Fixed, compact top chat header (never shifts or jumps when keyboard opens)
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 4.dp,
            border = BorderStroke(0.6.dp, palette.borderColor.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 4.dp, end = 12.dp)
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
                                contentDescription = "Back to Chats",
                                tint = MaterialTheme.colorScheme.onSurface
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
                                    color = MaterialTheme.colorScheme.onSurface,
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
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isEncrypted) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = "Encrypted room",
                                        tint = if (state.isActiveSyncOnline) palette.sparkColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = state.activeSyncStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        isSoloAi -> palette.sparkColor
                                        isEncrypted && state.isActiveSyncOnline -> palette.sparkColor
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Live Mood Pill + compact overflow menu ("Reset @AI Memory")
                    var showChatMenu by remember { mutableStateOf(false) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .clickable { showMood = true }
                                .testTag("mood_pill")
                        ) {
                            Text(
                                text = "${state.settings.myMood.emoji} ${state.settings.myMood.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showChatMenu = true },
                                modifier = Modifier.testTag("chat_overflow_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Chat options",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            DropdownMenu(
                                expanded = showChatMenu,
                                onDismissRequest = { showChatMenu = false },
                                shape = RoundedCornerShape(14.dp),
                                containerColor = if (palette.id.isDark) Color(0xFF1F2233) else Color(0xFFFFFFFF),
                                border = BorderStroke(1.dp, palette.borderColor.copy(alpha = 0.55f)),
                                modifier = Modifier.testTag("chat_overflow_menu")
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Reset @AI Memory",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (palette.id.isDark) Color(0xFFF4F6FF) else Color(0xFF1B1E2E)
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = "Reset @AI Memory",
                                            tint = if (palette.id.isDark) palette.sparkColor else palette.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showChatMenu = false
                                        viewModel.resetAiMemory(chat.id)
                                    },
                                    modifier = Modifier.testTag("reset_ai_memory_menu_item")
                                )
                            }
                        }
                    }
            }
        }

        // Slim dismissible Pinned Message banner (tap to scroll straight to message)
        AnimatedVisibility(visible = pinnedBannerMsg != null) {
            pinnedBannerMsg?.let { pinned ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    border = BorderStroke(0.5.dp, palette.borderColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { scrollToAndHighlightMessage(pinned.id) }
                        .testTag("pinned_message_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Pinned message",
                            tint = palette.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${resolveDisplayName(pinned)}: ${pinned.text}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { dismissedPinnedId = pinned.id }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Dismiss pinned banner",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Dismissible playful Nudge banner
        AnimatedVisibility(visible = state.nudgeBannerText != null) {
            state.nudgeBannerText?.let { banner ->
                Surface(
                    color = palette.sparkColor.copy(alpha = 0.95f),
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.clearNudgeBanner() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF281800)
                        )
                    }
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
                    item(key = "ai_typing_indicator", contentType = "typing") {
                        TypingDotsBubble(
                            label = "@AI is thinking...",
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                fadeOutSpec = tween(150)
                            )
                        )
                    }
                } else if (isFriendTyping) {
                    item(key = "friend_typing_indicator", contentType = "typing") {
                        TypingDotsBubble(
                            label = "${chat.name} is typing...",
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                fadeOutSpec = tween(150)
                            )
                        )
                    }
                }

                items(
                    items = visibleEntries,
                    key = { it.key },
                    contentType = { it.contentType }
                ) { entry ->
                    when (entry) {
                        is ChatListEntry.DateHeader -> {
                            DateDividerPill(label = entry.label)
                        }
                        is ChatListEntry.MessageEntry -> {
                            val msg = entry.message
                            ChatMessageRow(
                                message = msg,
                                playingSoundId = state.playingSoundId,
                                playingVoiceId = state.playingVoiceId,
                                playingVoiceProgress = state.playingVoiceProgress,
                                voiceSpeedMultiplier = state.voiceSpeedMultiplier,
                                showSenderName = isGroup,
                                currentUserId = myUid,
                                myDisplayName = myRealName,
                                friendDisplayName = friendRealName,
                                isHighlighted = msg.id == highlightedMessageId,
                                isFromMeOverride = entry.isFromMe,
                                isAiOverride = entry.isAi,
                                isFirstInGroup = entry.isFirstInGroup,
                                isLastInGroup = entry.isLastInGroup,
                                formattedTime = entry.formattedTime,
                                onRetrySend = if (msg.sendFailed) {
                                    { viewModel.retryFailedMessage(chat.id, msg.id) }
                                } else null,
                                onQuotedMessageTap = { targetId -> scrollToAndHighlightMessage(targetId) },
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
                                onCycleVoiceSpeed = viewModel::cycleVoiceSpeed,
                                onPollVote = { idx -> viewModel.votePoll(msg.id, idx) },
                                onOpenGift = { viewModel.openGift(msg.id) },
                                onToggleChecklistItem = { itemId -> viewModel.toggleChecklistItem(msg.id, itemId) },
                                onTriggerVibe = { vibe -> viewModel.triggerVibeOverlay(vibe) },
                                onScratchRevealed = { viewModel.markScratchRevealed(msg.id) },
                                onSpoilerRevealed = { viewModel.markSpoilerRevealed(msg.id) },
                                onViewOnceOpened = { viewModel.openViewOnceSecret(msg.id) },
                                onViewOnceBurned = { viewModel.burnViewOnceSecret(msg.id) },
                                onAddToDoodle = { strokes ->
                                    doodleInitialStrokes = strokes
                                    showDoodle = true
                                },
                                onWheelSpin = { idx, label, ch -> viewModel.updateWheelResult(msg.id, idx, label, ch) },
                                onDecisionWheelSpin = { idx, label -> viewModel.spinDecisionWheel(msg.id, idx, label) },
                                onRpsPick = { pick -> viewModel.playRpsPick(msg.id, pick) },
                                onRpsNextRound = { viewModel.nextRpsRound(msg.id) },
                                onEmojiGuessSubmit = { guess -> viewModel.submitEmojiGuess(msg.id, guess) },
                                onTttMove = { cell -> viewModel.playTttMove(msg.id, cell) },
                                onTttReset = { viewModel.resetTtt(msg.id) },
                                onLikelyVote = { vote -> viewModel.voteLikely(msg.id, vote) },
                                onQuizAnswer = { idx -> viewModel.answerQuiz(msg.id, idx) },
                                onQuizReset = { viewModel.resetQuiz(msg.id) },
                                onTruthGuess = { idx -> viewModel.guessTruth(msg.id, idx) },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(160),
                                    placementSpec = null,
                                    fadeOutSpec = tween(120)
                                )
                            )
                        }
                    }
                }

                if (reversedEntries.size > visibleLimit) {
                    item(key = "load_older_messages", contentType = "load_older") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = { visibleLimit += 60 },
                                modifier = Modifier.testTag("load_older_button")
                            ) {
                                Text("Load older messages (${reversedEntries.size - visibleLimit} more)")
                            }
                        }
                    }
                }
            }

            // WhatsApp-style floating scroll-to-bottom circular button with unread badge
            androidx.compose.animation.AnimatedVisibility(
                visible = !isAtBottom && reversedEntries.isNotEmpty(),
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 14.dp)
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 6.dp,
                        shadowElevation = 4.dp,
                        border = BorderStroke(0.8.dp, palette.borderColor.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                unseenCount = 0
                                coroutineScope.launch { listState.animateScrollToItem(0) }
                            }
                            .testTag("scroll_to_bottom_fab")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.ArrowDownward,
                                contentDescription = "Scroll to newest messages",
                                tint = palette.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    if (unseenCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = palette.colorScheme.primary,
                            contentColor = palette.colorScheme.onPrimary,
                            modifier = Modifier.padding(top = 0.dp, end = 0.dp)
                        ) {
                            Text(
                                text = if (unseenCount > 99) "99+" else unseenCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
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
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Replying to ${resolveDisplayName(target)}", style = MaterialTheme.typography.labelSmall, color = palette.colorScheme.primary)
                            val replyHandles = remember(myRealName, friendRealName) {
                                listOf(friendRealName, myRealName).filter {
                                    it.isNotBlank() && !it.equals("Friend", ignoreCase = true) && !it.equals("Member", ignoreCase = true)
                                }
                            }
                            val replyPreviewStyled = remember(target.text, replyHandles, palette) {
                                buildMentionHighlightedText(
                                    text = target.text,
                                    friendHandles = replyHandles,
                                    aiColor = palette.sparkColor,
                                    friendColor = palette.colorScheme.primary
                                )
                            }
                            Text(
                                replyPreviewStyled,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { viewModel.setReplyTarget(null) }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Cancel reply",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Strip + Composer
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 6.dp,
            border = BorderStroke(0.6.dp, palette.borderColor.copy(alpha = 0.55f)),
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
                    FunToolPill(Icons.Rounded.AutoAwesome, "Wingman") {
                        viewModel.clearGhostwriterTarget()
                        showAiSheet = true
                    }
                    FunToolPill(Icons.Rounded.EmojiEmotions, "Sticker") { showStickers = true }
                    FunToolPill(Icons.Rounded.NotificationsActive, "Nudge") { viewModel.sendNudge() }
                    FunToolPill(Icons.Rounded.Celebration, "Vibe") { showVibes = true }
                    FunToolPill(Icons.Rounded.CardGiftcard, "Gift") { showGift = true }
                    FunToolPill(Icons.Rounded.MusicNote, "Dedicate") { showDedication = true }
                    FunToolPill(Icons.Rounded.Checklist, "List") { showChecklist = true }
                    FunToolPill(Icons.Rounded.Style, "Deck") { showDeck = true }
                    FunToolPill(Icons.Rounded.GraphicEq, "Sound") { showSounds = true }
                    FunToolPill(Icons.Rounded.Brush, "Doodle") {
                        doodleInitialStrokes = emptyList()
                        showDoodle = true
                    }
                    FunToolPill(Icons.Rounded.Casino, "Games") { showGames = true }
                    FunToolPill(Icons.Rounded.Poll, "Poll") { showPoll = true }
                    FunToolPill(Icons.Rounded.Newspaper, "News") { showNews = true }
                    FunToolPill(Icons.Rounded.PhotoLibrary, "Photo") {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }

                // Temporary inline @AI busy / retry notice (never saved into Firebase chat history)
                val pendingAiRetry = state.aiRetryNoticeByChat[chat.id]
                AnimatedVisibility(visible = pendingAiRetry != null && !isRecording) {
                    pendingAiRetry?.let { retryInfo ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.96f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            border = BorderStroke(0.8.dp, palette.borderColor.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.retryPendingAi(chat.id) }
                                .testTag("ai_retry_notice_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Retry @AI",
                                    tint = palette.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = retryInfo.message,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.dismissAiRetryNotice(chat.id) },
                                    modifier = Modifier.testTag("dismiss_ai_retry_notice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Dismiss",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Sleek floating @ Mention Autocomplete Popup (does not close keyboard)
                AnimatedVisibility(visible = showMentionBar && !isRecording) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 8.dp,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, palette.borderColor.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("mention_autocomplete_popup")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filteredMentionOptions.forEachIndexed { idx, option ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            val token = activeMentionToken ?: return@clickable
                                            val replacement = "@${option.handle} "
                                            val before = inputValue.text.substring(0, token.startIndex)
                                            val after = inputValue.text.substring(token.endIndex.coerceAtMost(inputValue.text.length))
                                            val nextText = before + replacement + after
                                            val nextCursor = before.length + replacement.length
                                            inputValue = TextFieldValue(
                                                text = nextText,
                                                selection = TextRange(nextCursor)
                                            )
                                            viewModel.onComposerTextChanged(nextText)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("mention_option_${option.handle.lowercase().replace(' ', '_')}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (option.isAi) {
                                                    Brush.linearGradient(listOf(palette.sparkColor, palette.accentGlow))
                                                } else {
                                                    Brush.linearGradient(avatarGradients[chat.avatarColorIndex.mod(avatarGradients.size)])
                                                }
                                            )
                                    ) {
                                        if (option.isAi) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = "FunChat AI",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Text(
                                                text = option.avatarEmoji,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = option.displayTitle,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (option.isAi) palette.sparkColor else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = option.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (idx < filteredMentionOptions.lastIndex) {
                                    HorizontalDivider(
                                        color = palette.borderColor.copy(alpha = 0.28f),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // One-tap "Suggest Reply" sparkle chip & 3 AI reply chips when latest message is from friend
                AnimatedVisibility(
                    visible = !isSoloAi && latestNonSystem != null &&
                        latestNonSystem.sender != MessageSender.AI &&
                        latestNonSystem.senderId != "funchat_ai" &&
                        (if (myUid.isNotBlank() && latestNonSystem.senderId.isNotBlank()) {
                            !latestNonSystem.senderId.equals(myUid, ignoreCase = true)
                        } else {
                            latestNonSystem.sender == MessageSender.FRIEND
                        }) && !showMentionBar && !isRecording
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.replySuggestionsLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Crafting replies...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (replySuggestions.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.fetchReplySuggestions() }
                                    .testTag("suggest_reply_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = "Suggest reply",
                                        tint = palette.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        "Suggest Reply",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        } else {
                            replySuggestions.forEach { option ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            setComposerAtEnd(option)
                                            viewModel.clearReplySuggestions(chat.id)
                                        }
                                ) {
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.clearReplySuggestions(chat.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss suggestions", modifier = Modifier.size(16.dp))
                            }
                        }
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
                            value = inputValue,
                            onValueChange = { updated ->
                                inputValue = updated
                                viewModel.onComposerTextChanged(updated.text)
                            },
                            placeholder = {
                                val hint = when {
                                    state.selectedEffect != MessageEffect.NORMAL -> "${state.selectedEffect.emoji} ${state.selectedEffect.label} message..."
                                    isSoloAi -> "Ask @AI anything..."
                                    else -> "Message or @AI..."
                                }
                                Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            singleLine = false,
                            maxLines = 3,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                cursorColor = palette.colorScheme.primary,
                                focusedBorderColor = palette.colorScheme.primary,
                                unfocusedBorderColor = palette.borderColor.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input")
                        )

                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = {
                                        val updated = when {
                                            inputText.isBlank() -> "@AI "
                                            inputText.contains("@AI", ignoreCase = true) -> inputText
                                            inputText.endsWith(" ") -> "${inputText}@AI "
                                            else -> "$inputText @AI "
                                        }
                                        setComposerAtEnd(updated)
                                    },
                                    onLongClick = {
                                        viewModel.clearGhostwriterTarget()
                                        showAiSheet = true
                                    }
                                )
                                .testTag("ai_spark_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = "Insert @AI (long-press for AI Wingman)",
                                    tint = palette.sparkColor
                                )
                            }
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
                                                inputValue = TextFieldValue("")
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
            selectedCapsuleMinutes = state.selectedCapsuleMinutes,
            onSelect = viewModel::selectEffect,
            onSelectCapsuleMinutes = viewModel::selectCapsuleMinutes,
            onDismiss = { showEffects = false }
        )
    }
    if (showStickers) {
        StickerStudioSheet(
            onSendSticker = { base64, caption -> viewModel.sendSticker(base64, caption) },
            onDismiss = { showStickers = false }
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
            ghostwriterTarget = state.ghostwriterTarget,
            ghostwriterOptions = state.ghostwriterOptions,
            ghostwriterLoading = state.ghostwriterLoading,
            ghostwriterLiveBadge = state.ghostwriterLiveBadge,
            onAskAi = viewModel::summonAi,
            onPickGhostwriterReply = { reply ->
                setComposerAtEnd(reply)
            },
            onDismiss = { showAiSheet = false }
        )
    }
    if (showGames) {
        GamesArcadeSheet(
            onLaunchWheel = viewModel::launchWheelGame,
            onLaunchTtt = viewModel::launchTttGame,
            onLaunchRps = viewModel::launchRpsGame,
            onOpenDecisionWheel = { showDecisionWheelBuilder = true },
            onOpenEmojiGuess = { showEmojiGuessBuilder = true },
            onLaunchLikely = viewModel::launchLikelyGame,
            onLaunchQuiz = viewModel::launchQuizGame,
            onLaunchTruths = viewModel::launchTruthsGame,
            onOpenNewsMaker = { showNews = true },
            onOpenPollMaker = { showPoll = true },
            onOpenDeck = { showDeck = true },
            onDismiss = { showGames = false }
        )
    }
    if (showDecisionWheelBuilder) {
        DecisionWheelBuilderSheet(
            onCreateWheel = { title, opts -> viewModel.launchDecisionWheel(title, opts) },
            onDismiss = { showDecisionWheelBuilder = false }
        )
    }
    if (showEmojiGuessBuilder) {
        EmojiGuessBuilderSheet(
            onCreateDuel = { clue, ans -> viewModel.launchEmojiGuessDuel(clue, ans) },
            onDismiss = { showEmojiGuessBuilder = false }
        )
    }
    if (showWrappedDialog) {
        FriendshipWrappedDialog(
            chatName = chat.name,
            stats = chat.stats,
            totalMessages = messages.size,
            onSelectPet = viewModel::selectChatPet,
            onDismiss = { showWrappedDialog = false }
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
            initialStrokes = doodleInitialStrokes,
            onSendDoodle = viewModel::sendDoodle,
            onDismiss = {
                showDoodle = false
                doodleInitialStrokes = emptyList()
            }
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
private fun TypingDotsBubble(
    label: String? = null,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "typing")
    val a1 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "d1")
    val a2 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, delayMillis = 140), RepeatMode.Reverse), label = "d2")
    val a3 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, delayMillis = 280), RepeatMode.Reverse), label = "d3")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(LocalFunPalette.current.friendBubble)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LocalFunPalette.current.onFriendBubble.copy(alpha = 0.85f)
            )
        }
        listOf(a1, a2, a3).forEach { a ->
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .alpha(a)
                    .clip(CircleShape)
                    .background(LocalFunPalette.current.onFriendBubble)
            )
        }
    }
}
