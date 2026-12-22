package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.StickerState
import com.example.utils.StickerManager
import kotlinx.coroutines.delay

/**
 * Spoiler Blur bubble: text renders blurred with subtle shimmer until tapped to reveal.
 */
@Composable
fun SpoilerBlurCard(
    text: String,
    revealed: Boolean,
    fgColor: Color,
    onReveal: () -> Unit
) {
    val shimmer = rememberInfiniteTransition(label = "spoiler_shimmer")
    val pulse by shimmer.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "spoiler_alpha"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !revealed) { onReveal() }
            .testTag("spoiler_card")
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = fgColor,
            modifier = if (revealed) Modifier else Modifier.blur(12.dp).alpha(0.35f)
        )
        if (!revealed) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                fgColor.copy(alpha = 0.22f * pulse),
                                fgColor.copy(alpha = 0.34f * pulse),
                                fgColor.copy(alpha = 0.22f * pulse)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🌫️ Tap to reveal spoiler",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = fgColor,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

/**
 * View-Once Burn Secret: sealed pill that unlocks once for 10 seconds with a circular
 * countdown, then permanently wipes its content locally ("🔥 Secret vanished").
 */
@Composable
fun ViewOnceBurnCard(
    text: String,
    openedAtMs: Long,
    burned: Boolean,
    fgColor: Color,
    accentColor: Color,
    onOpen: () -> Unit,
    onBurnComplete: () -> Unit
) {
    var remainingMs by remember(openedAtMs, burned) { mutableLongStateOf(10_000L) }

    LaunchedEffect(openedAtMs, burned) {
        if (burned || openedAtMs <= 0L) return@LaunchedEffect
        while (true) {
            val left = (10_000L - (System.currentTimeMillis() - openedAtMs)).coerceAtLeast(0L)
            remainingMs = left
            if (left <= 0L) {
                onBurnComplete()
                break
            }
            delay(100L)
        }
    }

    when {
        burned -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Text(
                    text = "🔥 Secret vanished",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = fgColor.copy(alpha = 0.65f)
                )
            }
        }
        openedAtMs <= 0L -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = accentColor.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                modifier = Modifier
                    .clickable { onOpen() }
                    .testTag("view_once_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("🔥", fontSize = 18.sp)
                    Column {
                        Text(
                            "View-Once Secret",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = fgColor
                        )
                        Text(
                            "Tap to unlock • burns in 10s",
                            style = MaterialTheme.typography.labelSmall,
                            color = fgColor.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }
        else -> {
            val secLeft = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)
            val sweep = (remainingMs / 10_000f) * 360f
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(fgColor.copy(alpha = 0.18f), style = Stroke(width = 4.dp.toPx()))
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$secLeft",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = fgColor
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = fgColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Time-Capsule message: locked until unlockAtMs with a live countdown badge.
 */
@Composable
fun TimeCapsuleCard(
    text: String,
    unlockAtMs: Long,
    fgColor: Color,
    accentColor: Color
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val locked = nowMs < unlockAtMs

    LaunchedEffect(unlockAtMs) {
        while (System.currentTimeMillis() < unlockAtMs) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
        nowMs = System.currentTimeMillis()
    }

    if (!locked) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "⏳ Time-Capsule Unlocked!",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
            Text(text = text, style = MaterialTheme.typography.bodyLarge, color = fgColor)
        }
    } else {
        val remSec = ((unlockAtMs - nowMs) / 1000L).coerceAtLeast(1L)
        val label = when {
            remSec >= 3600L -> "${remSec / 3600L}h ${(remSec % 3600L) / 60L}m"
            remSec >= 60L -> "${remSec / 60L}m ${remSec % 60L}s"
            else -> "${remSec}s"
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Black.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("⏳", fontSize = 16.sp)
                }
                Column {
                    Text(
                        "Time-Capsule Locked",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = fgColor
                    )
                    Text(
                        "Opens in $label",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
            }
        }
    }
}

/**
 * Compressed sticker renderer backed by StickerManager's bounded LRU cache.
 */
@Composable
fun StickerBubbleContent(
    sticker: StickerState,
    fgColor: Color
) {
    var bmp by remember(sticker.base64Webp.hashCode()) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(sticker.base64Webp) {
        bmp = StickerManager.decodeCachedBitmapFromBase64(sticker.base64Webp)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val loaded = bmp
        if (loaded != null && !loaded.isRecycled) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = sticker.caption.ifBlank { "Sticker" },
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(164.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text("🎨", fontSize = 36.sp)
            }
        }
        if (sticker.caption.isNotBlank()) {
            Text(
                text = sticker.caption,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor.copy(alpha = 0.8f)
            )
        }
    }
}
