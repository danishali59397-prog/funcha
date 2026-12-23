package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.BubbleStyle
import com.example.model.ChatMessage
import com.example.model.DeliveryStatus
import com.example.model.DoodleStroke
import com.example.model.MessageEffect
import com.example.model.MessageKind
import com.example.model.MessageSender
import com.example.model.NewsState
import com.example.model.PollState
import com.example.model.SoundEffectType
import com.example.model.VibeType
import com.example.model.VoiceNoteState
import com.example.model.VoicePreset
import com.example.ui.canvas.AnimatedWaveform
import com.example.ui.theme.LocalBubbleStyle
import com.example.ui.theme.LocalFunPalette
import com.example.ui.theme.bubbleBorderFor
import com.example.ui.theme.bubbleGradientFor
import com.example.ui.theme.bubbleShapeFor
import com.example.ui.theme.bubbleTextColorFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val quickReactions = listOf("❤️", "😂", "🔥", "😮", "😢", "👍")

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ChatMessageRow(
    message: ChatMessage,
    playingSoundId: String?,
    playingVoiceId: String? = null,
    playingVoiceProgress: Float = 0f,
    voiceSpeedMultiplier: Float = 1.0f,
    showSenderName: Boolean = false,
    currentUserId: String = "",
    myDisplayName: String = "",
    friendDisplayName: String = "",
    isHighlighted: Boolean = false,
    isFromMeOverride: Boolean? = null,
    isAiOverride: Boolean? = null,
    isFirstInGroup: Boolean = true,
    isLastInGroup: Boolean = true,
    formattedTime: String = "",
    onRetrySend: (() -> Unit)? = null,
    onQuotedMessageTap: (String) -> Unit = {},
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onTogglePin: () -> Unit,
    onOpenGhostwriter: () -> Unit,
    onRoastThis: () -> Unit = {},
    onHypeThis: () -> Unit = {},
    onPlaySound: (SoundEffectType) -> Unit,
    onPlayVoice: (VoiceNoteState, VoicePreset) -> Unit = { _, _ -> },
    onStopVoice: () -> Unit = {},
    onVoicePresetChange: (VoicePreset) -> Unit = {},
    onCycleVoiceSpeed: () -> Unit = {},
    onPollVote: (Int) -> Unit = {},
    onOpenGift: () -> Unit = {},
    onToggleChecklistItem: (String) -> Unit = {},
    onTriggerVibe: (VibeType) -> Unit,
    onScratchRevealed: () -> Unit,
    onSpoilerRevealed: () -> Unit = {},
    onViewOnceOpened: () -> Unit = {},
    onViewOnceBurned: () -> Unit = {},
    onAddToDoodle: (List<DoodleStroke>) -> Unit = {},
    onWheelSpin: (Int, String, String) -> Unit,
    onDecisionWheelSpin: (Int, String) -> Unit = { _, _ -> },
    onRpsPick: (String) -> Unit = {},
    onRpsNextRound: () -> Unit = {},
    onEmojiGuessSubmit: (String) -> Unit = {},
    onTttMove: (Int) -> Unit,
    onTttReset: () -> Unit,
    onLikelyVote: (String) -> Unit,
    onQuizAnswer: (Int) -> Unit,
    onQuizReset: () -> Unit,
    onTruthGuess: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (message.sender == MessageSender.SYSTEM) {
        SystemBannerChip(text = message.text, modifier = modifier)
        return
    }

    val palette = LocalFunPalette.current
    val bubbleStyle = LocalBubbleStyle.current
    val isAi = isAiOverride ?: (
        message.sender == MessageSender.AI ||
            message.kind == MessageKind.AI_REPLY ||
            message.senderId.equals("funchat_ai", ignoreCase = true) ||
            message.senderId.equals("AI", ignoreCase = true)
        )
    val isMe = if (isAi) {
        false
    } else {
        isFromMeOverride ?: if (currentUserId.isNotBlank() && message.senderId.isNotBlank()) {
            message.senderId.trim().equals(currentUserId.trim(), ignoreCase = true)
        } else {
            message.sender == MessageSender.ME
        }
    }
    val rawSenderName = message.senderName.trim()
    val isGenericName = rawSenderName.isBlank() ||
        rawSenderName.equals("You", ignoreCase = true) ||
        rawSenderName.equals("Encrypted Peer", ignoreCase = true)
    val displaySenderName = when {
        isAi -> "@AI"
        isMe -> if (!isGenericName) rawSenderName else myDisplayName.ifBlank { "Member" }
        else -> if (!isGenericName) rawSenderName else friendDisplayName.ifBlank { "Friend" }
    }
    val mentionHandles = remember(myDisplayName, friendDisplayName) {
        buildList {
            if (friendDisplayName.isNotBlank() &&
                !friendDisplayName.equals("Friend", ignoreCase = true) &&
                !friendDisplayName.equals("You", ignoreCase = true)
            ) {
                add(friendDisplayName.trim())
            }
            if (myDisplayName.isNotBlank() &&
                !myDisplayName.equals("Member", ignoreCase = true) &&
                !myDisplayName.equals("You", ignoreCase = true)
            ) {
                add(myDisplayName.trim())
            }
        }.distinctBy { it.lowercase() }
    }
    val isMentioningMe = remember(message.text, isMe, isAi, myDisplayName) {
        !isMe && !isAi &&
            myDisplayName.isNotBlank() &&
            !myDisplayName.equals("You", ignoreCase = true) &&
            !myDisplayName.equals("Member", ignoreCase = true) &&
            !myDisplayName.startsWith("User ", ignoreCase = true) &&
            containsHandleMention(message.text, myDisplayName.trim())
    }
    var showActionBar by remember { mutableStateOf(false) }
    var showCopyMenu by remember { mutableStateOf(false) }
    val copyText = remember(message.text, message.decryptError) {
        if (message.decryptError) "" else message.text.trim()
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnReply by rememberUpdatedState(onReply)
    val swipeOffsetX = remember(message.id) { Animatable(0f) }
    val swipeThresholdPx = remember(density) { with(density) { 80.dp.toPx() } }
    val swipeMaxPx = remember(density) { with(density) { 104.dp.toPx() } }
    val swipeProgress = (swipeOffsetX.value / swipeThresholdPx).coerceIn(0f, 1f)

    val fgColor = if (message.decryptError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        bubbleTextColorFor(palette, bubbleStyle, isMe = isMe, isAi = isAi)
    }
    val mentionAiColor = if (fgColor.luminance() > 0.5f) Color(0xFFFFD166) else Color(0xFF7C3AED)
    val mentionFriendColor = if (fgColor.luminance() > 0.5f) Color(0xFF7DD3FC) else Color(0xFF0284C7)
    val shape = remember(bubbleStyle, isMe, isFirstInGroup) {
        if (!isFirstInGroup && bubbleStyle == BubbleStyle.MODERN_PILL) {
            FOLLOWUP_GROUP_SHAPE
        } else {
            bubbleShapeFor(bubbleStyle, isMe)
        }
    }
    val timeLabel = remember(formattedTime, message.effectiveTimestamp) {
        formattedTime.ifBlank { formatClock(message.effectiveTimestamp) }
    }

    val bubbleAlpha = when (bubbleStyle) {
        BubbleStyle.NEON_GLASS -> 0.80f
        BubbleStyle.SLEEK_GLASSMORPHISM -> 0.94f
        else -> 1f
    }
    val errorColor = MaterialTheme.colorScheme.errorContainer
    val bubbleBrush = remember(bubbleStyle, isMe, isAi, message.decryptError, palette, errorColor) {
        if (message.decryptError) {
            Brush.linearGradient(listOf(errorColor, errorColor))
        } else {
            bubbleGradientFor(palette, isMe = isMe, isAi = isAi, alpha = bubbleAlpha, style = bubbleStyle)
        }
    }
    val borderStroke = remember(bubbleStyle, isMe, isAi, palette) {
        bubbleBorderFor(palette, bubbleStyle, isMe = isMe, isAi = isAi)
    }
    val shadowElev = if (bubbleStyle == BubbleStyle.SOFT_ROUNDED_SHADOW) 2.dp else 0.dp

    // Soft 1-second highlight glow pulse when jumped to from a quoted reply
    val highlightGlow = remember(message.id) { Animatable(0f) }
    LaunchedEffect(isHighlighted) {
        if (isHighlighted) {
            highlightGlow.snapTo(1f)
            highlightGlow.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 1050)
            )
        } else {
            highlightGlow.snapTo(0f)
        }
    }

    // SLAM spring entrance animation
    val slamScale = remember(message.id) { Animatable(if (message.effect == MessageEffect.SLAM) 0.5f else 1f) }
    LaunchedEffect(message.id, message.effect) {
        if (message.effect == MessageEffect.SLAM) {
            slamScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    val topGap = if (isFirstInGroup) 6.dp else 1.5.dp
    val bottomGap = if (isLastInGroup) 2.dp else 1.dp
    val showHeaderPill = (isFirstInGroup && (!isMe || isAi || showSenderName)) || isMentioningMe

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = topGap, bottom = bottomGap),
        horizontalAlignment = if (isMe && !isAi) Alignment.End else Alignment.Start
    ) {
        // Sender label + AI badge with subtle readability pill (shown cleanly on first bubble of each group)
        if (showHeaderPill) {
            Surface(
                shape = HEADER_PILL_SHAPE,
                color = if (palette.id.isDark) Color.Black.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.80f),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = displaySenderName,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (showSenderName && !isMe) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (isAi) palette.sparkColor else if (palette.id.isDark) Color(0xFFF4F6FF) else palette.colorScheme.onBackground
                    )
                    if (isAi) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.sparkColor.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = if (message.sentToLiveAi) "Live AI" else "@AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.sparkColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    } else if (isMentioningMe) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.sparkColor.copy(alpha = 0.24f),
                            modifier = Modifier.testTag("mentioned_you_chip_${message.id}")
                        ) {
                            Text(
                                text = "@ Mentioned you",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.sparkColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isMe && !isAi) Arrangement.End else Arrangement.Start
        ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(message.id, swipeThresholdPx, swipeMaxPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalDx = 0f
                        var totalDy = 0f
                        var lockedHorizontal = false
                        var triggeredHaptic = false
                        val touchSlop = viewConfiguration.touchSlop

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break

                            val delta = change.positionChange()
                            if (!lockedHorizontal) {
                                totalDx += delta.x
                                totalDy += delta.y
                                val absX = abs(totalDx)
                                val absY = abs(totalDy)
                                if (absX > touchSlop || absY > touchSlop) {
                                    // Require intentional rightward drag (> 2.5x vertical movement)
                                    if (totalDx > 0f && absX > absY * 2.5f) {
                                        lockedHorizontal = true
                                        change.consume()
                                        val damped = if (totalDx <= swipeThresholdPx) {
                                            totalDx
                                        } else {
                                            swipeThresholdPx + (totalDx - swipeThresholdPx) * 0.26f
                                        }.coerceAtMost(swipeMaxPx)
                                        scope.launch { swipeOffsetX.snapTo(damped) }
                                        if (!triggeredHaptic && damped >= swipeThresholdPx) {
                                            triggeredHaptic = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    } else {
                                        // Yield immediately to vertical scrolling
                                        break
                                    }
                                }
                            } else {
                                change.consume()
                                totalDx = (totalDx + delta.x).coerceAtLeast(0f)
                                val damped = if (totalDx <= swipeThresholdPx) {
                                    totalDx
                                } else {
                                    swipeThresholdPx + (totalDx - swipeThresholdPx) * 0.26f
                                }.coerceAtMost(swipeMaxPx)
                                scope.launch { swipeOffsetX.snapTo(damped) }
                                if (!triggeredHaptic && damped >= swipeThresholdPx) {
                                    triggeredHaptic = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                        }

                        if (lockedHorizontal) {
                            val shouldReply = triggeredHaptic || swipeOffsetX.value >= swipeThresholdPx
                            scope.launch {
                                swipeOffsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.62f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                            if (shouldReply) currentOnReply()
                        }
                    }
                },
            contentAlignment = if (isMe && !isAi) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            // Subtle reply indicator peeking out behind the bubble as swipe nears 64.dp
            if (swipeOffsetX.value > 4f) {
                Surface(
                    shape = CircleShape,
                    color = if (swipeProgress >= 1f) {
                        palette.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (swipeProgress >= 1f) palette.colorScheme.primary else palette.borderColor.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp)
                        .size(34.dp)
                        .graphicsLayer {
                            alpha = (swipeProgress * 1.15f).coerceIn(0f, 1f)
                            val s = 0.65f + 0.4f * swipeProgress
                            scaleX = s
                            scaleY = s
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = "Swipe to reply",
                            tint = if (swipeProgress >= 1f) palette.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.graphicsLayer { translationX = swipeOffsetX.value }
            ) {
            // Comic pop offset shadow
            if (bubbleStyle == BubbleStyle.COMIC_POP) {
                Surface(
                    shape = shape,
                    color = if (palette.id.isDark) palette.accentGlow.copy(alpha = 0.4f) else Color(0xFF1F1624).copy(alpha = 0.25f),
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                ) {}
            }

            val effectiveBorder = when {
                highlightGlow.value > 0.02f -> BorderStroke(
                    width = (1.5f + highlightGlow.value * 1.6f).dp,
                    color = palette.sparkColor.copy(alpha = (0.35f + highlightGlow.value * 0.65f).coerceIn(0f, 1f))
                )
                isMentioningMe -> BorderStroke(
                    width = 1.5.dp,
                    color = palette.sparkColor.copy(alpha = 0.85f)
                )
                else -> borderStroke
            }
            Surface(
                shape = shape,
                color = Color.Transparent,
                border = effectiveBorder,
                tonalElevation = if (isMe) 2.dp else 1.dp,
                shadowElevation = shadowElev,
                modifier = Modifier
                    .widthIn(max = 296.dp)
                    .graphicsLayer {
                        scaleX = slamScale.value
                        scaleY = slamScale.value
                    }
                    .clip(shape)
                    .background(brush = bubbleBrush, shape = shape)
                    .drawWithContent {
                        drawContent()
                        if (highlightGlow.value > 0.01f) {
                            drawRect(palette.sparkColor.copy(alpha = highlightGlow.value * 0.28f))
                        }
                    }
                    .then(
                        if (bubbleStyle == BubbleStyle.STITCHED_RIBBON) {
                            Modifier.drawWithContent {
                                drawContent()
                                val inset = 4.dp.toPx()
                                drawRoundRect(
                                    color = fgColor.copy(alpha = 0.42f),
                                    topLeft = Offset(inset, inset),
                                    size = Size(
                                        (size.width - inset * 2).coerceAtLeast(1f),
                                        (size.height - inset * 2).coerceAtLeast(1f)
                                    ),
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                    style = Stroke(
                                        width = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f))
                                    )
                                )
                            }
                        } else Modifier
                    )
                    .combinedClickable(
                        onClick = {
                            if (copyText.isNotBlank()) {
                                showCopyMenu = true
                            } else {
                                showActionBar = !showActionBar
                            }
                        },
                        onLongClick = { showActionBar = true },
                        onDoubleClick = { onReact("❤️") }
                    )
                    .testTag("message_bubble_${message.id}")
            ) {
                Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                    // Sleek reply-quote preview bar with colored vertical accent strip
                    if (!message.replyPreview.isNullOrBlank()) {
                        val accentBarColor = if (isMe) {
                            palette.sparkColor
                        } else if (isAi) {
                            palette.sparkColor
                        } else {
                            palette.colorScheme.primary
                        }
                        val canJump = !message.replyToId.isNullOrBlank()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = if (palette.id.isDark) 0.34f else 0.09f),
                            contentColor = fgColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 7.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .then(
                                    if (canJump) {
                                        Modifier
                                            .clickable { onQuotedMessageTap(message.replyToId!!) }
                                            .testTag("quoted_preview_${message.id}")
                                    } else Modifier
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(24.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(accentBarColor)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Reply,
                                            contentDescription = null,
                                            tint = accentBarColor,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "Reply",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = accentBarColor
                                        )
                                    }
                                    val styledPreview = remember(message.replyPreview, mentionHandles, mentionAiColor, mentionFriendColor) {
                                        buildMentionHighlightedText(
                                            text = message.replyPreview,
                                            friendHandles = mentionHandles,
                                            aiColor = mentionAiColor,
                                            friendColor = mentionFriendColor
                                        )
                                    }
                                    Text(
                                        text = styledPreview,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        color = fgColor.copy(alpha = 0.86f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Body by message kind
                    when (message.kind) {
                        MessageKind.VIBE_BOMB -> {
                            val vibe = message.vibeType ?: VibeType.CONFETTI
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .clickable { onTriggerVibe(vibe) }
                                    .padding(vertical = 2.dp)
                            ) {
                                Text(vibe.emoji, fontSize = 30.sp)
                                Column {
                                    Text(
                                        text = "${vibe.label} Vibe Bomb!",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = fgColor
                                    )
                                    Text(
                                        text = "Tap to replay explosion",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = fgColor.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }

                        MessageKind.SOUND -> {
                            val sound = message.soundType ?: SoundEffectType.BADUM_TSS
                            val isPlaying = playingSoundId == message.id
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .clickable { onPlaySound(sound) }
                                    .padding(vertical = 2.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = fgColor.copy(alpha = 0.16f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            if (isPlaying) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.PlayArrow,
                                            contentDescription = "Play ${sound.label}",
                                            tint = fgColor
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${sound.emoji} ${sound.label}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = fgColor
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    AnimatedWaveform(
                                        isPlaying = isPlaying,
                                        barColor = fgColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(22.dp)
                                    )
                                }
                            }
                        }

                        MessageKind.DOODLE -> {
                            DoodleReplayCard(
                                strokes = message.doodleStrokes,
                                caption = message.text,
                                fgColor = fgColor,
                                onAddToDoodle = { onAddToDoodle(message.doodleStrokes) }
                            )
                        }

                        MessageKind.BREAKING_NEWS -> {
                            message.newsState?.let { news ->
                                BreakingNewsCardContent(news = news)
                            } ?: Text(message.text, color = fgColor, style = MaterialTheme.typography.bodyLarge)
                        }

                        MessageKind.GAME_WHEEL -> {
                            message.wheelState?.let { state ->
                                SpinWheelCard(
                                    state = state,
                                    onSpinResult = onWheelSpin
                                )
                            }
                        }

                        MessageKind.GAME_TTT -> {
                            message.tttState?.let { state ->
                                TicTacToeCard(
                                    state = state,
                                    onCellTap = onTttMove,
                                    onReset = onTttReset
                                )
                            }
                        }

                        MessageKind.GAME_LIKELY -> {
                            message.likelyState?.let { state ->
                                LikelyVoteCard(
                                    state = state,
                                    fgColor = fgColor,
                                    onVote = onLikelyVote
                                )
                            }
                        }

                        MessageKind.GAME_QUIZ -> {
                            message.quizState?.let { state ->
                                MatchQuizCard(
                                    state = state,
                                    fgColor = fgColor,
                                    onAnswer = onQuizAnswer,
                                    onReset = onQuizReset
                                )
                            }
                        }

                        MessageKind.GAME_TRUTHS -> {
                            message.truthsState?.let { state ->
                                TwoTruthsCard(
                                    state = state,
                                    fgColor = fgColor,
                                    onGuess = onTruthGuess
                                )
                            }
                        }

                        MessageKind.PHOTO -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AsyncImage(
                                    model = message.photoUri,
                                    contentDescription = message.text.ifBlank { "Shared photo" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                if (message.text.isNotBlank()) {
                                    Text(message.text, style = MaterialTheme.typography.bodyMedium, color = fgColor)
                                }
                            }
                        }

                        MessageKind.VOICE_NOTE -> {
                            message.voiceNote?.let { vn ->
                                VoiceNoteCardContent(
                                    voiceNote = vn,
                                    isPlaying = playingVoiceId == message.id,
                                    progress = if (playingVoiceId == message.id) playingVoiceProgress else 0f,
                                    speedMultiplier = voiceSpeedMultiplier,
                                    fgColor = fgColor,
                                    onPlay = { preset -> onPlayVoice(vn, preset) },
                                    onStop = onStopVoice,
                                    onPresetChange = onVoicePresetChange,
                                    onCycleSpeed = onCycleVoiceSpeed
                                )
                            } ?: Text(message.text, style = MaterialTheme.typography.bodyMedium, color = fgColor)
                        }

                        MessageKind.LIVE_POLL -> {
                            message.pollState?.let { poll ->
                                LivePollCardContent(
                                    poll = poll,
                                    fgColor = fgColor,
                                    accentColor = palette.sparkColor,
                                    onVote = onPollVote
                                )
                            } ?: Text(message.text, style = MaterialTheme.typography.bodyMedium, color = fgColor)
                        }

                        MessageKind.GIFT_BOX -> {
                            message.giftState?.let { gift ->
                                GiftBoxCardContent(
                                    gift = gift,
                                    fgColor = fgColor,
                                    accentColor = palette.sparkColor,
                                    onOpen = onOpenGift
                                )
                            } ?: Text(message.text, style = MaterialTheme.typography.bodyMedium, color = fgColor)
                        }

                        MessageKind.DEDICATION -> {
                            message.dedicationState?.let { ded ->
                                DedicationCardContent(
                                    dedication = ded,
                                    fgColor = fgColor
                                )
                            } ?: Text(message.text, style = MaterialTheme.typography.bodyMedium, color = fgColor)
                        }

                        MessageKind.CHECKLIST -> {
                            message.checklistState?.let { cl ->
                                ChecklistCardContent(
                                    checklist = cl,
                                    fgColor = fgColor,
                                    accentColor = palette.sparkColor,
                                    onToggleItem = onToggleChecklistItem
                                )
                            } ?: Text(message.text, style = MaterialTheme.typography.bodyMedium, color = fgColor)
                        }

                        MessageKind.TRUTH_DARE_CARD -> {
                            message.truthDareState?.let { td ->
                                TruthDareCardContent(
                                    card = td,
                                    fgColor = fgColor,
                                    accentColor = palette.sparkColor
                                )
                            } ?: Text(message.text, style = MaterialTheme.typography.bodyMedium, color = fgColor)
                        }

                        MessageKind.STICKER -> {
                            message.stickerState?.let { stk ->
                                StickerBubbleContent(sticker = stk, fgColor = fgColor)
                            } ?: Text(message.text, style = MaterialTheme.typography.bodyMedium, color = fgColor)
                        }

                        MessageKind.GAME_RPS -> {
                            message.rpsState?.let { rps ->
                                SecretRpsCard(
                                    state = rps,
                                    fgColor = fgColor,
                                    accentColor = palette.sparkColor,
                                    onPick = onRpsPick,
                                    onNextRound = onRpsNextRound
                                )
                            }
                        }

                        MessageKind.GAME_DECISION_WHEEL -> {
                            message.decisionWheelState?.let { dw ->
                                DecisionWheelCard(
                                    state = dw,
                                    fgColor = fgColor,
                                    accentColor = palette.sparkColor,
                                    onSpinWinner = onDecisionWheelSpin
                                )
                            }
                        }

                        MessageKind.GAME_EMOJI_GUESS -> {
                            message.emojiGuessState?.let { eg ->
                                EmojiGuessCard(
                                    state = eg,
                                    fgColor = fgColor,
                                    accentColor = palette.sparkColor,
                                    onSubmitGuess = onEmojiGuessSubmit
                                )
                            }
                        }

                        MessageKind.NUDGE -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("👋", fontSize = 24.sp)
                                Text(
                                    text = message.text.takeUnless { it.isBlank() || it.startsWith("You nudged", ignoreCase = true) }
                                        ?: "$displaySenderName nudged you!",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = fgColor
                                )
                            }
                        }

                        else -> {
                            StyledTextMessageBody(
                                message = message,
                                fgColor = fgColor,
                                accentColor = palette.sparkColor,
                                mentionHandles = mentionHandles,
                                mentionAiColor = mentionAiColor,
                                mentionFriendColor = mentionFriendColor,
                                onScratchRevealed = onScratchRevealed,
                                onSpoilerRevealed = onSpoilerRevealed,
                                onViewOnceOpened = onViewOnceOpened,
                                onViewOnceBurned = onViewOnceBurned
                            )
                        }
                    }

                    // Footer: timestamp + pin mark
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (message.effect != MessageEffect.NORMAL && message.kind == MessageKind.TEXT) {
                            Text(
                                text = message.effect.emoji,
                                fontSize = 10.sp
                            )
                        }
                        if (message.isPinned) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = "Pinned memory",
                                tint = palette.sparkColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = fgColor.copy(alpha = 0.68f)
                        )
                        if (isMe && !isAi) {
                            when {
                                message.sendFailed || message.deliveryStatus == DeliveryStatus.QUEUED -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = onRetrySend != null) { onRetrySend?.invoke() }
                                        .testTag("retry_send_${message.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.ErrorOutline,
                                        contentDescription = "Send failed, tap to retry",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    if (message.sendFailed) {
                                        Text(
                                            text = "Retry",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                message.deliveryStatus == DeliveryStatus.SENDING -> Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = "Sending",
                                    tint = fgColor.copy(alpha = 0.62f),
                                    modifier = Modifier.size(13.dp)
                                )
                                message.deliveryStatus == DeliveryStatus.SENT -> Icon(
                                    Icons.Rounded.Done,
                                    contentDescription = "Sent",
                                    tint = fgColor.copy(alpha = 0.65f),
                                    modifier = Modifier.size(14.dp)
                                )
                                message.deliveryStatus == DeliveryStatus.DELIVERED -> Icon(
                                    Icons.Rounded.DoneAll,
                                    contentDescription = "Delivered",
                                    tint = fgColor.copy(alpha = 0.68f),
                                    modifier = Modifier.size(15.dp)
                                )
                                message.deliveryStatus == DeliveryStatus.READ -> Icon(
                                    Icons.Rounded.DoneAll,
                                    contentDescription = "Read",
                                    tint = READ_TICK_BLUE,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Decorative outer corner accents for Floral Corner & Stitched Ribbon
            if (bubbleStyle == BubbleStyle.FLORAL_CORNER) {
                Text(
                    text = if (isMe) "🌸" else "🌿",
                    fontSize = 13.sp,
                    modifier = Modifier
                        .align(if (isMe) Alignment.TopEnd else Alignment.TopStart)
                        .offset(x = if (isMe) 6.dp else (-6).dp, y = (-6).dp)
                )
            } else if (bubbleStyle == BubbleStyle.STITCHED_RIBBON) {
                Text(
                    text = "✨",
                    fontSize = 11.sp,
                    modifier = Modifier
                        .align(if (isMe) Alignment.TopStart else Alignment.TopEnd)
                        .offset(x = if (isMe) (-5).dp else 5.dp, y = (-5).dp)
                )
            }

            // Sleek compact tap-to-copy menu anchored to this message bubble
            DropdownMenu(
                expanded = showCopyMenu && copyText.isNotBlank(),
                onDismissRequest = { showCopyMenu = false },
                shape = RoundedCornerShape(14.dp),
                containerColor = if (palette.id.isDark) Color(0xFF1F2233) else Color(0xFFFFFFFF),
                border = BorderStroke(1.dp, palette.borderColor.copy(alpha = 0.55f)),
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.testTag("message_copy_menu_${message.id}")
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Copy",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (palette.id.isDark) Color(0xFFF4F6FF) else Color(0xFF1B1E2E)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy message",
                            tint = if (palette.id.isDark) palette.sparkColor else palette.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showCopyMenu = false
                        runCatching {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("FunChat message", copyText))
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("message_copy_item_${message.id}")
                )
            }
            }
        }
        }

        // Reaction pills row
        if (message.reactions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp)
            ) {
                message.reactions.forEach { (emoji, count) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, palette.borderColor.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clickable { onReact(emoji) }
                            .padding(vertical = 1.dp)
                    ) {
                        Text(
                            text = if (count > 1) "$emoji $count" else emoji,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Quick action bar on tap/long-press
        AnimatedVisibility(visible = showActionBar) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, palette.borderColor.copy(alpha = 0.55f)),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        quickReactions.forEach { emoji ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onReact(emoji)
                                        showActionBar = false
                                    }
                            ) {
                                Text(emoji, fontSize = 19.sp)
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        IconButton(onClick = { onReply(); showActionBar = false }) {
                            Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = "Reply")
                        }
                        IconButton(onClick = { onTogglePin(); showActionBar = false }) {
                            Icon(
                                if (message.isPinned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = if (message.isPinned) "Unpin" else "Pin to Memory Wall",
                                tint = if (message.isPinned) palette.sparkColor else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!isMe && message.text.isNotBlank()) {
                            IconButton(onClick = { onOpenGhostwriter(); showActionBar = false }) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = "Reply Ghostwriter",
                                    tint = palette.sparkColor
                                )
                            }
                        }
                        if (message.text.isNotBlank() && message.kind != MessageKind.GAME_TTT && message.kind != MessageKind.GAME_WHEEL) {
                            FilterChip(
                                selected = false,
                                onClick = { onRoastThis(); showActionBar = false },
                                label = { Text("🔥 Roast This", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("action_roast_${message.id}")
                            )
                            FilterChip(
                                selected = false,
                                onClick = { onHypeThis(); showActionBar = false },
                                label = { Text("💖 Hype This", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("action_hype_${message.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DateDividerPill(label: String, modifier: Modifier = Modifier) {
    val palette = LocalFunPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = DATE_DIVIDER_SHAPE,
            color = if (palette.id.isDark) Color.Black.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.88f),
            contentColor = if (palette.id.isDark) Color(0xFFE6E9F5) else Color(0xFF2B2D3A),
            border = BorderStroke(0.6.dp, palette.borderColor.copy(alpha = 0.4f))
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp
                ),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun SystemBannerChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = DATE_DIVIDER_SHAPE,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, LocalFunPalette.current.borderColor.copy(alpha = 0.45f))
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

private fun containsHandleMention(text: String, handle: String): Boolean {
    if (text.isBlank() || handle.isBlank()) return false
    val escaped = Regex.escape(handle.trim())
    val regex = Regex("(?i)(?:^|(?<![\\w.]))@$escaped(?=\\s|$|[^\\w])")
    return regex.containsMatchIn(text)
}

internal fun buildMentionHighlightedText(
    text: String,
    friendHandles: List<String>,
    aiColor: Color,
    friendColor: Color
): AnnotatedString {
    if (!text.contains('@')) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        val aiRegex = Regex("(?i)(?:^|(?<![\\w.]))@ai(?=\\s|$|[^\\w])")
        aiRegex.findAll(text).forEach { match ->
            addStyle(
                style = SpanStyle(
                    color = aiColor,
                    fontWeight = FontWeight.ExtraBold
                ),
                start = match.range.first,
                end = match.range.last + 1
            )
        }
        friendHandles.forEach { raw ->
            val handle = raw.trim()
            if (handle.isNotEmpty() && !handle.equals("AI", ignoreCase = true)) {
                val escaped = Regex.escape(handle)
                val friendRegex = Regex("(?i)(?:^|(?<![\\w.]))@$escaped(?=\\s|$|[^\\w])")
                friendRegex.findAll(text).forEach { match ->
                    addStyle(
                        style = SpanStyle(
                            color = friendColor,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        start = match.range.first,
                        end = match.range.last + 1
                    )
                }
            }
        }
    }
}

@Composable
private fun StyledTextMessageBody(
    message: ChatMessage,
    fgColor: Color,
    accentColor: Color,
    mentionHandles: List<String>,
    mentionAiColor: Color,
    mentionFriendColor: Color,
    onScratchRevealed: () -> Unit,
    onSpoilerRevealed: () -> Unit,
    onViewOnceOpened: () -> Unit,
    onViewOnceBurned: () -> Unit
) {
    val styledText = remember(message.text, mentionHandles, mentionAiColor, mentionFriendColor) {
        buildMentionHighlightedText(
            text = message.text,
            friendHandles = mentionHandles,
            aiColor = mentionAiColor,
            friendColor = mentionFriendColor
        )
    }
    when (message.effect) {
        MessageEffect.SLAM -> {
            Text(
                text = styledText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 28.sp
                ),
                color = fgColor
            )
        }
        MessageEffect.WHISPER -> {
            Text(
                text = styledText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 0.4.sp
                ),
                color = fgColor.copy(alpha = 0.8f)
            )
        }
        MessageEffect.TYPEWRITER -> {
            var visibleCount by remember(message.id) { mutableIntStateOf(0) }
            LaunchedEffect(message.id) {
                visibleCount = 0
                while (visibleCount < message.text.length) {
                    delay(28L)
                    visibleCount++
                }
            }
            val shownRaw = message.text.take(visibleCount) + if (visibleCount < message.text.length) "▌" else ""
            val shown = remember(shownRaw, mentionHandles, mentionAiColor, mentionFriendColor) {
                buildMentionHighlightedText(
                    text = shownRaw,
                    friendHandles = mentionHandles,
                    aiColor = mentionAiColor,
                    friendColor = mentionFriendColor
                )
            }
            Text(
                text = shown,
                style = MaterialTheme.typography.bodyLarge,
                color = fgColor
            )
        }
        MessageEffect.SCRATCH -> {
            ScratchToRevealCard(
                secretText = message.text,
                alreadyRevealed = message.scratchRevealed,
                fgColor = fgColor,
                onRevealed = onScratchRevealed
            )
        }
        MessageEffect.SPOILER -> {
            SpoilerBlurCard(
                text = message.text,
                revealed = message.spoilerRevealed,
                fgColor = fgColor,
                onReveal = onSpoilerRevealed
            )
        }
        MessageEffect.VIEW_ONCE -> {
            ViewOnceBurnCard(
                text = message.text,
                openedAtMs = message.viewOnceOpenedAt,
                burned = message.viewOnceBurned,
                fgColor = fgColor,
                accentColor = accentColor,
                onOpen = onViewOnceOpened,
                onBurnComplete = onViewOnceBurned
            )
        }
        MessageEffect.TIME_CAPSULE -> {
            TimeCapsuleCard(
                text = message.text,
                unlockAtMs = message.unlockAtMs,
                fgColor = fgColor,
                accentColor = accentColor
            )
        }
        MessageEffect.NORMAL -> {
            Text(
                text = styledText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                ),
                color = fgColor
            )
        }
    }
}

/**
 * Real Compose Canvas scratch-off foil layer using BlendMode.Clear + pointer drag gestures.
 */
@Composable
fun ScratchToRevealCard(
    secretText: String,
    alreadyRevealed: Boolean,
    fgColor: Color,
    onRevealed: () -> Unit
) {
    val scratchedPoints = remember { mutableStateListOf<Offset>() }
    var revealed by remember(alreadyRevealed) { mutableStateOf(alreadyRevealed) }
    var dragCount by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (revealed) "🎁 Revealed Secret" else "🎁 Scratch foil to reveal!",
            style = MaterialTheme.typography.labelMedium,
            color = fgColor.copy(alpha = 0.9f)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = secretText,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = fgColor,
                modifier = Modifier.padding(12.dp)
            )
            if (!revealed) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDrag = { change, _ ->
                                    change.consume()
                                    scratchedPoints.add(change.position)
                                    dragCount++
                                    if (dragCount > 24 && !revealed) {
                                        revealed = true
                                        onRevealed()
                                    }
                                }
                            )
                        }
                        .testTag("scratch_canvas")
                ) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFB8C0D4), Color(0xFFE7ECF7), Color(0xFF9BA5BD))
                        )
                    )
                    // Subtle foil stripes
                    var sx = -size.height
                    while (sx < size.width + size.height) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.28f),
                            start = Offset(sx, 0f),
                            end = Offset(sx + size.height, size.height),
                            strokeWidth = 10f
                        )
                        sx += 36f
                    }
                    scratchedPoints.forEach { pt ->
                        drawCircle(
                            color = Color.Transparent,
                            radius = 36f,
                            center = pt,
                            blendMode = BlendMode.Clear
                        )
                    }
                }
            }
        }
    }
}

