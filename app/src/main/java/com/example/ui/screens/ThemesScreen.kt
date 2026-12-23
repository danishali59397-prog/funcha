package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BubbleStyle
import com.example.model.FunThemeId
import com.example.model.WallpaperId
import com.example.ui.canvas.WallpaperMiniPreview
import com.example.ui.theme.bubbleBorderFor
import com.example.ui.theme.bubbleGradientFor
import com.example.ui.theme.bubbleShapeFor
import com.example.ui.theme.bubbleTextColorFor
import com.example.ui.theme.funPaletteFor

@Composable
fun ThemesScreen(
    currentTheme: FunThemeId,
    currentWallpaper: WallpaperId,
    currentBubbleStyle: BubbleStyle,
    onSelectTheme: (FunThemeId) -> Unit,
    onSelectWallpaper: (WallpaperId) -> Unit,
    onSelectBubbleStyle: (BubbleStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("🎨 Themes & Bubbles", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                "Tap any theme or bubble style to preview & apply live.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(FunThemeId.entries) { theme ->
            val preview = funPaletteFor(theme)
            val selected = theme == currentTheme
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) preview.colorScheme.primary else preview.borderColor.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectTheme(theme) }
                    .testTag("theme_card_${theme.name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(preview.bgTop, preview.bgBottom)))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    theme.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = preview.colorScheme.onBackground
                                )
                                Text(
                                    theme.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = preview.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected theme",
                                    tint = preview.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        // Mini live bubble preview with gradient fills & stylish rims
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val inShape = bubbleShapeFor(currentBubbleStyle, isMe = false)
                            val outShape = bubbleShapeFor(currentBubbleStyle, isMe = true)
                            Surface(
                                shape = inShape,
                                color = Color.Transparent,
                                border = bubbleBorderFor(preview, currentBubbleStyle, isMe = false, isAi = false)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(bubbleGradientFor(preview, isMe = false, isAi = false, style = currentBubbleStyle), inShape)
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        "Chai time? ☕",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = bubbleTextColorFor(preview, currentBubbleStyle, isMe = false, isAi = false)
                                    )
                                }
                            }
                            Surface(
                                shape = outShape,
                                color = Color.Transparent,
                                border = bubbleBorderFor(preview, currentBubbleStyle, isMe = true, isAi = false)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(bubbleGradientFor(preview, isMe = true, isAi = false, style = currentBubbleStyle), outShape)
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        "Always ready! 🔥",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = bubbleTextColorFor(preview, currentBubbleStyle, isMe = true, isAi = false)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("🖼️ Illustrated Wallpapers", style = MaterialTheme.typography.titleLarge)
            Text(
                "Hand-crafted offline Canvas scenes drawn behind every chat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(WallpaperId.entries) { wp ->
            val selected = wp == currentWallpaper
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectWallpaper(wp) }
                    .testTag("wallpaper_card_${wp.name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                ) {
                    WallpaperMiniPreview(
                        wallpaperId = wp,
                        modifier = Modifier.fillMaxSize()
                    )
                    val previewPalette = funPaletteFor(currentTheme)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.36f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = wp.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = wp.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected wallpaper",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        // Live mini bubble overlay so user sees contrast directly over wallpaper
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val inShape = bubbleShapeFor(currentBubbleStyle, isMe = false)
                            val outShape = bubbleShapeFor(currentBubbleStyle, isMe = true)
                            Box(
                                modifier = Modifier
                                    .background(bubbleGradientFor(previewPalette, isMe = false, isAi = false, alpha = 0.94f, style = currentBubbleStyle), inShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Salam!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bubbleTextColorFor(previewPalette, currentBubbleStyle, isMe = false, isAi = false)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .background(bubbleGradientFor(previewPalette, isMe = true, isAi = false, alpha = 0.96f, style = currentBubbleStyle), outShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Looks clean ✨",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bubbleTextColorFor(previewPalette, currentBubbleStyle, isMe = true, isAi = false)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("💬 Bubble Shapes", style = MaterialTheme.typography.titleLarge)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BubbleStyle.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { style ->
                            val selected = style == currentBubbleStyle
                            Surface(
                                shape = bubbleShapeFor(style, isMe = true),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f)
                                },
                                contentColor = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.2.dp,
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(bubbleShapeFor(style, isMe = true))
                                    .clickable { onSelectBubbleStyle(style) }
                                    .testTag("bubble_style_${style.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    val badge = when (style) {
                                        BubbleStyle.FLORAL_CORNER -> "🌸"
                                        BubbleStyle.STITCHED_RIBBON -> "✨"
                                        BubbleStyle.ORGANIC_CLOUD -> "☁️"
                                        BubbleStyle.COMIC_POP -> "💥"
                                        BubbleStyle.NEON_GLASS -> "💎"
                                        BubbleStyle.SOFT_CLOUD -> "🫧"
                                        BubbleStyle.SLEEK_GLASSMORPHISM -> "🪟"
                                        BubbleStyle.NEON_OUTLINE_PILL -> "⚡"
                                        BubbleStyle.MATTE_CHARCOAL_GRADIENT -> "🖤"
                                        BubbleStyle.SOFT_ROUNDED_SHADOW -> "🌙"
                                        BubbleStyle.MODERN_PILL -> null
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (badge != null) {
                                            Text(badge, style = MaterialTheme.typography.titleSmall)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                                contentDescription = null,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                                                },
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = style.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f)
                                        }
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
