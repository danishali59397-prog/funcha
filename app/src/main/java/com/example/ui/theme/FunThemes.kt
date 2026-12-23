package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.model.BubbleStyle
import com.example.model.FunThemeId

@Immutable
data class FunChatPalette(
    val id: FunThemeId,
    val colorScheme: ColorScheme,
    val bgTop: Color,
    val bgBottom: Color,
    val orbA: Color,
    val orbB: Color,
    val myBubble: Color,
    val onMyBubble: Color,
    val friendBubble: Color,
    val onFriendBubble: Color,
    val aiBubble: Color,
    val onAiBubble: Color,
    val accentGlow: Color,
    val sparkColor: Color,
    val borderColor: Color
)

val LocalFunPalette = staticCompositionLocalOf { funPaletteFor(FunThemeId.MIDNIGHT_AURORA) }
val LocalBubbleStyle = staticCompositionLocalOf { BubbleStyle.MODERN_PILL }

fun funPaletteFor(themeId: FunThemeId): FunChatPalette = when (themeId) {
    FunThemeId.AMOLED_OBSIDIAN -> FunChatPalette(
        id = themeId,
        colorScheme = darkColorScheme(
            primary = Color(0xFFA855F7),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFF2B144A),
            onPrimaryContainer = Color(0xFFF3E8FF),
            secondary = Color(0xFF10B981),
            onSecondary = Color(0xFF04261B),
            secondaryContainer = Color(0xFF0B2E24),
            onSecondaryContainer = Color(0xFFD1FAE5),
            tertiary = Color(0xFF34D399),
            onTertiary = Color(0xFF022116),
            background = Color(0xFF000000),
            onBackground = Color(0xFFFFFFFF),
            surface = Color(0xFF111111),
            onSurface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFF161616),
            onSurfaceVariant = Color(0xFFB4B4C2),
            outline = Color(0xFF322548)
        ),
        bgTop = Color(0xFF000000),
        bgBottom = Color(0xFF000000),
        orbA = Color(0x28A855F7),
        orbB = Color(0x2410B981),
        myBubble = Color(0xFF6D28D9),
        onMyBubble = Color(0xFFFFFFFF),
        friendBubble = Color(0xFF161616),
        onFriendBubble = Color(0xFFF5F5FA),
        aiBubble = Color(0xFF0A2620),
        onAiBubble = Color(0xFFE6FFF7),
        accentGlow = Color(0xFFA855F7),
        sparkColor = Color(0xFF10B981),
        borderColor = Color(0xFF3B2A5A)
    )

    FunThemeId.MIDNIGHT_AURORA -> FunChatPalette(
        id = themeId,
        colorScheme = darkColorScheme(
            primary = Color(0xFF4FFFB0),
            onPrimary = Color(0xFF0A261B),
            primaryContainer = Color(0xFF174437),
            onPrimaryContainer = Color(0xFFC8FFE6),
            secondary = Color(0xFFFF6B9D),
            onSecondary = Color(0xFF3A071B),
            secondaryContainer = Color(0xFF492241),
            onSecondaryContainer = Color(0xFFFFD9E6),
            tertiary = Color(0xFFFFC857),
            onTertiary = Color(0xFF2B1C00),
            background = Color(0xFF0E1024),
            onBackground = Color(0xFFF1F4FF),
            surface = Color(0xFF161936),
            onSurface = Color(0xFFF1F4FF),
            surfaceVariant = Color(0xFF232852),
            onSurfaceVariant = Color(0xFFB7BEE3),
            outline = Color(0xFF3A4173)
        ),
        bgTop = Color(0xFF0D1027),
        bgBottom = Color(0xFF1A1440),
        orbA = Color(0x334FFFB0),
        orbB = Color(0x38FF6B9D),
        myBubble = Color(0xFF4FFFB0),
        onMyBubble = Color(0xFF0A2118),
        friendBubble = Color(0xFF232854),
        onFriendBubble = Color(0xFFF4F6FF),
        aiBubble = Color(0xFF2D2159),
        onAiBubble = Color(0xFFF8E8FF),
        accentGlow = Color(0xFF4FFFB0),
        sparkColor = Color(0xFFFFC857),
        borderColor = Color(0xFF3C447A)
    )

    FunThemeId.SUNSET_LOFI -> FunChatPalette(
        id = themeId,
        colorScheme = darkColorScheme(
            primary = Color(0xFFFF926B),
            onPrimary = Color(0xFF311005),
            primaryContainer = Color(0xFF5A2A22),
            onPrimaryContainer = Color(0xFFFFE0D3),
            secondary = Color(0xFFFFC86B),
            onSecondary = Color(0xFF341E00),
            secondaryContainer = Color(0xFF4D3422),
            onSecondaryContainer = Color(0xFFFFEBCC),
            tertiary = Color(0xFFD58BFF),
            onTertiary = Color(0xFF280641),
            background = Color(0xFF211329),
            onBackground = Color(0xFFFFF3EE),
            surface = Color(0xFF2D1B37),
            onSurface = Color(0xFFFFF3EE),
            surfaceVariant = Color(0xFF41284E),
            onSurfaceVariant = Color(0xFFE0BFC9),
            outline = Color(0xFF63416E)
        ),
        bgTop = Color(0xFF1D1028),
        bgBottom = Color(0xFF3B1F38),
        orbA = Color(0x3DFF926B),
        orbB = Color(0x33D58BFF),
        myBubble = Color(0xFFFF8561),
        onMyBubble = Color(0xFF290C03),
        friendBubble = Color(0xFF3D254B),
        onFriendBubble = Color(0xFFFFF0EA),
        aiBubble = Color(0xFF4B2859),
        onAiBubble = Color(0xFFFCE6FF),
        accentGlow = Color(0xFFFFB46B),
        sparkColor = Color(0xFFFFD166),
        borderColor = Color(0xFF6D4273)
    )

    FunThemeId.DESI_CHAI -> FunChatPalette(
        id = themeId,
        colorScheme = lightColorScheme(
            primary = Color(0xFFC85A32),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFDCCF),
            onPrimaryContainer = Color(0xFF4A1907),
            secondary = Color(0xFF2B7A67),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFC6F0E4),
            onSecondaryContainer = Color(0xFF0A3329),
            tertiary = Color(0xFFD4921D),
            onTertiary = Color(0xFF2E1B00),
            background = Color(0xFFFFF7EE),
            onBackground = Color(0xFF2F1F18),
            surface = Color(0xFFFFF2E2),
            onSurface = Color(0xFF2F1F18),
            surfaceVariant = Color(0xFFF2DEC6),
            onSurfaceVariant = Color(0xFF6B5041),
            outline = Color(0xFFD5B698)
        ),
        bgTop = Color(0xFFFFF8F0),
        bgBottom = Color(0xFFF9E5CC),
        orbA = Color(0x2EC85A32),
        orbB = Color(0x2E2B7A67),
        myBubble = Color(0xFFC85A32),
        onMyBubble = Color(0xFFFFFFFF),
        friendBubble = Color(0xFFFFFFFF),
        onFriendBubble = Color(0xFF2F1F18),
        aiBubble = Color(0xFFDCF2EA),
        onAiBubble = Color(0xFF0E392E),
        accentGlow = Color(0xFFD4921D),
        sparkColor = Color(0xFFD4921D),
        borderColor = Color(0xFFE2C3A5)
    )

    FunThemeId.CYBER_ARCADE -> FunChatPalette(
        id = themeId,
        colorScheme = darkColorScheme(
            primary = Color(0xFF00E5FF),
            onPrimary = Color(0xFF002026),
            primaryContainer = Color(0xFF003B4A),
            onPrimaryContainer = Color(0xFFBDF7FF),
            secondary = Color(0xFFFF2EC7),
            onSecondary = Color(0xFF2D0020),
            secondaryContainer = Color(0xFF4B0C3C),
            onSecondaryContainer = Color(0xFFFFCEEE),
            tertiary = Color(0xFFCCFF00),
            onTertiary = Color(0xFF1E2900),
            background = Color(0xFF090A14),
            onBackground = Color(0xFFF2FBFF),
            surface = Color(0xFF111326),
            onSurface = Color(0xFFF2FBFF),
            surfaceVariant = Color(0xFF1D2140),
            onSurfaceVariant = Color(0xFFA7B5DC),
            outline = Color(0xFF344075)
        ),
        bgTop = Color(0xFF070812),
        bgBottom = Color(0xFF140D2D),
        orbA = Color(0x3600E5FF),
        orbB = Color(0x30FF2EC7),
        myBubble = Color(0xFF00E5FF),
        onMyBubble = Color(0xFF001C22),
        friendBubble = Color(0xFF1B1F3F),
        onFriendBubble = Color(0xFFEFF9FF),
        aiBubble = Color(0xFF34103B),
        onAiBubble = Color(0xFFFFD8F6),
        accentGlow = Color(0xFFFF2EC7),
        sparkColor = Color(0xFFCCFF00),
        borderColor = Color(0xFF2B6F8A)
    )

    FunThemeId.COTTON_CANDY -> FunChatPalette(
        id = themeId,
        colorScheme = lightColorScheme(
            primary = Color(0xFFEC488B),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFDCEB),
            onPrimaryContainer = Color(0xFF4B0825),
            secondary = Color(0xFF6B5CE7),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE3DFFF),
            onSecondaryContainer = Color(0xFF1F1661),
            tertiary = Color(0xFF24A8C7),
            onTertiary = Color(0xFFFFFFFF),
            background = Color(0xFFFFF5FA),
            onBackground = Color(0xFF2E1D33),
            surface = Color(0xFFFFFAFD),
            onSurface = Color(0xFF2E1D33),
            surfaceVariant = Color(0xFFF4E2F1),
            onSurfaceVariant = Color(0xFF6B4E73),
            outline = Color(0xFFDBBADB)
        ),
        bgTop = Color(0xFFFFF4FA),
        bgBottom = Color(0xFFEEE8FF),
        orbA = Color(0x36FF6FB0),
        orbB = Color(0x306B5CE7),
        myBubble = Color(0xFFEC488B),
        onMyBubble = Color(0xFFFFFFFF),
        friendBubble = Color(0xFFFFFFFF),
        onFriendBubble = Color(0xFF2E1D33),
        aiBubble = Color(0xFFEBE7FF),
        onAiBubble = Color(0xFF281D66),
        accentGlow = Color(0xFF6B5CE7),
        sparkColor = Color(0xFFFFB830),
        borderColor = Color(0xFFE8CBE8)
    )
}

