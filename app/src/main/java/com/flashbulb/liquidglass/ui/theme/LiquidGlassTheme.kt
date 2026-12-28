package com.flashbulb.liquidglass.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object GlassPalette {
    val Obsidian = Color(0xFF070910)
    val DeepSlate = Color(0xFF0E1320)
    val SurfaceTint = Color(0xFF161C2E)
    val SpecularTop = Color(0x6BFFFFFF)
    val SpecularBottom = Color(0x14FFFFFF)
    val GlassFillTop = Color(0x2EFFFFFF)
    val GlassFillBottom = Color(0x10FFFFFF)
    val GlassFillStrong = Color(0xD9101524)

    val TextPrimary = Color(0xFFF6F8FC)
    val TextSecondary = Color(0xFFA8B3CA)
    val TextMuted = Color(0xFF727E99)

    val AccentGold = Color(0xFFE4B14A)
    val AccentCyan = Color(0xFF38BDF8)
    val AccentViolet = Color(0xFFA855F7)
    val AccentShutter = Color(0xFFEF4B34)
    val AccentRose = Color(0xFFF43F5E)
    val AccentMint = Color(0xFF34D399)
}

private val LiquidDarkColors = darkColorScheme(
    primary = GlassPalette.AccentGold,
    secondary = GlassPalette.AccentCyan,
    tertiary = GlassPalette.AccentViolet,
    background = GlassPalette.Obsidian,
    surface = GlassPalette.DeepSlate,
    onPrimary = GlassPalette.Obsidian,
    onSecondary = GlassPalette.Obsidian,
    onBackground = GlassPalette.TextPrimary,
    onSurface = GlassPalette.TextPrimary
)

@Composable
fun FlashbulbLiquidGlassTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LiquidDarkColors,
        content = content
    )
}
