package com.example.ui.canvas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.VibeType
import com.example.ui.theme.LocalFunPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ambient atmospheric wallpaper drawn behind screens using the active theme palette.
 */
@Composable
fun Modifier.funChatWallpaper(): Modifier {
    val palette = LocalFunPalette.current
    val isDark = palette.id.isDark
    return this.drawBehind {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.bgTop, palette.bgBottom)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.orbA, Color.Transparent),
                center = Offset(size.width * 0.14f, size.height * 0.16f),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.14f, size.height * 0.16f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.orbB, Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.72f),
                radius = size.width * 0.7f
            ),
            radius = size.width * 0.7f,
            center = Offset(size.width * 0.88f, size.height * 0.72f)
        )
        // Subtle dot grid pattern
        val dotColor = if (isDark) Color.White.copy(alpha = 0.045f) else palette.accentGlow.copy(alpha = 0.08f)
        val step = 52f
        var x = step * 0.5f
        while (x < size.width) {
            var y = step * 0.5f
            while (y < size.height) {
                drawCircle(color = dotColor, radius = 2.2f, center = Offset(x, y))
                y += step
            }
            x += step
        }
    }
}

private data class Particle(
    val xStart: Float,
    val yStart: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val rotSpeed: Float,
    val phase: Float,
    val color: Color,
    val delay: Float
)

/**
 * 60fps full-screen Compose Canvas particle overlay for Vibe Bombs.
 */
