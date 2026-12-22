package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.example.model.BubbleStyle
import com.example.model.FunThemeId

@Composable
fun FunChatTheme(
    themeId: FunThemeId = FunThemeId.MIDNIGHT_AURORA,
    bubbleStyle: BubbleStyle = BubbleStyle.MODERN_PILL,
    content: @Composable () -> Unit
) {
    val palette = funPaletteFor(themeId)
    CompositionLocalProvider(
        LocalFunPalette provides palette,
        LocalBubbleStyle provides bubbleStyle
    ) {
        MaterialTheme(
            colorScheme = palette.colorScheme,
            typography = Typography,
            content = content
        )
    }
}
