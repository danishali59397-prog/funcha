package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.ChatPetType
import com.example.model.UserStats
import com.example.ui.theme.LocalFunPalette
import kotlinx.coroutines.launch

/**
 * Rich Friendship Wrapped Card dialog with Daily Streak, Friendship Title,
 * Messages Exchanged, Games Won, and interactive Canvas Mini Chat Pet.
 */
@Composable
fun FriendshipWrappedDialog(
    chatName: String,
    stats: UserStats,
    totalMessages: Int,
    onSelectPet: (ChatPetType) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalFunPalette.current
    val petBounce = remember { Animatable(1f) }
    var tapCount by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val petLevel = (stats.xp / 60).coerceAtLeast(1)

    val idle = rememberInfiniteTransition(label = "pet_idle")
    val floatY by idle.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pet_float"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, palette.sparkColor.copy(alpha = 0.6f)),
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(palette.colorScheme.primaryContainer.copy(alpha = 0.45f), Color.Transparent)
                        )
                    )
                    .padding(20.dp)
            ) {
                Text(
                    text = "FRIENDSHIP WRAPPED",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp),
                    color = palette.sparkColor
                )
                Text(
                    text = chatName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
                Surface(shape = RoundedCornerShape(16.dp), color = palette.sparkColor.copy(alpha = 0.18f)) {
                    Text(
                        text = "🔥 ${stats.streakDays}-Day Streak • ${stats.levelTitle}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.sparkColor,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                // Interactive Canvas Mini Chat Pet
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(palette.colorScheme.primary.copy(alpha = 0.14f))
                        .clickable {
                            tapCount++
                            scope.launch {
                                petBounce.snapTo(1.22f)
                                petBounce.animateTo(1f, tween(340))
                            }
                        }
                        .graphicsLayer {
                            translationY = floatY
                            scaleX = petBounce.value
                            scaleY = petBounce.value
                        }
                ) {
                    MiniChatPetCanvas(petType = stats.chatPet, accentColor = palette.sparkColor)
                }
                Text(
                    text = if (tapCount > 0) "${stats.chatPet.label} Lv.$petLevel is SO happy! ✨" else "Tap ${stats.chatPet.label} (Lv.$petLevel) to pet!",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChatPetType.entries.forEach { pet ->
                        FilterChip(
                            selected = stats.chatPet == pet,
                            onClick = { onSelectPet(pet) },
                            label = { Text("${pet.emoji} ${pet.label.substringBefore(' ')}", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Stat tiles
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WrappedStatBox("Messages", "$totalMessages", Modifier.weight(1f))
                    WrappedStatBox("Games Won", "${stats.gamesWon}", Modifier.weight(1f))
                    WrappedStatBox("XP", "${stats.xp}", Modifier.weight(1f))
                }

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Progress to next badge (${stats.xp}/${stats.nextThreshold} XP)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { stats.progressFraction },
                        color = palette.sparkColor,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                }

                Spacer(Modifier.height(2.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Keep Vibing!")
                }
            }
        }
    }
}

@Composable
private fun WrappedStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Lightweight vector Compose Canvas Mini Chat Pet (Chai Cup / Cat / Little Dragon).
 */
@Composable
private fun MiniChatPetCanvas(petType: ChatPetType, accentColor: Color) {
    Canvas(modifier = Modifier.size(84.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        when (petType) {
            ChatPetType.CHAI_CUP -> {
                // Steam curls
                drawLine(Color.White.copy(alpha = 0.65f), Offset(cx - w * 0.14f, cy - h * 0.2f), Offset(cx - w * 0.10f, cy - h * 0.36f), strokeWidth = 5f)
                drawLine(Color.White.copy(alpha = 0.65f), Offset(cx + w * 0.08f, cy - h * 0.22f), Offset(cx + w * 0.12f, cy - h * 0.38f), strokeWidth = 5f)
                // Cup handle
                drawArc(Color(0xFFD9A066), -90f, 180f, false, Offset(cx + w * 0.18f, cy - h * 0.06f), Size(w * 0.2f, h * 0.26f), style = Stroke(8f))
                // Cup body
                drawRoundRect(Color(0xFFF3D5B5), Offset(cx - w * 0.28f, cy - h * 0.12f), Size(w * 0.56f, h * 0.42f), CornerRadius(18f, 18f))
                // Cute eyes & smile
                drawCircle(Color(0xFF3E2723), radius = 4.5f, center = Offset(cx - w * 0.1f, cy + h * 0.07f))
                drawCircle(Color(0xFF3E2723), radius = 4.5f, center = Offset(cx + w * 0.1f, cy + h * 0.07f))
                drawArc(Color(0xFF3E2723), 10f, 160f, false, Offset(cx - w * 0.08f, cy + h * 0.09f), Size(w * 0.16f, h * 0.1f), style = Stroke(3.5f))
                // Rosy cheeks
                drawCircle(Color(0xFFFF758F).copy(alpha = 0.65f), radius = 5f, center = Offset(cx - w * 0.18f, cy + h * 0.14f))
                drawCircle(Color(0xFFFF758F).copy(alpha = 0.65f), radius = 5f, center = Offset(cx + w * 0.18f, cy + h * 0.14f))
            }
            ChatPetType.CAT -> {
                // Ears
                val leftEar = Path().apply {
                    moveTo(cx - w * 0.26f, cy - h * 0.05f)
                    lineTo(cx - w * 0.22f, cy - h * 0.34f)
                    lineTo(cx - w * 0.05f, cy - h * 0.18f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + w * 0.26f, cy - h * 0.05f)
                    lineTo(cx + w * 0.22f, cy - h * 0.34f)
                    lineTo(cx + w * 0.05f, cy - h * 0.18f)
                    close()
                }
                drawPath(leftEar, Color(0xFFFFD166))
                drawPath(rightEar, Color(0xFFFFD166))
                // Head
                drawCircle(Color(0xFFFFE599), radius = w * 0.30f, center = Offset(cx, cy + h * 0.04f))
                drawCircle(Color(0xFF2B2118), radius = 5f, center = Offset(cx - w * 0.11f, cy + h * 0.01f))
                drawCircle(Color(0xFF2B2118), radius = 5f, center = Offset(cx + w * 0.11f, cy + h * 0.01f))
                drawCircle(Color(0xFFFF758F), radius = 4f, center = Offset(cx, cy + h * 0.1f))
            }
            ChatPetType.DRAGON -> {
                // Tiny flame crest
                drawCircle(accentColor, radius = w * 0.1f, center = Offset(cx, cy - h * 0.28f))
                drawCircle(Color(0xFF4FFFB0), radius = w * 0.28f, center = Offset(cx, cy + h * 0.04f))
                // Horns
                drawLine(Color(0xFFFFB830), Offset(cx - w * 0.16f, cy - h * 0.18f), Offset(cx - w * 0.28f, cy - h * 0.36f), strokeWidth = 6f)
                drawLine(Color(0xFFFFB830), Offset(cx + w * 0.16f, cy - h * 0.18f), Offset(cx + w * 0.28f, cy - h * 0.36f), strokeWidth = 6f)
                // Eyes
                drawCircle(Color(0xFF0A1F1A), radius = 5f, center = Offset(cx - w * 0.11f, cy))
                drawCircle(Color(0xFF0A1F1A), radius = 5f, center = Offset(cx + w * 0.11f, cy))
                // Belly smile
                drawArc(Color(0xFF0A1F1A), 10f, 160f, false, Offset(cx - w * 0.1f, cy + h * 0.08f), Size(w * 0.2f, h * 0.12f), style = Stroke(3.5f))
            }
        }
    }
}