@Composable
fun VibeBombOverlay(
    vibeType: VibeType?,
    triggerKey: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (vibeType == null) return
    val progress = remember(triggerKey) { Animatable(0f) }

    val particles = remember(triggerKey, vibeType) {
        val rng = Random(triggerKey * 31 + vibeType.ordinal)
        val colors = when (vibeType) {
            VibeType.HEARTS -> listOf(Color(0xFFFF4D6D), Color(0xFFFF758F), Color(0xFFFFB3C1), Color(0xFFFF2E63))
            VibeType.CONFETTI -> listOf(Color(0xFFFFB830), Color(0xFF4FFFB0), Color(0xFFFF5E7E), Color(0xFF00E5FF), Color(0xFFB388FF))
            VibeType.FIRE -> listOf(Color(0xFFFF4500), Color(0xFFFF7B00), Color(0xFFFFB703), Color(0xFFFFD166))
            VibeType.RAIN -> listOf(Color(0xFF56CCF2), Color(0xFF2F80ED), Color(0xFF9BE7FF), Color(0xFFD9F4FF))
            VibeType.LAUGH -> listOf(Color(0xFFFFD166), Color(0xFFFFE599), Color(0xFF4CC9F0), Color(0xFFFFB703))
            VibeType.CROWN -> listOf(Color(0xFFFFD700), Color(0xFFFFC300), Color(0xFFFFE066), Color(0xFFFF9F1C))
        }
        List(44) { idx ->
            val isRain = vibeType == VibeType.RAIN
            val isFire = vibeType == VibeType.FIRE
            Particle(
                xStart = rng.nextFloat(),
                yStart = when {
                    isRain -> -rng.nextFloat() * 0.4f
                    isFire -> 1.05f + rng.nextFloat() * 0.2f
                    else -> 0.55f + (rng.nextFloat() - 0.5f) * 0.4f
                },
                vx = if (isRain) -0.05f else (rng.nextFloat() - 0.5f) * 0.65f,
                vy = when {
                    isRain -> 1.15f + rng.nextFloat() * 0.5f
                    isFire -> -(0.85f + rng.nextFloat() * 0.6f)
                    else -> -(0.7f + rng.nextFloat() * 0.65f)
                },
                size = if (isRain) 18f + rng.nextFloat() * 14f else 18f + rng.nextFloat() * 20f,
                rotSpeed = (rng.nextFloat() - 0.5f) * 520f,
                phase = idx * 0.7f,
                color = colors[idx % colors.size],
                delay = rng.nextFloat() * 0.22f
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
        )
        onFinished()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tRaw = progress.value
            val flashAlpha = (1f - (tRaw * 4f).coerceAtMost(1f)) * 0.16f
            if (flashAlpha > 0.005f) {
                drawRect(Color(vibeType.accentHex).copy(alpha = flashAlpha))
            }

            particles.forEach { p ->
                val localT = ((tRaw - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
                if (localT <= 0f || localT >= 1f) return@forEach

                val gravity = when (vibeType) {
                    VibeType.RAIN -> 0.4f
                    VibeType.FIRE -> -0.1f
                    else -> 1.15f
                }
                val px = (p.xStart + p.vx * localT + sin((localT * 6f + p.phase).toDouble()).toFloat() * 0.025f) * size.width
                val py = (p.yStart + p.vy * localT + 0.5f * gravity * localT * localT) * size.height
                val alpha = (1f - localT * localT).coerceIn(0f, 1f)
                val c = p.color.copy(alpha = alpha)

                rotate(degrees = p.rotSpeed * localT, pivot = Offset(px, py)) {
                    when (vibeType) {
                        VibeType.HEARTS -> {
                            val s = p.size
                            val path = Path().apply {
                                moveTo(px, py + s * 0.35f)
                                cubicTo(px - s * 0.9f, py - s * 0.25f, px - s * 0.5f, py - s * 0.95f, px, py - s * 0.35f)
                                cubicTo(px + s * 0.5f, py - s * 0.95f, px + s * 0.9f, py - s * 0.25f, px, py + s * 0.35f)
                                close()
                            }
                            drawPath(path, c)
                        }
                        VibeType.RAIN -> {
                            drawLine(
                                color = c,
                                start = Offset(px, py),
                                end = Offset(px - 6f, py + p.size * 1.4f),
                                strokeWidth = 5f
                            )
                        }
                        VibeType.FIRE -> {
                            drawCircle(color = c, radius = p.size * (1f - localT * 0.5f) * 0.55f, center = Offset(px, py))
                        }
                        VibeType.CROWN -> {
                            val s = p.size * 0.7f
                            val path = Path().apply {
                                moveTo(px - s, py + s * 0.5f)
                                lineTo(px - s, py - s * 0.45f)
                                lineTo(px - s * 0.35f, py + s * 0.05f)
                                lineTo(px, py - s * 0.75f)
                                lineTo(px + s * 0.35f, py + s * 0.05f)
                                lineTo(px + s, py - s * 0.45f)
                                lineTo(px + s, py + s * 0.5f)
                                close()
                            }
                            drawPath(path, c)
                        }
                        VibeType.LAUGH -> {
                            drawCircle(color = c, radius = p.size * 0.45f, center = Offset(px, py))
                            drawCircle(color = Color(0xFF4CC9F0).copy(alpha = alpha), radius = p.size * 0.16f, center = Offset(px - p.size * 0.35f, py + p.size * 0.15f))
                            drawCircle(color = Color(0xFF4CC9F0).copy(alpha = alpha), radius = p.size * 0.16f, center = Offset(px + p.size * 0.35f, py + p.size * 0.15f))
                        }
                        VibeType.CONFETTI -> {
                            drawRoundRect(
                                color = c,
                                topLeft = Offset(px - p.size * 0.45f, py - p.size * 0.22f),
                                size = Size(p.size * 0.9f, p.size * 0.44f),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated sound waveform bars rendered inside soundboard message cards.
 */
@Composable
fun AnimatedWaveform(
    isPlaying: Boolean,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    Canvas(modifier = modifier) {
        val barCount = 14
        val gap = size.width / (barCount * 1.9f)
        val barW = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val base = 0.28f + 0.38f * kotlin.math.abs(sin(i * 0.72f))
            val dynamic = if (isPlaying) 0.28f + 0.68f * kotlin.math.abs(sin(phase + i * 0.62f)) else base
            val h = (size.height * dynamic).coerceAtLeast(6f)
            val x = i * (barW + gap)
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = barColor.copy(alpha = if (isPlaying) 0.95f else 0.72f),
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * Subtle decorative sparkle accent burst used on AI badges & match celebrations.
 */
@Composable
fun MiniSparkleBadge(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(cx, cy)
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx + r * 0.18f, cy - r * 0.18f, cx + r, cy)
            quadraticTo(cx + r * 0.18f, cy + r * 0.18f, cx, cy + r)
            quadraticTo(cx - r * 0.18f, cy + r * 0.18f, cx - r, cy)
            quadraticTo(cx - r * 0.18f, cy - r * 0.18f, cx, cy - r)
            close()
        }
        drawPath(path, tint)
    }
}

@Composable
fun WheelPreviewDots(
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(cx, cy) * 0.8f
        colors.forEachIndexed { idx, color ->
            val angle = (idx.toFloat() / colors.size) * 2f * PI.toFloat()
            val px = cx + cos(angle) * r
            val py = cy + sin(angle) * r
            drawCircle(color = color, radius = minOf(cx, cy) * 0.18f, center = Offset(px, py))
        }
    }
}