fun bubbleShapeFor(style: BubbleStyle, isMe: Boolean): Shape = when (style) {
    BubbleStyle.MODERN_PILL -> RoundedCornerShape(
        topStart = 22.dp,
        topEnd = 22.dp,
        bottomStart = if (isMe) 22.dp else 6.dp,
        bottomEnd = if (isMe) 6.dp else 22.dp
    )
    BubbleStyle.COMIC_POP -> RoundedCornerShape(
        topStart = 12.dp,
        topEnd = 12.dp,
        bottomStart = if (isMe) 12.dp else 2.dp,
        bottomEnd = if (isMe) 2.dp else 12.dp
    )
    BubbleStyle.SOFT_CLOUD -> RoundedCornerShape(
        topStart = if (isMe) 28.dp else 10.dp,
        topEnd = if (isMe) 10.dp else 28.dp,
        bottomStart = if (isMe) 18.dp else 28.dp,
        bottomEnd = if (isMe) 28.dp else 18.dp
    )
    BubbleStyle.NEON_GLASS -> RoundedCornerShape(18.dp)
    BubbleStyle.FLORAL_CORNER -> RoundedCornerShape(
        topStart = if (isMe) 22.dp else 4.dp,
        topEnd = if (isMe) 4.dp else 22.dp,
        bottomStart = 20.dp,
        bottomEnd = 20.dp
    )
    BubbleStyle.ORGANIC_CLOUD -> RoundedCornerShape(
        topStart = if (isMe) 30.dp else 14.dp,
        topEnd = if (isMe) 16.dp else 30.dp,
        bottomStart = if (isMe) 14.dp else 26.dp,
        bottomEnd = if (isMe) 28.dp else 12.dp
    )
    BubbleStyle.STITCHED_RIBBON -> RoundedCornerShape(16.dp)
    BubbleStyle.SLEEK_GLASSMORPHISM -> RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isMe) 20.dp else 6.dp,
        bottomEnd = if (isMe) 6.dp else 20.dp
    )
    BubbleStyle.NEON_OUTLINE_PILL -> RoundedCornerShape(24.dp)
    BubbleStyle.MATTE_CHARCOAL_GRADIENT -> RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isMe) 18.dp else 5.dp,
        bottomEnd = if (isMe) 5.dp else 18.dp
    )
    BubbleStyle.SOFT_ROUNDED_SHADOW -> RoundedCornerShape(
        topStart = 22.dp,
        topEnd = 22.dp,
        bottomStart = if (isMe) 22.dp else 8.dp,
        bottomEnd = if (isMe) 8.dp else 22.dp
    )
}

