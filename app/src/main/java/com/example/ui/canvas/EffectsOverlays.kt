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
            VibeType.FIREWORKS -> listOf(Color(0xFFFFD166), Color(0xFFFF5E7E), Color(0xFF00E5FF), Color(0xFF4FFFB0), Color(0xFFFFFFFF))
            VibeType.CHAI_STEAM -> listOf(Color(0xFFD9A066), Color(0xFFF3D5B5), Color(0xFFFFF3E0), Color(0xFFB07D52))
            VibeType.MONEY_RAIN -> listOf(Color(0xFF4CAF50), Color(0xFF81C784), Color(0xFFFFD54F), Color(0xFF2E7D32))
            VibeType.RAIN -> listOf(Color(0xFF56CCF2), Color(0xFF2F80ED), Color(0xFF9BE7FF), Color(0xFFD9F4FF))
            VibeType.LAUGH -> listOf(Color(0xFFFFD166), Color(0xFFFFE599), Color(0xFF4CC9F0), Color(0xFFFFB703))
            VibeType.CROWN -> listOf(Color(0xFFFFD700), Color(0xFFFFC300), Color(0xFFFFE066), Color(0xFFFF9F1C))
        }
        val isFalling = vibeType == VibeType.RAIN || vibeType == VibeType.MONEY_RAIN
        val isRising = vibeType == VibeType.FIRE || vibeType == VibeType.CHAI_STEAM
        val isBurst = vibeType == VibeType.FIREWORKS
        List(36) { idx ->
            val angle = (idx.toFloat() / 36f) * 2f * PI.toFloat()
            val burstSpeed = 0.25f + rng.nextFloat() * 0.45f
            Particle(
                xStart = if (isBurst) (if (idx % 2 == 0) 0.35f else 0.65f) else rng.nextFloat(),
                yStart = when {
                    isFalling -> -rng.nextFloat() * 0.35f
                    isRising -> 1.02f + rng.nextFloat() * 0.16f
                    isBurst -> if (idx % 2 == 0) 0.32f else 0.44f
                    else -> 0.55f + (rng.nextFloat() - 0.5f) * 0.35f
                },
                vx = when {
                    isBurst -> cos(angle) * burstSpeed
                    isFalling -> (rng.nextFloat() - 0.5f) * 0.14f
                    else -> (rng.nextFloat() - 0.5f) * 0.55f
                },
                vy = when {
                    isBurst -> sin(angle) * burstSpeed
                    isFalling -> 0.95f + rng.nextFloat() * 0.45f
                    isRising -> -(0.70f + rng.nextFloat() * 0.52f)
                    else -> -(0.65f + rng.nextFloat() * 0.60f)
                },
                size = 16f + rng.nextFloat() * 16f,
                rotSpeed = (rng.nextFloat() - 0.5f) * 440f,
                phase = idx * 0.7f,
                color = colors[idx % colors.size],
                delay = if (isBurst) (idx % 2) * 0.18f else rng.nextFloat() * 0.20f
            )
        }
    }
    // Pre-allocated single reusable Path — zero per-frame object allocations on 4GB GPUs
    val reusablePath = remember { Path() }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2400, easing = LinearEasing)
        )
        onFinished()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tRaw = progress.value
            val flashAlpha = (1f - (tRaw * 4f).coerceAtMost(1f)) * 0.14f
            if (flashAlpha > 0.005f) {
                drawRect(Color(vibeType.accentHex).copy(alpha = flashAlpha))
            }

            val gravity = when (vibeType) {
                VibeType.RAIN, VibeType.MONEY_RAIN -> 0.35f
                VibeType.FIRE, VibeType.CHAI_STEAM -> -0.12f
                VibeType.FIREWORKS -> 0.32f
                else -> 1.05f
            }

            particles.forEach { p ->
                val localT = ((tRaw - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
                if (localT <= 0f || localT >= 1f) return@forEach

                val sway = sin((localT * 6f + p.phase).toDouble()).toFloat() * 0.02f
                val px = (p.xStart + p.vx * localT + sway) * size.width
                val py = (p.yStart + p.vy * localT + 0.5f * gravity * localT * localT) * size.height
                val alpha = (1f - localT * localT).coerceIn(0f, 1f)
                val c = p.color.copy(alpha = alpha)

                rotate(degrees = p.rotSpeed * localT, pivot = Offset(px, py)) {
                    when (vibeType) {
                        VibeType.HEARTS -> {
                            val s = p.size
                            reusablePath.reset()
                            reusablePath.moveTo(px, py + s * 0.35f)
                            reusablePath.cubicTo(px - s * 0.9f, py - s * 0.25f, px - s * 0.5f, py - s * 0.95f, px, py - s * 0.35f)
                            reusablePath.cubicTo(px + s * 0.5f, py - s * 0.95f, px + s * 0.9f, py - s * 0.25f, px, py + s * 0.35f)
                            reusablePath.close()
                            drawPath(reusablePath, c)
                        }
                        VibeType.RAIN -> {
                            drawLine(c, Offset(px, py), Offset(px - 6f, py + p.size * 1.4f), strokeWidth = 4.5f)
                        }
                        VibeType.FIRE -> {
                            drawCircle(c, radius = p.size * (1f - localT * 0.45f) * 0.55f, center = Offset(px, py))
                        }
                        VibeType.FIREWORKS -> {
                            drawCircle(c, radius = p.size * (1f - localT * 0.6f) * 0.45f, center = Offset(px, py))
                            drawLine(c.copy(alpha = alpha * 0.55f), Offset(px, py), Offset(px - p.vx * 42f, py - p.vy * 42f), strokeWidth = 3f)
                        }
                        VibeType.CHAI_STEAM -> {
                            drawCircle(c.copy(alpha = alpha * 0.42f), radius = p.size * (0.65f + localT * 0.8f), center = Offset(px, py))
                        }
                        VibeType.MONEY_RAIN -> {
                            drawRoundRect(
                                color = c,
                                topLeft = Offset(px - p.size * 0.72f, py - p.size * 0.36f),
                                size = Size(p.size * 1.44f, p.size * 0.72f),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            drawCircle(Color(0xFFFFF8E1).copy(alpha = alpha * 0.85f), radius = p.size * 0.2f, center = Offset(px, py))
                        }
                        VibeType.CROWN -> {
                            val s = p.size * 0.7f
                            reusablePath.reset()
                            reusablePath.moveTo(px - s, py + s * 0.5f)
                            reusablePath.lineTo(px - s, py - s * 0.45f)
                            reusablePath.lineTo(px - s * 0.35f, py + s * 0.05f)
                            reusablePath.lineTo(px, py - s * 0.75f)
                            reusablePath.lineTo(px + s * 0.35f, py + s * 0.05f)
                            reusablePath.lineTo(px + s, py - s * 0.45f)
                            reusablePath.lineTo(px + s, py + s * 0.5f)
                            reusablePath.close()
                            drawPath(reusablePath, c)
                        }
                        VibeType.LAUGH -> {
                            drawCircle(c, radius = p.size * 0.45f, center = Offset(px, py))
                            drawCircle(Color(0xFF4CC9F0).copy(alpha = alpha), radius = p.size * 0.16f, center = Offset(px - p.size * 0.35f, py + p.size * 0.15f))
                            drawCircle(Color(0xFF4CC9F0).copy(alpha = alpha), radius = p.size * 0.16f, center = Offset(px + p.size * 0.35f, py + p.size * 0.15f))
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
    progress: Float = 0f,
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
        val barCount = 16
        val gap = size.width / (barCount * 2.0f)
        val barW = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val base = 0.28f + 0.38f * kotlin.math.abs(sin(i * 0.72f))
            val dynamic = if (isPlaying) 0.28f + 0.68f * kotlin.math.abs(sin(phase + i * 0.62f)) else base
            val h = (size.height * dynamic).coerceAtLeast(6f)
            val x = i * (barW + gap)
            val y = (size.height - h) / 2f
            val barFraction = (i + 1).toFloat() / barCount.toFloat()
            val alpha = when {
                isPlaying && progress > 0f && barFraction <= progress -> 1.0f
                isPlaying -> 0.50f
                else -> 0.72f
            }
            drawRoundRect(
                color = barColor.copy(alpha = alpha),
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
