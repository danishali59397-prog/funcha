package com.example.ui.canvas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import com.example.model.WallpaperId
import com.example.ui.theme.LocalFunPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

import androidx.compose.ui.draw.drawWithCache

/**
 * Full-screen atmospheric wallpaper supporting Theme Glow AND 4 illustrated Compose Canvas wallpapers.
 * Uses drawWithCache so brushes, paths, and geometry are built once per size/theme change.
 */
@Composable
fun Modifier.funChatIllustratedWallpaper(wallpaperId: WallpaperId): Modifier {
    val palette = LocalFunPalette.current
    return this.drawWithCache {
        val bgTop = palette.bgTop
        val bgBottom = palette.bgBottom
        val orbA = palette.orbA
        val orbB = palette.orbB
        val accent = palette.accentGlow
        val isDark = palette.id.isDark
        onDrawBehind {
            drawIllustratedWallpaperScene(
                wallpaperId = wallpaperId,
                bgTop = bgTop,
                bgBottom = bgBottom,
                orbA = orbA,
                orbB = orbB,
                accent = accent,
                isDark = isDark
            )
        }
    }
}

/**
 * Live mini-preview Canvas for ThemesScreen wallpaper gallery cards.
 */
@Composable
fun WallpaperMiniPreview(
    wallpaperId: WallpaperId,
    modifier: Modifier = Modifier
) {
    val palette = LocalFunPalette.current
    Canvas(modifier = modifier) {
        drawIllustratedWallpaperScene(
            wallpaperId = wallpaperId,
            bgTop = palette.bgTop,
            bgBottom = palette.bgBottom,
            orbA = palette.orbA,
            orbB = palette.orbB,
            accent = palette.accentGlow,
            isDark = palette.id.isDark
        )
    }
}

