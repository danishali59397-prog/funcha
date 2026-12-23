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
            // Balanced readability scrim so message text, headers, and timestamps stay crisp
            val scrimAlpha = scrimAlphaFor(wallpaperId, isDark)
            if (scrimAlpha > 0f) {
                drawRect(Color.Black.copy(alpha = scrimAlpha))
            }
        }
    }
}

private fun scrimAlphaFor(wallpaperId: WallpaperId, isDarkTheme: Boolean): Float {
    if (!isDarkTheme && wallpaperId == WallpaperId.THEME_DEFAULT) return 0f
    return when (wallpaperId) {
        WallpaperId.OBSIDIAN_MINIMAL,
        WallpaperId.SOFT_STARLIGHT_BLACK -> 0.18f
        WallpaperId.AURORA_MIST,
        WallpaperId.MIDNIGHT_VELVET,
        WallpaperId.DEEP_OCEAN_GLOW,
        WallpaperId.SMOKED_GLASS_GRADIENT -> 0.30f
        WallpaperId.MIDNIGHT_DOODLE,
        WallpaperId.CYBER_GLASS,
        WallpaperId.MINIMALIST_NEON_GRID -> 0.34f
        WallpaperId.THEME_DEFAULT -> 0.24f
        WallpaperId.MOONLIT_MOUNTAIN,
        WallpaperId.FLORAL_BOTANICAL,
        WallpaperId.RAINY_NEON,
        WallpaperId.COZY_CAFE -> 0.44f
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
        WallpaperId.OBSIDIAN_MINIMAL -> {
            drawRect(Color(0xFF000000))
            // Ultra-faint geometric micro-dot lattice
            val dotColor = Color.White.copy(alpha = 0.055f)
            val step = (size.width / 8f).coerceIn(34f, 64f)
            var x = step * 0.5f
            while (x < size.width) {
                var y = step * 0.5f
                while (y < size.height) {
                    drawCircle(dotColor, radius = 1.6f, center = Offset(x, y))
                    y += step
                }
                x += step
            }
            // Ultra-faint geometric 4-point stars & hairline crosses
            val starRng = Random(404)
            repeat(18) { idx ->
                val sx = starRng.nextFloat() * size.width
                val sy = starRng.nextFloat() * size.height
                val r = (minOf(size.width, size.height) * (0.012f + starRng.nextFloat() * 0.018f)).coerceIn(4f, 18f)
                val col = when (idx % 3) {
                    0 -> Color(0xFFA855F7).copy(alpha = 0.14f)
                    1 -> Color(0xFF10B981).copy(alpha = 0.12f)
                    else -> Color.White.copy(alpha = 0.10f)
                }
                if (idx % 2 == 0) {
                    val star = Path().apply {
                        moveTo(sx, sy - r)
                        quadraticTo(sx + r * 0.16f, sy - r * 0.16f, sx + r, sy)
                        quadraticTo(sx + r * 0.16f, sy + r * 0.16f, sx, sy + r)
                        quadraticTo(sx - r * 0.16f, sy + r * 0.16f, sx - r, sy)
                        quadraticTo(sx - r * 0.16f, sy - r * 0.16f, sx, sy - r)
                        close()
                    }
                    drawPath(star, col)
                } else {
                    drawLine(col, Offset(sx - r * 0.6f, sy), Offset(sx + r * 0.6f, sy), strokeWidth = 1.2f)
                    drawLine(col, Offset(sx, sy - r * 0.6f), Offset(sx, sy + r * 0.6f), strokeWidth = 1.2f)
                }
            }
        }

        WallpaperId.AURORA_MIST -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF030508), Color(0xFF070A12), Color(0xFF040608))))
            // Deep emerald ambient glow top-left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4010B981), Color(0x14059669), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.22f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.18f, size.height * 0.22f)
            )
            // Deep violet ambient glow bottom-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x458B5CF6), Color(0x186D28D9), Color.Transparent),
                    center = Offset(size.width * 0.84f, size.height * 0.72f),
                    radius = size.width * 0.9f
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width * 0.84f, size.height * 0.72f)
            )
            // Soft diagonal aurora veil
            val veil = Path().apply {
                moveTo(0f, size.height * 0.56f)
                cubicTo(
                    size.width * 0.28f, size.height * 0.36f,
                    size.width * 0.68f, size.height * 0.62f,
                    size.width, size.height * 0.34f
                )
                lineTo(size.width, size.height * 0.48f)
                cubicTo(
                    size.width * 0.66f, size.height * 0.78f,
                    size.width * 0.30f, size.height * 0.50f,
                    0f, size.height * 0.70f
                )
                close()
            }
            drawPath(
                path = veil,
                brush = Brush.horizontalGradient(
                    listOf(Color(0x1A10B981), Color(0x228B5CF6), Color(0x1610B981))
                )
            )
            // Whisper-faint stars
            val rng = Random(209)
            repeat(22) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f + rng.nextFloat() * 0.16f),
                    radius = 1.2f + rng.nextFloat() * 1.4f,
                    center = Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height)
                )
            }
        }

        WallpaperId.MIDNIGHT_DOODLE -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF07060C), Color(0xFF0B0914), Color(0xFF06060A))))
            val purpleInk = Color(0xFFA855F7).copy(alpha = 0.13f)
            val emeraldInk = Color(0xFF10B981).copy(alpha = 0.12f)
            val whiteInk = Color.White.copy(alpha = 0.08f)
            val cols = 4
            val rows = 6
            val cellW = size.width / cols
            val cellH = size.height / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val cx = c * cellW + cellW * 0.5f + if (r % 2 == 1) cellW * 0.12f else -cellW * 0.08f
                    val cy = r * cellH + cellH * 0.5f
                    val s = (minOf(cellW, cellH) * 0.17f).coerceIn(6f, 22f)
                    val ink = when ((r + c) % 3) {
                        0 -> purpleInk
                        1 -> emeraldInk
                        else -> whiteInk
                    }
                    when ((r * 3 + c) % 4) {
                        0 -> {
                            // Mini translucent chat bubble icon
                            drawRoundRect(
                                color = ink,
                                topLeft = Offset(cx - s, cy - s * 0.65f),
                                size = Size(s * 2f, s * 1.3f),
                                cornerRadius = CornerRadius(s * 0.5f, s * 0.5f),
                                style = Stroke(width = 1.8f)
                            )
                            val tail = Path().apply {
                                moveTo(cx - s * 0.45f, cy + s * 0.62f)
                                lineTo(cx - s * 0.72f, cy + s * 1.02f)
                                lineTo(cx - s * 0.08f, cy + s * 0.62f)
                            }
                            drawPath(tail, ink, style = Stroke(width = 1.6f, cap = StrokeCap.Round))
                        }
                        1 -> {
                            // 4-point sparkle icon
                            val sp = Path().apply {
                                moveTo(cx, cy - s)
                                quadraticTo(cx + s * 0.2f, cy - s * 0.2f, cx + s, cy)
                                quadraticTo(cx + s * 0.2f, cy + s * 0.2f, cx, cy + s)
                                quadraticTo(cx - s * 0.2f, cy + s * 0.2f, cx - s, cy)
                                quadraticTo(cx - s * 0.2f, cy - s * 0.2f, cx, cy - s)
                                close()
                            }
                            drawPath(sp, ink, style = Stroke(width = 1.6f))
                        }
                        2 -> {
                            // Subtle mini heart
                            val hp = Path().apply {
                                moveTo(cx, cy + s * 0.6f)
                                cubicTo(cx - s, cy - s * 0.1f, cx - s * 0.6f, cy - s * 0.85f, cx, cy - s * 0.2f)
                                cubicTo(cx + s * 0.6f, cy - s * 0.85f, cx + s, cy - s * 0.1f, cx, cy + s * 0.6f)
                                close()
                            }
                            drawPath(hp, ink, style = Stroke(width = 1.6f))
                        }
                        else -> {
                            // Concentric dot constellation
                            drawCircle(ink, radius = s * 0.55f, center = Offset(cx, cy), style = Stroke(width = 1.4f))
                            drawCircle(ink, radius = 2.2f, center = Offset(cx, cy))
                        }
                    }
                }
            }
        }

        WallpaperId.CYBER_GLASS -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0A0D14), Color(0xFF0E1320), Color(0xFF080B11))))
            // Soft neon edge tints along top-left & right-bottom borders
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0x2E00E5FF), Color.Transparent, Color.Transparent, Color(0x2CA855F7))
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x22A855F7), Color.Transparent, Color.Transparent, Color(0x2610B981))
                )
            )
            // Subtle architectural glass grid
            val gridCol = Color(0xFF94A3B8).copy(alpha = 0.055f)
            val step = (size.width / 7f).coerceIn(32f, 70f)
            var gx = step
            while (gx < size.width) {
                drawLine(gridCol, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                gx += step
            }
            var gy = step
            while (gy < size.height) {
                drawLine(gridCol, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                gy += step
            }
            // Sleek diagonal frosted glass sheen
            val sheenA = Path().apply {
                moveTo(size.width * 0.06f, 0f)
                lineTo(size.width * 0.34f, 0f)
                lineTo(size.width * 0.0f, size.height * 0.52f)
                lineTo(0f, size.height * 0.16f)
                close()
            }
            drawPath(
                sheenA,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.06f), Color.Transparent),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.34f, size.height * 0.45f)
                )
            )
            val sheenB = Path().apply {
                moveTo(size.width, size.height * 0.35f)
                lineTo(size.width, size.height * 0.72f)
                lineTo(size.width * 0.42f, size.height)
                lineTo(size.width * 0.18f, size.height)
                close()
            }
            drawPath(
                sheenB,
                Brush.linearGradient(
                    listOf(Color(0xFF34D399).copy(alpha = 0.055f), Color.Transparent),
                    start = Offset(size.width, size.height * 0.4f),
                    end = Offset(size.width * 0.25f, size.height)
                )
            )
        }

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

        WallpaperId.MIDNIGHT_VELVET -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0A050E), Color(0xFF170922), Color(0xFF09040D))))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x467E22CE), Color(0x18581C87), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.18f),
                    radius = size.width * 0.9f
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width * 0.22f, size.height * 0.18f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x36BE185D), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.78f),
                    radius = size.width * 0.8f
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.85f, size.height * 0.78f)
            )
            // Soft silk wave shimmer
            val silk = Path().apply {
                moveTo(0f, size.height * 0.62f)
                cubicTo(size.width * 0.35f, size.height * 0.42f, size.width * 0.65f, size.height * 0.76f, size.width, size.height * 0.50f)
                lineTo(size.width, size.height * 0.60f)
                cubicTo(size.width * 0.65f, size.height * 0.86f, size.width * 0.35f, size.height * 0.52f, 0f, size.height * 0.72f)
                close()
            }
            drawPath(silk, Brush.horizontalGradient(listOf(Color(0x1CE879F9), Color(0x14A855F7), Color(0x1AF472B6))))
        }

        WallpaperId.DEEP_OCEAN_GLOW -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF020710), Color(0xFF041424), Color(0xFF020B16))))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x4206B6D4), Color(0x180284C7), Color.Transparent),
                    center = Offset(size.width * 0.75f, size.height * 0.24f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.75f, size.height * 0.24f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x3614B8A6), Color.Transparent),
                    center = Offset(size.width * 0.16f, size.height * 0.82f),
                    radius = size.width * 0.8f
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.16f, size.height * 0.82f)
            )
            val rng = Random(512)
            repeat(18) {
                val r = 2f + rng.nextFloat() * 6f
                drawCircle(
                    color = Color(0xFF67E8F9).copy(alpha = 0.08f + rng.nextFloat() * 0.10f),
                    radius = r,
                    center = Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height),
                    style = Stroke(width = 1.2f)
                )
            }
        }

        WallpaperId.MINIMALIST_NEON_GRID -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF04040A), Color(0xFF0B0A18), Color(0xFF05060C))))
            val horizonY = size.height * 0.44f
            // Soft neon horizon line & glow
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0x28A855F7), Color(0x2606B6D4), Color.Transparent),
                    startY = horizonY - 80f,
                    endY = horizonY + 80f
                )
            )
            val lineCol = Color(0xFF38BDF8).copy(alpha = 0.13f)
            val vLineCol = Color(0xFFA855F7).copy(alpha = 0.14f)
            val vanishX = size.width * 0.5f
            // Subtle perspective radial rays below horizon
            for (i in -5..5) {
                val endX = vanishX + i * (size.width * 0.24f)
                drawLine(vLineCol, Offset(vanishX, horizonY), Offset(endX, size.height), strokeWidth = 1.1f)
            }
            // Perspective horizontal depth lines
            var stepY = 12f
            var y = horizonY
            while (y < size.height) {
                drawLine(lineCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += stepY
                stepY *= 1.32f
            }
            drawLine(Color(0xFF00E5FF).copy(alpha = 0.28f), Offset(0f, horizonY), Offset(size.width, horizonY), strokeWidth = 1.4f)
        }

        WallpaperId.SOFT_STARLIGHT_BLACK -> {
            drawRect(Color(0xFF030306))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x1E6366F1), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.3f),
                    radius = size.width * 0.9f
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width * 0.5f, size.height * 0.3f)
            )
            val rng = Random(777)
            repeat(34) { idx ->
                val sx = rng.nextFloat() * size.width
                val sy = rng.nextFloat() * size.height
                val isBokeh = idx % 7 == 0
                val r = if (isBokeh) 6f + rng.nextFloat() * 14f else 1.2f + rng.nextFloat() * 2.2f
                val alpha = if (isBokeh) 0.06f + rng.nextFloat() * 0.06f else 0.16f + rng.nextFloat() * 0.32f
                val col = when (idx % 4) {
                    0 -> Color(0xFFC4B5FD).copy(alpha = alpha)
                    1 -> Color(0xFF6EE7B7).copy(alpha = alpha)
                    else -> Color.White.copy(alpha = alpha)
                }
                drawCircle(col, radius = r, center = Offset(sx, sy))
            }
        }

        WallpaperId.SMOKED_GLASS_GRADIENT -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF101218), Color(0xFF1A1E28), Color(0xFF0B0D12))))
            // Soft diagonal frosted light shafts
            val rayA = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width * 0.45f, 0f)
                lineTo(size.width * 0.12f, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                rayA,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.075f), Color.Transparent),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.45f, size.height * 0.8f)
                )
            )
            val rayB = Path().apply {
                moveTo(size.width * 0.65f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height * 0.72f)
                lineTo(size.width * 0.38f, size.height)
                close()
            }
            drawPath(
                rayB,
                Brush.linearGradient(
                    listOf(Color(0xFF94A3B8).copy(alpha = 0.08f), Color.Transparent),
                    start = Offset(size.width, 0f),
                    end = Offset(size.width * 0.38f, size.height)
                )
            )
            // Faint top & bottom edge tint
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.04f), Color.Transparent, Color.Black.copy(alpha = 0.28f))
                )
            )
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
