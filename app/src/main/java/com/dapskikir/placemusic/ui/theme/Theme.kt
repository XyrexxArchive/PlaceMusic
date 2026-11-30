package com.dapskikir.placemusic.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.dapskikir.placemusic.data.settings.PlaceSettings
import com.dapskikir.placemusic.data.settings.ThemeMode

@Immutable
data class PlaceColors(
    val isGlass: Boolean,
    val accent: Color,
    val background: Color,
    val backgroundGradientTop: Color,
    val backgroundGradientBottom: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceVariant: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val lyricActive: Color,
    val lyricInactive: Color,
    val glassBorder: Color
)

fun buildPlaceColors(settings: PlaceSettings): PlaceColors {
    val accent = Color(settings.accentColor)
    return when (settings.themeMode) {
        ThemeMode.MIDNIGHT -> PlaceColors(
            isGlass = false,
            accent = accent,
            background = PlacePalette.MidnightBackground,
            backgroundGradientTop = PlacePalette.MidnightBackground,
            backgroundGradientBottom = PlacePalette.MidnightSurface,
            surface = PlacePalette.MidnightSurface,
            surfaceHigh = PlacePalette.MidnightSurfaceHigh,
            surfaceVariant = PlacePalette.MidnightSurfaceVariant,
            outline = PlacePalette.MidnightOutline,
            textPrimary = Color(0xFFF2F2F5),
            textSecondary = Color(0xFFA0A0AA),
            textTertiary = Color(0xFF62626E),
            lyricActive = Color.White,
            lyricInactive = Color(0xFF5A5A64),
            glassBorder = Color.Transparent
        )
        ThemeMode.LIQUID_GLASS -> PlaceColors(
            isGlass = true,
            accent = accent,
            background = PlacePalette.GlassBackgroundTop,
            backgroundGradientTop = PlacePalette.GlassBackgroundTop,
            backgroundGradientBottom = PlacePalette.GlassBackgroundBottom,
            surface = Color(0xCC14161B),
            surfaceHigh = Color(0xB51C1F27),
            surfaceVariant = Color(0x99292D36),
            outline = Color(0x33FFFFFF),
            textPrimary = Color(0xFFF4F6FA),
            textSecondary = Color(0xFFA6ADBA),
            textTertiary = Color(0xFF686F7D),
            lyricActive = Color.White,
            lyricInactive = Color(0x77D9DEE8),
            glassBorder = PlacePalette.GlassBorder
        )
    }
}

val LocalPlaceColors = staticCompositionLocalOf { buildPlaceColors(PlaceSettings()) }

@Composable
fun PlaceTheme(
    settings: PlaceSettings,
    content: @Composable () -> Unit
) {
    val placeColors = buildPlaceColors(settings)
    val scheme = darkColorScheme(
        primary = placeColors.accent,
        onPrimary = Color(0xFF0B0B0D),
        background = placeColors.background,
        onBackground = placeColors.textPrimary,
        surface = placeColors.surface,
        onSurface = placeColors.textPrimary,
        surfaceVariant = placeColors.surfaceVariant,
        onSurfaceVariant = placeColors.textSecondary,
        outline = placeColors.outline,
        secondary = placeColors.accent.copy(alpha = 0.85f),
        tertiary = placeColors.accent.copy(alpha = 0.7f)
    )
    CompositionLocalProvider(LocalPlaceColors provides placeColors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
