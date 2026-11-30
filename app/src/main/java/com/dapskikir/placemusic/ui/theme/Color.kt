package com.dapskikir.placemusic.ui.theme

import androidx.compose.ui.graphics.Color

/** Preset accent colors (Settings → Warna Aksen). */
val AccentPresets: List<Pair<String, Long>> = listOf(
    "Mint" to 0xFF7DD3A8L,
    "Icy Blue" to 0xFF7CC5FFL,
    "Violet" to 0xFFA78BFAL,
    "Rose" to 0xFFFB7DA8L,
    "Amber" to 0xFFFFC46BL,
    "Lime" to 0xFFBDF477L,
    "Cyan" to 0xFF67E8F9L,
    "Crimson" to 0xFFF87171L
)

object PlacePalette {
    // Midnight (dominant black)
    val MidnightBackground = Color(0xFF000000)
    val MidnightSurface = Color(0xFF0A0A0C)
    val MidnightSurfaceHigh = Color(0xFF141418)
    val MidnightSurfaceVariant = Color(0xFF1B1B21)
    val MidnightOutline = Color(0xFF26262D)

    // Liquid Glass
    val GlassBackgroundTop = Color(0xFF050609)
    val GlassBackgroundBottom = Color(0xFF0B0E14)
    val GlassSurfaceStart = Color(0x2A2C3138)
    val GlassSurfaceEnd = Color(0x1A1E232B)
    val GlassBorder = Color(0x1FFFFFFF)
    val GlassHighlight = Color(0x14FFFFFF)
}