private fun DrawScope.drawIllustratedWallpaperScene(
    wallpaperId: WallpaperId,
    bgTop: Color,
    bgBottom: Color,
    orbA: Color,
    orbB: Color,
    accent: Color,
    isDark: Boolean
) {
    when (wallpaperId) {
        WallpaperId.THEME_DEFAULT -> {
            drawRect(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(orbA, Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.16f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.14f, size.height * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(orbB, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.72f),
                    radius = size.width * 0.7f
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.88f, size.height * 0.72f)
            )
            val dotColor = if (isDark) Color.White.copy(alpha = 0.045f) else accent.copy(alpha = 0.08f)
            val step = (size.width / 9f).coerceIn(32f, 58f)
            var x = step * 0.5f
            while (x < size.width) {
                var y = step * 0.5f
                while (y < size.height) {
                    drawCircle(dotColor, radius = 2f, center = Offset(x, y))
                    y += step
                }
                x += step
            }
        }

        WallpaperId.MOONLIT_MOUNTAIN -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0A1026), Color(0xFF1A2347), Color(0xFF28204B))))
            // Soft halo behind moon
            val moonCenter = Offset(size.width * 0.76f, size.height * 0.2f)
            val moonR = minOf(size.width, size.height) * 0.095f
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x55FFF2B2), Color.Transparent), moonCenter, moonR * 3.1f),
                radius = moonR * 3.1f,
                center = moonCenter
            )
            // Crescent moon
            drawCircle(Color(0xFFFFF3C4), radius = moonR, center = moonCenter)
            drawCircle(Color(0xFF0F1734), radius = moonR * 0.82f, center = Offset(moonCenter.x + moonR * 0.36f, moonCenter.y - moonR * 0.16f))
            // Twinkling stars
            val rng = Random(107)
            repeat(28) {
                val sx = rng.nextFloat() * size.width
                val sy = rng.nextFloat() * size.height * 0.62f
                val sr = 1.4f + rng.nextFloat() * 2.4f
                drawCircle(Color.White.copy(alpha = 0.35f + rng.nextFloat() * 0.5f), radius = sr, center = Offset(sx, sy))
            }
            // Soft cloud ribbons
            drawRoundRect(
                color = Color(0x28B8C7FF),
                topLeft = Offset(size.width * 0.06f, size.height * 0.28f),
                size = Size(size.width * 0.42f, moonR * 0.55f),
                cornerRadius = CornerRadius(40f, 40f)
            )
            drawRoundRect(
                color = Color(0x22D6B8FF),
                topLeft = Offset(size.width * 0.48f, size.height * 0.4f),
                size = Size(size.width * 0.46f, moonR * 0.5f),
                cornerRadius = CornerRadius(40f, 40f)
            )
            // Back mountain ridge
            val backRidge = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, size.height * 0.72f)
                lineTo(size.width * 0.25f, size.height * 0.56f)
                lineTo(size.width * 0.52f, size.height * 0.69f)
                lineTo(size.width * 0.78f, size.height * 0.54f)
                lineTo(size.width, size.height * 0.68f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(backRidge, Color(0xFF141B38))
            // Front mountain ridge
            val frontRidge = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, size.height * 0.8f)
                lineTo(size.width * 0.18f, size.height * 0.67f)
                lineTo(size.width * 0.42f, size.height * 0.82f)
                lineTo(size.width * 0.68f, size.height * 0.66f)
                lineTo(size.width, size.height * 0.79f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(frontRidge, Color(0xFF0A0E22))
        }

        WallpaperId.FLORAL_BOTANICAL -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF111C1B), Color(0xFF1B1926), Color(0xFF151F1E))))
            val vineColor = Color(0x5575B79E)
            val leafColor = Color(0x4569C2A3)
            val blossomColors = listOf(Color(0x99FFB3C6), Color(0x99E5C1FF), Color(0x99FFE0A3))
            // Top-left vine curve
            val leftVine = Path().apply {
                moveTo(0f, size.height * 0.38f)
                quadraticTo(size.width * 0.16f, size.height * 0.22f, size.width * 0.34f, 0f)
            }
            drawPath(leftVine, vineColor, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
            // Bottom-right vine curve
            val rightVine = Path().apply {
                moveTo(size.width, size.height * 0.62f)
                quadraticTo(size.width * 0.84f, size.height * 0.78f, size.width * 0.66f, size.height)
            }
            drawPath(rightVine, vineColor, style = Stroke(width = 3.2f, cap = StrokeCap.Round))

            // Delicate leaves & pastel flowers framing edges
            val clusterCenters = listOf(
                Offset(size.width * 0.08f, size.height * 0.16f),
                Offset(size.width * 0.22f, size.height * 0.08f),
                Offset(size.width * 0.06f, size.height * 0.30f),
                Offset(size.width * 0.92f, size.height * 0.82f),
                Offset(size.width * 0.78f, size.height * 0.92f),
                Offset(size.width * 0.94f, size.height * 0.68f),
                Offset(size.width * 0.90f, size.height * 0.18f),
                Offset(size.width * 0.10f, size.height * 0.86f)
            )
            clusterCenters.forEachIndexed { idx, c ->
                val r = minOf(size.width, size.height) * 0.025f
                drawOval(
                    color = leafColor,
                    topLeft = Offset(c.x - r * 1.9f, c.y - r * 0.7f),
                    size = Size(r * 2.2f, r * 1.1f)
                )
                drawOval(
                    color = leafColor,
                    topLeft = Offset(c.x - r * 0.3f, c.y - r * 1.8f),
                    size = Size(r * 1.1f, r * 2.1f)
                )
                val petalCol = blossomColors[idx % blossomColors.size]
                for (p in 0 until 5) {
                    val ang = (p * 72.0) * PI / 180.0
                    drawCircle(
                        color = petalCol,
                        radius = r * 0.62f,
                        center = Offset(c.x + cos(ang).toFloat() * r * 0.75f, c.y + sin(ang).toFloat() * r * 0.75f)
                    )
                }
                drawCircle(Color(0xDDFFF3B0), radius = r * 0.34f, center = c)
            }
        }

        WallpaperId.RAINY_NEON -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0A0B18), Color(0xFF1A1033), Color(0xFF0E1D34))))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x36FF2EC7), Color.Transparent),
                    Offset(size.width * 0.25f, size.height * 0.55f),
                    size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.25f, size.height * 0.55f)
            )
            // City skyline silhouettes + glowing windows
            val towers = listOf(0.0f to 0.66f, 0.14f to 0.54f, 0.30f to 0.70f, 0.44f to 0.48f, 0.62f to 0.60f, 0.77f to 0.52f, 0.89f to 0.67f)
            val winRng = Random(33)
            for (i in towers.indices) {
                val xStart = towers[i].first * size.width
                val nextX = if (i < towers.lastIndex) towers[i + 1].first * size.width else size.width
                val topY = towers[i].second * size.height
                drawRect(Color(0xFF0B0E1E), Offset(xStart, topY), Size(nextX - xStart + 2f, size.height - topY))
                var wy = topY + 14f
                while (wy < size.height - 16f) {
                    var wx = xStart + 8f
                    while (wx < nextX - 10f) {
                        if (winRng.nextFloat() > 0.52f) {
                            val winColor = when (winRng.nextInt(3)) {
                                0 -> Color(0x6600E5FF)
                                1 -> Color(0x55FF4DA6)
                                else -> Color(0x55FFE082)
                            }
                            drawRect(winColor, Offset(wx, wy), Size(6f, 9f))
                        }
                        wx += 14f
                    }
                    wy += 18f
                }
            }
            // Faint diagonal rain streaks
            val rainRng = Random(99)
            repeat(36) {
                val rx = rainRng.nextFloat() * size.width
                val ry = rainRng.nextFloat() * size.height
                val len = 18f + rainRng.nextFloat() * 34f
                drawLine(
                    color = Color(0x28A7E8FF),
                    start = Offset(rx, ry),
                    end = Offset(rx - len * 0.25f, ry + len),
                    strokeWidth = 1.6f
                )
            }
        }

        WallpaperId.COZY_CAFE -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF281A17), Color(0xFF36221C), Color(0xFF211618))))
            val doodleInk = Color(0x36FFD4B0)
            val cols = 4
            val rows = 6
            val cellW = size.width / cols
            val cellH = size.height / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val cx = c * cellW + cellW * 0.5f + if (r % 2 == 1) cellW * 0.14f else -cellW * 0.08f
                    val cy = r * cellH + cellH * 0.5f
                    val s = minOf(cellW, cellH) * 0.18f
                    when ((r * 3 + c) % 4) {
                        0 -> {
                            // Chai cup doodle
                            drawRoundRect(doodleInk, Offset(cx - s, cy - s * 0.5f), Size(s * 2f, s * 1.4f), CornerRadius(6f, 6f), style = Stroke(2.2f))
                            drawArc(doodleInk, -90f, 180f, false, Offset(cx + s * 0.7f, cy - s * 0.25f), Size(s * 0.65f, s * 0.85f), style = Stroke(2.2f))
                            drawLine(doodleInk, Offset(cx - s * 0.3f, cy - s * 0.9f), Offset(cx - s * 0.2f, cy - s * 1.35f), strokeWidth = 2f)
                            drawLine(doodleInk, Offset(cx + s * 0.3f, cy - s * 0.9f), Offset(cx + s * 0.4f, cy - s * 1.35f), strokeWidth = 2f)
                        }
                        1 -> {
                            // Heart doodle
                            val hp = Path().apply {
                                moveTo(cx, cy + s * 0.65f)
                                cubicTo(cx - s * 1.1f, cy - s * 0.1f, cx - s * 0.65f, cy - s * 0.95f, cx, cy - s * 0.25f)
                                cubicTo(cx + s * 0.65f, cy - s * 0.95f, cx + s * 1.1f, cy - s * 0.1f, cx, cy + s * 0.65f)
                                close()
                            }
                            drawPath(hp, doodleInk, style = Stroke(2.2f))
                        }
                        2 -> {
                            // Music note doodle
                            drawCircle(doodleInk, radius = s * 0.34f, center = Offset(cx - s * 0.3f, cy + s * 0.45f), style = Stroke(2.2f))
                            drawLine(doodleInk, Offset(cx, cy + s * 0.4f), Offset(cx, cy - s * 0.85f), strokeWidth = 2.2f)
                            drawLine(doodleInk, Offset(cx, cy - s * 0.85f), Offset(cx + s * 0.7f, cy - s * 0.55f), strokeWidth = 2.2f)
                        }
                        else -> {
                            // Sparkle star doodle
                            val sp = Path().apply {
                                moveTo(cx, cy - s)
                                quadraticTo(cx + s * 0.2f, cy - s * 0.2f, cx + s, cy)
                                quadraticTo(cx + s * 0.2f, cy + s * 0.2f, cx, cy + s)
                                quadraticTo(cx - s * 0.2f, cy + s * 0.2f, cx - s, cy)
                                quadraticTo(cx - s * 0.2f, cy - s * 0.2f, cx, cy - s)
                                close()
                            }
                            drawPath(sp, doodleInk, style = Stroke(2f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Quick 60fps mini particle burst triggered when reacting with an emoji on a bubble.
 */
@Composable
fun ReactionBurstOverlay(
    emoji: String?,
    triggerKey: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (emoji == null) return
    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey) {
        val rng = Random(triggerKey * 19)
        List(16) { idx ->
            val ang = (idx.toFloat() / 16f) * 2f * PI.toFloat() + (rng.nextFloat() - 0.5f) * 0.4f
            val spd = 0.18f + rng.nextFloat() * 0.26f
            Triple(cos(ang) * spd, sin(ang) * spd - 0.16f, 9f + rng.nextFloat() * 10f)
        }
    }
    val burstColors = remember(emoji) {
        when (emoji) {
            "❤️" -> listOf(Color(0xFFFF4D6D), Color(0xFFFF85A1), Color(0xFFFFCCD5))
            "😂" -> listOf(Color(0xFFFFD166), Color(0xFF4CC9F0), Color(0xFFFFB703))
            "🔥" -> listOf(Color(0xFFFF4500), Color(0xFFFF9F1C), Color(0xFFFFD166))
            "😮" -> listOf(Color(0xFF72EFDD), Color(0xFFB388FF), Color(0xFFFFD166))
            "😢" -> listOf(Color(0xFF56CCF2), Color(0xFF2F80ED), Color(0xFF9BE7FF))
            else -> listOf(Color(0xFF4FFFB0), Color(0xFFFFC857), Color(0xFF00E5FF))
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 720, easing = LinearEasing))
        onFinished()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = progress.value
            val alpha = (1f - t * t).coerceIn(0f, 1f)
            val cx = size.width * 0.5f
            val cy = size.height * 0.56f
            particles.forEachIndexed { idx, (vx, vy, sz) ->
                val px = cx + vx * size.width * t
                val py = cy + (vy * t + 0.35f * t * t) * size.height * 0.55f
                drawCircle(
                    color = burstColors[idx % burstColors.size].copy(alpha = alpha),
                    radius = sz * (1f - t * 0.45f),
                    center = Offset(px, py)
                )
            }
        }
    }
}
