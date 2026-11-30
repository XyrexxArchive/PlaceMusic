package com.dapskikir.placemusic.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode(val key: String) {
    MIDNIGHT("midnight"),
    LIQUID_GLASS("liquid_glass");

    companion object {
        fun from(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: MIDNIGHT
    }
}

data class PlaceSettings(
    val themeMode: ThemeMode = ThemeMode.MIDNIGHT,
    val accentColor: Long = 0xFF7DD3A8L,
    val karaokeLyrics: Boolean = true,
    val lyricsOffsetMs: Int = 0,
    val translateLyrics: Boolean = false,
    val dynamicIsland: Boolean = false,
    val lowPowerMode: Boolean = false
)

/** Lightweight SharedPreferences-backed settings store. */
class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("place_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<PlaceSettings> = _settings

    private fun load(): PlaceSettings {
        return PlaceSettings(
            themeMode = ThemeMode.from(prefs.getString("theme_mode", null)),
            accentColor = prefs.getLong("accent_color", 0xFF7DD3A8L),
            karaokeLyrics = prefs.getBoolean("karaoke_lyrics", true),
            lyricsOffsetMs = prefs.getInt("lyrics_offset_ms", 0),
            translateLyrics = prefs.getBoolean("translate_lyrics", false),
            dynamicIsland = prefs.getBoolean("dynamic_island", false),
            lowPowerMode = prefs.getBoolean("low_power_mode", false)
        )
    }

    fun update(transform: (PlaceSettings) -> PlaceSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString("theme_mode", next.themeMode.key)
            .putLong("accent_color", next.accentColor)
            .putBoolean("karaoke_lyrics", next.karaokeLyrics)
            .putInt("lyrics_offset_ms", next.lyricsOffsetMs)
            .putBoolean("translate_lyrics", next.translateLyrics)
            .putBoolean("dynamic_island", next.dynamicIsland)
            .putBoolean("low_power_mode", next.lowPowerMode)
            .apply()
    }
}
