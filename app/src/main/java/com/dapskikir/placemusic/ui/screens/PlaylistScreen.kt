package com.dapskikir.placemusic.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dapskikir.placemusic.data.model.PlaylistInfo
import com.dapskikir.placemusic.data.model.Track
import com.dapskikir.placemusic.ui.components.EmptyState
import com.dapskikir.placemusic.ui.components.GlassSurface
import com.dapskikir.placemusic.ui.components.SectionHeader
import com.dapskikir.placemusic.ui.components.SongRow
import com.dapskikir.placemusic.ui.theme.LocalPlaceColors
import com.dapskikir.placemusic.viewmodel.MusicViewModel

/**
 * Playlist — icon rows only (no cover grids) so the screen stays feather-light.
 * Includes Favorit, Riwayat and user-created playlists.
 */
@Composable
fun PlaylistScreen(
    vm: MusicViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalPlaceColors.current
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val selected by vm.selectedPlaylist.collectAsStateWithLifecycle()
    val currentTrack by vm.currentTrack.collectAsStateWithLifecycle()
    val favoritesSet by vm.favorites.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }

    val selectedContent: List<Track>? = when {
        selected == null -> null
        selected!!.id == "fav" -> favorites
        selected!!.id == "history" -> history
        else -> selected?.let { vm.tracksOf(it) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 64.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (selected == null) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader("Playlist", modifier = Modifier.weight(1f))
                    IconButton(onClick = { showCreateDialog = true }) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Buat playlist",
                            tint = colors.accent
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            item {
                PlaylistRow(
                    icon = Icons.Rounded.Favorite,
                    name = "Favorit",
                    count = favorites.size,
                    onClick = { vm.openPlaylist(PlaylistInfo("fav", "Favorit")) }
                )
            }
            item {
                PlaylistRow(
                    icon = Icons.Rounded.History,
                    name = "Riwayat",
                    count = history.size,
                    onClick = { vm.openPlaylist(PlaylistInfo("history", "Riwayat")) }
                )
            }
            if (playlists.isEmpty()) {
                item {
                    EmptyState(
                        "Belum ada playlist buatan lo.\nTekan tombol + buat yang baru.",
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            } else {
                items(playlists.size) { index ->
                    val pl = playlists[index]
                    PlaylistRow(
                        icon = Icons.Rounded.PlaylistPlay,
                        name = pl.name,
                        count = pl.trackIds.size,
                        onClick = { vm.openPlaylist(pl) },
                        onDelete = { vm.deletePlaylist(pl.id) }
                    )
                }
            }
        } else {
            val pl = selected!!
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.closePlaylist() }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            tint = colors.textPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pl.name,
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedContent?.size ?: 0} lagu",
                            color = colors.textTertiary,
                            fontSize = 11.sp
                        )
                    }
                    if (selectedContent?.isNotEmpty() == true) {
                        IconButton(onClick = { vm.playTrack(selectedContent.first(), selectedContent) }) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Putar semua",
                                tint = colors.accent
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            val content = selectedContent ?: emptyList()
            if (content.isEmpty()) {
                item { EmptyState("Playlist ini masih kosong.\nTambahin lagu dari menu lagu di Beranda/Search.") }
            } else {
                items(content.size) { index ->
                    val track = content[index]
                    SongRow(
                        track = track,
                        isCurrent = currentTrack?.id == track.id,
                        isFavorite = favoritesSet.any { it.id == track.id },
                        onClick = { vm.playTrack(track, content) },
                        onToggleFavorite = { vm.toggleFavorite(track) },
                        trailing = {
                            if (pl.id != "fav" && pl.id != "history") {
                                IconButton(onClick = { vm.removeFromPlaylist(pl.id, track.id) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Hapus dari playlist",
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(120.dp)) }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = colors.surfaceHigh,
            title = { Text("Buat Playlist", color = colors.textPrimary, fontSize = 17.sp) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Nama playlist", color = colors.textTertiary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.outline,
                        cursorColor = colors.accent,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.createPlaylist(name)
                        showCreateDialog = false
                    }
                ) { Text("Buat", color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Batal", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun PlaylistRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    name: String,
    count: Int,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val colors = LocalPlaceColors.current
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        cornerRadius = 16
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$count lagu",
                    color = colors.textTertiary,
                    fontSize = 11.sp
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Hapus playlist",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
