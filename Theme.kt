package com.robloxleak.monitor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object LeakPalette {
    val PureBlack = Color(0xFF000000)
    val SurfaceDark = Color(0xFF141416)
    val SurfaceCard = Color(0xFF1C1C1F)
    val GlassSurface = Color(0xE618181C)
    val GlassBorder = Color(0x26FFFFFF)
    val PillActive = Color(0x33FFFFFF)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9A9AA1)
    val TextMuted = Color(0xFF6B6B73)

    val AddedGreen = Color(0xFF30D158)
    val ModifiedAmber = Color(0xFFFFD60A)
    val RemovedRed = Color(0xFFFF453A)
    val AccentBlue = Color(0xFF4F7CFF)
    val AccentPurple = Color(0xFF7B5CFF)
}

private val DarkScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    background = LeakPalette.PureBlack,
    onBackground = LeakPalette.TextPrimary,
    surface = LeakPalette.SurfaceDark,
    onSurface = LeakPalette.TextPrimary,
    surfaceVariant = LeakPalette.SurfaceCard,
    onSurfaceVariant = LeakPalette.TextSecondary
)

@Composable
fun RobloxLeakTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        content = content
    )
}
