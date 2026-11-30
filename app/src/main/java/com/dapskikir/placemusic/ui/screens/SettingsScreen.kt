package com.dapskikir.placemusic.ui.screens

import android.content.Intent
import android.provider.Settings as AndroidSettings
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dapskikir.placemusic.data.settings.ThemeMode
import com.dapskikir.placemusic.service.DynamicIslandOverlay
import com.dapskikir.placemusic.ui.components.GlassSurface
import com.dapskikir.placemusic.ui.components.SectionHeader
import com.dapskikir.placemusic.ui.components.SettingRow
import com.dapskikir.placemusic.ui.theme.AccentPresets
import com.dapskikir.placemusic.ui.theme.LocalPlaceColors
import com.dapskikir.placemusic.viewmodel.MusicViewModel

@Composable
fun SettingsScreen(
    vm: MusicViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalPlaceColors.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 64.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            SectionHeader("Pengaturan")
            Spacer(modifier = Modifier.height(12.dp))
        }

        // ---- Tema ----
        item {
            SectionHeader("Tema", modifier = Modifier.padding(vertical = 4.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeCard(
                    title = "Midnight Black",
                    subtitle = "Hitam pekat, paling enteng",
                    selected = settings.themeMode == ThemeMode.MIDNIGHT,
                    preview = Color(0xFF000000),
                    onClick = { vm.setThemeMode(ThemeMode.MIDNIGHT) },
                    modifier = Modifier.weight(1f)
                )
                ThemeCard(
                    title = "Liquid Glass",
                    subtitle = "Kaca beku transparan",
                    selected = settings.themeMode == ThemeMode.LIQUID_GLASS,
                    preview = Color(0xFF23272F),
                    onClick = { vm.setThemeMode(ThemeMode.LIQUID_GLASS) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // ---- Warna Aksen ----
        item {
            GlassSurface(cornerRadius = 18) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "Warna Aksen",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccentPresets.take(4).forEach { (name, color) ->
                            AccentSwatch(name, color, settings.accentColor == color) {
                                vm.setAccentColor(color)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccentPresets.drop(4).forEach { (name, color) ->
                            AccentSwatch(name, color, settings.accentColor == color) {
                                vm.setAccentColor(color)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // ---- Lirik ----
        item {
            GlassSurface(cornerRadius = 18) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "Lirik",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    SettingRow(
                        title = "Karaoke Horizontal",
                        subtitle = "Teks putih bergerak per kata mengikuti lagu"
                    ) {
                        Switch(
                            checked = settings.karaokeLyrics,
                            onCheckedChange = { vm.setKaraoke(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                        )
                    }
                    SettingRow(
                        title = "Terjemahan Lirik",
                        subtitle = "Alih bahasa ke Bahasa Indonesia"
                    ) {
                        Switch(
                            checked = settings.translateLyrics,
                            onCheckedChange = { vm.setTranslateLyrics(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                        )
                    }
                    SettingRow(
                        title = "Offset Lirik",
                        subtitle = "${settings.lyricsOffsetMs} ms"
                    ) {
                        Slider(
                            value = settings.lyricsOffsetMs.toFloat(),
                            onValueChange = { vm.setLyricsOffset(it.toInt()) },
                            valueRange = -3000f..3000f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accent,
                                activeTrackColor = colors.accent
                            ),
                            modifier = Modifier.width(160.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // ---- Dynamic Island ----
        item {
            GlassSurface(cornerRadius = 18) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "Dynamic Island",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    SettingRow(
                        title = "Island Melayang",
                        subtitle = "Pil melayang ala iOS di atas semua aplikasi"
                    ) {
                        Switch(
                            checked = settings.dynamicIsland,
                            onCheckedChange = { enabled ->
                                if (enabled && !android.provider.Settings.canDrawOverlays(context)) {
                                    context.startActivity(
                                        Intent(
                                            AndroidSettings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            android.net.Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                } else {
                                    vm.setDynamicIsland(enabled)
                                    if (enabled) DynamicIslandOverlay.show(context) else DynamicIslandOverlay.hide()
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                        )
                    }
                    Text(
                        text = "Ketuk pil buat ganti ukuran: kecil → sedang → besar. Ukuran besar buka pemutar.",
                        color = colors.textTertiary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // ---- Performa ----
        item {
            GlassSurface(cornerRadius = 18) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "Performa",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    SettingRow(
                        title = "Mode Hemat",
                        subtitle = "Matikan efek visual berat, cocok buat HP low spek"
                    ) {
                        Switch(
                            checked = settings.lowPowerMode,
                            onCheckedChange = { vm.setLowPower(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // ---- Tentang ----
        item {
            GlassSurface(cornerRadius = 18) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "Tentang",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AboutLine("Aplikasi", "PlaceMusic")
                    AboutLine("Versi", "1.0.0")
                    AboutLine("Developer", "dapskikir")
                    AboutLine("Backend", "heast-music core (Rust + Kotlin)")
                    AboutLine("UI/UX", "Terinspirasi SimpMusic")
                    AboutLine("Lisensi", "GPL-3.0")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Dibuat dengan Kotlin, Jetpack Compose, Media3, NewPipeExtractor dan Rust.",
                        color = colors.textTertiary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(130.dp))
        }
    }
}

@Composable
private fun ThemeCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    preview: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPlaceColors.current
    GlassSurface(
        modifier = modifier
            .height(120.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        cornerRadius = 18
    ) {
        Column(Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(preview)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                color = if (selected) colors.accent else colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = colors.textTertiary,
                fontSize = 10.sp,
                lineHeight = 13.sp
            )
            if (selected) {
                Text(
                    text = "Aktif",
                    color = colors.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AccentSwatch(
    name: String,
    color: Long,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalPlaceColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(color))
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = name,
            color = if (selected) colors.accent else colors.textTertiary,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun AboutLine(label: String, value: String) {
    val colors = LocalPlaceColors.current
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            text = label,
            color = colors.textTertiary,
            fontSize = 12.sp,
            modifier = Modifier.width(90.dp)
        )
        Text(
            text = value,
            color = colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