fun bubbleGradientFor(
    palette: FunChatPalette,
    isMe: Boolean,
    isAi: Boolean,
    alpha: Float = 1f,
    style: BubbleStyle = BubbleStyle.MODERN_PILL
): Brush {
    val colors = when {
        style == BubbleStyle.SLEEK_GLASSMORPHISM && isMe -> listOf(
            lerp(palette.myBubble, Color.White, 0.14f).copy(alpha = 0.72f * alpha),
            lerp(palette.myBubble, Color.Black, 0.25f).copy(alpha = 0.62f * alpha)
        )
        style == BubbleStyle.SLEEK_GLASSMORPHISM && isAi -> listOf(
            lerp(palette.aiBubble, palette.sparkColor, 0.22f).copy(alpha = 0.70f * alpha),
            Color(0xFF0C1018).copy(alpha = 0.66f * alpha)
        )
        style == BubbleStyle.SLEEK_GLASSMORPHISM -> listOf(
            lerp(palette.friendBubble, Color.White, 0.10f).copy(alpha = 0.66f * alpha),
            lerp(palette.friendBubble, Color.Black, 0.25f).copy(alpha = 0.58f * alpha)
        )
        style == BubbleStyle.NEON_OUTLINE_PILL && isMe -> listOf(
            Color(0xFF171128).copy(alpha = 0.94f * alpha),
            Color(0xFF0D0B14).copy(alpha = 0.96f * alpha)
        )
        style == BubbleStyle.NEON_OUTLINE_PILL && isAi -> listOf(
            Color(0xFF081F1B).copy(alpha = 0.94f * alpha),
            Color(0xFF090D12).copy(alpha = 0.96f * alpha)
        )
        style == BubbleStyle.NEON_OUTLINE_PILL -> listOf(
            Color(0xFF10131C).copy(alpha = 0.94f * alpha),
            Color(0xFF090B10).copy(alpha = 0.96f * alpha)
        )
        style == BubbleStyle.MATTE_CHARCOAL_GRADIENT && isMe -> listOf(
            lerp(Color(0xFF282830), palette.colorScheme.primary, 0.22f).copy(alpha = alpha),
            Color(0xFF141419).copy(alpha = alpha)
        )
        style == BubbleStyle.MATTE_CHARCOAL_GRADIENT && isAi -> listOf(
            lerp(Color(0xFF1D2826), palette.sparkColor, 0.18f).copy(alpha = alpha),
            Color(0xFF101415).copy(alpha = alpha)
        )
        style == BubbleStyle.MATTE_CHARCOAL_GRADIENT -> listOf(
            Color(0xFF202026).copy(alpha = alpha),
            Color(0xFF131317).copy(alpha = alpha)
        )
        palette.id == FunThemeId.AMOLED_OBSIDIAN && isMe -> listOf(
            Color(0xFF7C3AED).copy(alpha = alpha),
            Color(0xFF4C1D95).copy(alpha = alpha)
        )
        palette.id == FunThemeId.AMOLED_OBSIDIAN && isAi -> listOf(
            Color(0xFF0E3A30).copy(alpha = alpha),
            Color(0xFF121220).copy(alpha = alpha)
        )
        palette.id == FunThemeId.AMOLED_OBSIDIAN -> listOf(
            Color(0xFF1C1C22).copy(alpha = alpha),
            Color(0xFF111115).copy(alpha = alpha)
        )
        isMe -> listOf(
            lerp(palette.myBubble, Color.White, if (palette.id.isDark) 0.08f else 0.06f).copy(alpha = alpha),
            lerp(palette.myBubble, Color.Black, if (palette.id.isDark) 0.14f else 0.08f).copy(alpha = alpha)
        )
        isAi -> listOf(
            lerp(palette.aiBubble, palette.sparkColor, 0.12f).copy(alpha = alpha),
            lerp(palette.aiBubble, Color.Black, if (palette.id.isDark) 0.16f else 0.03f).copy(alpha = alpha)
        )
        else -> listOf(
            lerp(palette.friendBubble, Color.White, if (palette.id.isDark) 0.05f else 0.0f).copy(alpha = alpha),
            lerp(palette.friendBubble, Color.Black, if (palette.id.isDark) 0.12f else 0.03f).copy(alpha = alpha)
        )
    }
    return Brush.linearGradient(colors = colors)
}