/**
 * Live stroke-by-stroke animated Doodle replay bubble.
 */
@Composable
fun DoodleReplayCard(
    strokes: List<DoodleStroke>,
    caption: String,
    fgColor: Color,
    onAddToDoodle: () -> Unit = {}
) {
    var replayKey by remember { mutableIntStateOf(0) }
    var drawnPointLimit by remember(replayKey, strokes) { mutableIntStateOf(0) }
    val totalPoints = remember(strokes) { strokes.sumOf { it.points.size } }

    LaunchedEffect(replayKey, strokes) {
        drawnPointLimit = 0
        if (totalPoints == 0) return@LaunchedEffect
        val stepDelay = (1200L / totalPoints.coerceAtLeast(1)).coerceIn(8L, 28L)
        for (i in 1..totalPoints) {
            drawnPointLimit = i
            delay(stepDelay)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF101325))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                .clickable { replayKey++ }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                var remaining = drawnPointLimit
                for (stroke in strokes) {
                    if (remaining <= 0) break
                    val takeCount = stroke.points.size.coerceAtMost(remaining)
                    if (takeCount >= 2) {
                        val path = Path().apply {
                            val first = stroke.points[0]
                            moveTo(first.x * size.width, first.y * size.height)
                            for (i in 1 until takeCount) {
                                val p = stroke.points[i]
                                lineTo(p.x * size.width, p.y * size.height)
                            }
                        }
                        drawPath(
                            path = path,
                            color = Color(stroke.colorHex),
                            style = Stroke(
                                width = stroke.widthDp.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    } else if (takeCount == 1) {
                        val p = stroke.points[0]
                        drawCircle(
                            color = Color(stroke.colorHex),
                            radius = (stroke.widthDp.dp.toPx() / 2f),
                            center = Offset(p.x * size.width, p.y * size.height)
                        )
                    }
                    remaining -= takeCount
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Icon(
                    Icons.Rounded.Replay,
                    contentDescription = "Replay doodle",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(6.dp)
                        .size(16.dp)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = caption.ifBlank { "Tap to replay" },
                style = MaterialTheme.typography.bodySmall,
                color = fgColor.copy(alpha = 0.85f),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = fgColor.copy(alpha = 0.16f),
                modifier = Modifier
                    .clickable { onAddToDoodle() }
                    .padding(start = 6.dp)
            ) {
                Text(
                    text = "🎨 Add to Doodle",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = fgColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun BreakingNewsCardContent(news: NewsState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1A070B))
            .border(1.5.dp, Color(0xFFFFD600), RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFD90429))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "● LIVE  ${news.tag}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Text(
                text = "FCTV",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFFFFD600)
            )
        }
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = news.headline.uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFFFD600))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = news.subheadline,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF1B1200)
                )
            }
        }
    }
}

