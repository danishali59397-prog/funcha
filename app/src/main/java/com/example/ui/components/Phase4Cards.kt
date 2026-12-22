package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChecklistState
import com.example.model.DedicationState
import com.example.model.GiftState
import com.example.model.TruthDareCardState

/**
 * Tap-to-open animated Compose Canvas wrapped gift box & voucher coupon card.
 */
@Composable
fun GiftBoxCardContent(
    gift: GiftState,
    fgColor: Color,
    accentColor: Color,
    onOpen: () -> Unit
) {
    val lidProgress = remember(gift.opened) { Animatable(if (gift.opened) 1f else 0f) }
    LaunchedEffect(gift.opened) {
        if (gift.opened) {
            lidProgress.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
        }
    }

    if (!gift.opened) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onOpen() }
                .padding(vertical = 8.dp, horizontal = 6.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .size(width = 112.dp, height = 96.dp)
            ) {
                val boxW = size.width * 0.72f
                val boxH = size.height * 0.52f
                val boxLeft = (size.width - boxW) / 2f
                val boxTop = size.height - boxH - 6f

                // Box base
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFF4D6D), Color(0xFFC9184A))),
                    topLeft = Offset(boxLeft, boxTop),
                    size = Size(boxW, boxH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                // Vertical gold ribbon
                drawRect(
                    color = Color(0xFFFFD166),
                    topLeft = Offset(size.width / 2f - 7f, boxTop),
                    size = Size(14f, boxH)
                )
                // Lid
                val lidShift = lidProgress.value * -28f
                rotate(degrees = lidProgress.value * -18f, pivot = Offset(boxLeft, boxTop)) {
                    drawRoundRect(
                        color = Color(0xFFFF758F),
                        topLeft = Offset(boxLeft - 8f, boxTop - 18f + lidShift),
                        size = Size(boxW + 16f, 22f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRect(
                        color = Color(0xFFFFD166),
                        topLeft = Offset(size.width / 2f - 7f, boxTop - 18f + lidShift),
                        size = Size(14f, 22f)
                    )
                    // Bow loops
                    drawCircle(
                        color = Color(0xFFFFD166),
                        radius = 11f,
                        center = Offset(size.width / 2f - 12f, boxTop - 25f + lidShift)
                    )
                    drawCircle(
                        color = Color(0xFFFFD166),
                        radius = 11f,
                        center = Offset(size.width / 2f + 12f, boxTop - 25f + lidShift)
                    )
                }
            }
            Text(
                text = "🎁 Tap to unwrap your surprise!",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = fgColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Gift box / Fun voucher inside",
                style = MaterialTheme.typography.labelSmall,
                color = fgColor.copy(alpha = 0.78f)
            )
        }
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF2B1230),
            border = BorderStroke(1.5.dp, Color(0xFFFFD166)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🎉 UNWRAPPED",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFFFFD166)
                    )
                    if (gift.voucherCode.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accentColor.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = gift.voucherCode,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = gift.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                if (gift.message.isNotBlank()) {
                    Text(
                        text = gift.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

/**
 * Stylish offline Song / Movie Dedication mini-player card with animated equalizer bars.
 */
@Composable
fun DedicationCardContent(
    dedication: DedicationState,
    fgColor: Color
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val b1 by transition.animateFloat(0.25f, 0.95f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b1")
    val b2 by transition.animateFloat(0.85f, 0.2f, infiniteRepeatable(tween(340), RepeatMode.Reverse), label = "b2")
    val b3 by transition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "b3")
    val b4 by transition.animateFloat(0.75f, 0.35f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "b4")
    val bars = listOf(b1, b2, b3, b4)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF13152B),
        border = BorderStroke(1.dp, Color(0xFF7B61FF).copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF7B61FF), Color(0xFFFF4D6D)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(dedication.moodEmoji, fontSize = 22.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFF4FFFB0), modifier = Modifier.size(13.dp))
                        Text("DEDICATION CARD", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4FFFB0))
                    }
                    Text(
                        text = dedication.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    if (dedication.artist.isNotBlank()) {
                        Text(
                            text = dedication.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.height(26.dp)
                ) {
                    bars.forEach { level ->
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height((6f + level * 20f).dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF4FFFB0))
                        )
                    }
                }
            }
            if (dedication.note.isNotBlank()) {
                Text(
                    text = "\"${dedication.note}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}

/**
 * Shared live checkable checklist inside chat (encrypted & synced across phones).
 */
@Composable
fun ChecklistCardContent(
    checklist: ChecklistState,
    fgColor: Color,
    accentColor: Color,
    onToggleItem: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("☑️ SHARED CHECKLIST", style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.75f))
            Text(
                text = "${checklist.completedCount}/${checklist.items.size}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
        }
        Text(
            text = checklist.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = fgColor
        )
        checklist.items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.14f))
                    .border(1.dp, if (item.checked) accentColor.copy(alpha = 0.55f) else fgColor.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                    .clickable { onToggleItem(item.id) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (item.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                    contentDescription = if (item.checked) "Checked" else "Unchecked",
                    tint = if (item.checked) accentColor else fgColor.copy(alpha = 0.75f),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = fgColor.copy(alpha = if (item.checked) 0.65f else 1f),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Drawn Truth / Dare / Rapid-Fire card bubble.
 */
@Composable
fun TruthDareCardContent(
    card: TruthDareCardState,
    fgColor: Color,
    accentColor: Color
) {
    val (label, badgeColor) = when (card.category) {
        "TRUTH" -> "🤫 TRUTH" to Color(0xFF4CC9F0)
        "DARE" -> "🔥 DARE" to Color(0xFFFF5E7E)
        else -> "⚡ RAPID-FIRE" to Color(0xFFFFC857)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF14182E),
        border = BorderStroke(1.5.dp, badgeColor.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(8.dp), color = badgeColor.copy(alpha = 0.2f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = card.prompt,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
                color = Color.White
            )
        }
    }
}