fun bubbleTextColorFor(
    palette: FunChatPalette,
    style: BubbleStyle,
    isMe: Boolean,
    isAi: Boolean
): Color = when {
    style == BubbleStyle.NEON_OUTLINE_PILL || style == BubbleStyle.MATTE_CHARCOAL_GRADIENT ->
        if (isAi) Color(0xFFE8FFF8) else Color(0xFFF6F7FB)
    isMe -> palette.onMyBubble
    isAi -> palette.onAiBubble
    else -> palette.onFriendBubble
}

fun bubbleBorderFor(
    palette: FunChatPalette,
    style: BubbleStyle,
    isMe: Boolean,
    isAi: Boolean
): BorderStroke? = when (style) {
    BubbleStyle.COMIC_POP -> BorderStroke(
        2.dp,
        if (palette.id.isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF1F1624)
    )
    BubbleStyle.NEON_GLASS -> BorderStroke(
        1.2.dp,
        (if (isAi) palette.sparkColor else palette.accentGlow).copy(alpha = 0.65f)
    )
    BubbleStyle.SLEEK_GLASSMORPHISM -> BorderStroke(
        1.1.dp,
        Color.White.copy(alpha = if (palette.id.isDark) 0.30f else 0.55f)
    )
    BubbleStyle.NEON_OUTLINE_PILL -> BorderStroke(
        1.5.dp,
        when {
            isAi -> palette.sparkColor
            isMe -> palette.colorScheme.primary
            else -> palette.accentGlow.copy(alpha = 0.68f)
        }
    )
    BubbleStyle.MATTE_CHARCOAL_GRADIENT -> BorderStroke(
        0.9.dp,
        if (isAi) palette.sparkColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f)
    )
    BubbleStyle.SOFT_ROUNDED_SHADOW -> BorderStroke(
        0.6.dp,
        if (palette.id.isDark) Color.White.copy(alpha = 0.10f) else palette.borderColor.copy(alpha = 0.45f)
    )
    BubbleStyle.FLORAL_CORNER -> BorderStroke(1.dp, palette.sparkColor.copy(alpha = 0.45f))
    else -> when {
        palette.id == FunThemeId.AMOLED_OBSIDIAN && isAi -> BorderStroke(1.dp, palette.sparkColor.copy(alpha = 0.55f))
        palette.id == FunThemeId.AMOLED_OBSIDIAN && isMe -> BorderStroke(1.dp, palette.accentGlow.copy(alpha = 0.48f))
        palette.id == FunThemeId.AMOLED_OBSIDIAN -> BorderStroke(0.8.dp, palette.accentGlow.copy(alpha = 0.18f))
        isAi -> BorderStroke(1.dp, palette.sparkColor.copy(alpha = 0.5f))
        !palette.id.isDark && !isMe -> BorderStroke(0.8.dp, palette.borderColor.copy(alpha = 0.5f))
        else -> null
    }
}

val avatarGradients: List<List<Color>> = listOf(
    listOf(Color(0xFF7B61FF), Color(0xFFFF6B9D)),
    listOf(Color(0xFF00B4D8), Color(0xFF4FFFB0)),
    listOf(Color(0xFFFF9F1C), Color(0xFFFF5E7E)),
    listOf(Color(0xFFEC488B), Color(0xFF8338EC)),
    listOf(Color(0xFF2EC4B6), Color(0xFF3A86FF)),
    listOf(Color(0xFFFF595E), Color(0xFFFFCA3A))
)

val presetAvatarEmojis: List<String> = listOf(
    "✨", "😎", "🥰", "☕", "🔥", "🎉", "🐼", "🚀", "🎧", "🌸", "👑", "🦋"
)