@Composable
private fun VoiceNoteCardContent(
    voiceNote: VoiceNoteState,
    isPlaying: Boolean,
    progress: Float,
    speedMultiplier: Float,
    fgColor: Color,
    onPlay: (VoicePreset) -> Unit,
    onStop: () -> Unit,
    onPresetChange: (VoicePreset) -> Unit,
    onCycleSpeed: () -> Unit
) {
    val activePreset = voiceNote.preset
    val durationSec = (voiceNote.durationMs / 1000L).coerceAtLeast(1L)
    val speedLabel = when (speedMultiplier) {
        1.5f -> "1.5x"
        2.0f -> "2x"
        else -> "1x"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = { if (isPlaying) onStop() else onPlay(activePreset) },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(fgColor.copy(alpha = 0.18f))
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Stop voice note" else "Play voice note",
                    tint = fgColor
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${activePreset.emoji} Voice • ${durationSec}s",
                        style = MaterialTheme.typography.titleSmall,
                        color = fgColor
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = fgColor.copy(alpha = 0.22f),
                        modifier = Modifier
                            .clickable { onCycleSpeed() }
                            .testTag("voice_speed_toggle")
                    ) {
                        Text(
                            text = speedLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = fgColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                AnimatedWaveform(
                    isPlaying = isPlaying,
                    barColor = fgColor,
                    progress = progress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                )
            }
        }
        // Switch voice changer preset right during playback or before replaying
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            VoicePreset.entries.forEach { preset ->
                val selected = preset == activePreset
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) fgColor.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.14f),
                    border = if (selected) BorderStroke(1.dp, fgColor.copy(alpha = 0.7f)) else null,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPresetChange(preset) }
                ) {
                    Text(
                        text = "${preset.emoji} ${preset.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LivePollCardContent(
    poll: PollState,
    fgColor: Color,
    accentColor: Color,
    onVote: (Int) -> Unit
) {
    val total = poll.totalVotes
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("📊 LIVE POLL", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.75f))
            Text(
                text = if (total == 1) "1 vote" else "$total votes",
                style = MaterialTheme.typography.labelSmall,
                color = fgColor.copy(alpha = 0.75f)
            )
        }
        Text(
            text = poll.question,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = fgColor
        )
        poll.options.forEachIndexed { idx, optText ->
            val votes = poll.votesByOption[idx] ?: 0
            val pct = if (total > 0) votes.toFloat() / total.toFloat() else 0f
            val isMine = poll.myVoteIndex == idx
            val barAnim = remember(pct) { Animatable(0f) }
            LaunchedEffect(pct) {
                barAnim.animateTo(pct, tween(380))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.14f))
                    .border(
                        width = if (isMine) 1.5.dp else 1.dp,
                        color = if (isMine) accentColor else fgColor.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onVote(idx) }
            ) {
                if (total > 0) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(end = 0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(barAnim.value.coerceIn(0f, 1f))
                                .height(48.dp)
                                .background(
                                    if (isMine) accentColor.copy(alpha = 0.34f)
                                    else fgColor.copy(alpha = 0.16f)
                                )
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isMine) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Your vote",
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = optText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = fgColor
                        )
                    }
                    if (total > 0) {
                        Text(
                            text = "${(pct * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = fgColor
                        )
                    }
                }
            }
        }
    }
}

private val FOLLOWUP_GROUP_SHAPE = RoundedCornerShape(16.dp)
private val HEADER_PILL_SHAPE = RoundedCornerShape(10.dp)
private val DATE_DIVIDER_SHAPE = RoundedCornerShape(14.dp)
private val READ_TICK_BLUE = Color(0xFF38BDF8)

private val clockFormat = ThreadLocal.withInitial {
    SimpleDateFormat("h:mm a", Locale.getDefault())
}

private fun formatClock(ts: Long): String {
    return clockFormat.get()?.format(Date(ts)) ?: ""
}
