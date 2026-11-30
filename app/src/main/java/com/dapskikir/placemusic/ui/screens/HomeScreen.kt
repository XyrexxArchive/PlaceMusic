package com.dapskikir.placemusic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dapskikir.placemusic.ui.components.EmptyState
import com.dapskikir.placemusic.ui.components.GlassSurface
import com.dapskikir.placemusic.ui.components.SectionHeader
import com.dapskikir.placemusic.ui.components.SongRow
import com.dapskikir.placemusic.ui.theme.LocalPlaceColors
import com.dapskikir.placemusic.viewmodel.MusicViewModel

/**
 * Beranda — intentionally minimal for low-end phones:
 * a greeting, quick text actions and ONE plain song list. No playlist covers,
 * no hero banners, no blur. Cheap to render, instant to scroll.
 */
@Composable
fun HomeScreen(
    vm: MusicViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalPlaceColors.current
    val homeTracks by vm.homeTracks.collectAsStateWithLifecycle()
    val homeLoading by vm.homeLoading.collectAsStateWithLifecycle()
    val currentTrack by vm.currentTrack.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, end = 16.dp, top = 64.dp, bottom = 8.dp
        ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Text(
                text = "PlaceMusic",
                color = colors.textTertiary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Selamat datang, dengar lagunya \uD83C\uDFA7",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 28.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    QuickActionChip(
                        icon = Icons.Rounded.Shuffle,
                        label = "Acak Semua",
                        onClick = {
                            if (homeTracks.isNotEmpty()) {
                                vm.playTrack(homeTracks.random(), homeTracks)
                                vm.toggleShuffle()
                            }
                        }
                    )
                }
                item {
                    QuickActionChip(
                        icon = Icons.Rounded.Favorite,
                        label = "Favorit (${favorites.size})",
                        onClick = {
                            if (favorites.isNotEmpty()) vm.playTrack(favorites.first(), favorites)
                        }
                    )
                }
                item {
                    QuickActionChip(
                        icon = Icons.Rounded.History,
                        label = "Riwayat",
                        onClick = { vm.openPlaylist(com.dapskikir.placemusic.data.model.PlaylistInfo("history", "Riwayat")) }
                    )
                }
                item {
                    QuickActionChip(
                        icon = Icons.Rounded.Refresh,
                        label = "Segarkan",
                        onClick = { vm.refreshHome() }
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
        item {
            SectionHeader("Lagu Buat Lo")
            Text(
                text = "Satu daftar lagu aja — hemat memori, ngebut di HP kentang.",
                color = colors.textTertiary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        if (homeLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = colors.accent,
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp
                    )
                }
            }
        } else if (homeTracks.isEmpty()) {
            item { EmptyState("Belum ada lagu. Coba segarkan atau cari lagu di tab Search.") }
        } else {
            items(homeTracks.size) { index ->
                val track = homeTracks[index]
                SongRow(
                    track = track,
                    isCurrent = currentTrack?.id == track.id,
                    isFavorite = favorites.any { it.id == track.id },
                    onClick = { vm.playTrack(track, homeTracks) },
                    onToggleFavorite = { vm.toggleFavorite(track) }
                )
            }
        }
        item { Spacer(modifier = Modifier.height(120.dp)) }
    }
}

@Composable
private fun QuickActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val colors = LocalPlaceColors.current
    GlassSurface(cornerRadius = 18) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = colors.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
