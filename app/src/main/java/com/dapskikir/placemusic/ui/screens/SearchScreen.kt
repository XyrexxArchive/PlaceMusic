package com.dapskikir.placemusic.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable
fun SearchScreen(
    vm: MusicViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalPlaceColors.current
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()
    val searching by vm.searching.collectAsStateWithLifecycle()
    val currentTrack by vm.currentTrack.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 64.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            SectionHeader("Search")
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { vm.onQueryChange(it) },
                placeholder = {
                    Text("Cari lagu atau artis...", color = colors.textTertiary, fontSize = 14.sp)
                },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { vm.onQueryChange("") }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Hapus",
                                tint = colors.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.outline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.accent,
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        if (query.isBlank()) {
            item {
                SectionHeader("Coba cari")
                Spacer(modifier = Modifier.height(6.dp))
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    val seeds = listOf(
                        "Taylor Swift", "Tulus", "Coldplay", "Sheila On 7",
                        "Billie Eilish", "Dewa 19", "Juicy Luicy", "Ed Sheeran"
                    )
                    items(seeds.size) { index ->
                        GlassSurface(cornerRadius = 16) {
                            Text(
                                text = seeds[index],
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clickable { vm.submitSearch(seeds[index]) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        } else if (suggestions.isNotEmpty() && results.isEmpty() && searching) {
            items(suggestions.size) { index ->
                Text(
                    text = suggestions[index],
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.submitSearch(suggestions[index]) }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                )
            }
        }
        if (searching && results.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = colors.accent,
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp
                    )
                }
            }
        } else if (query.isNotBlank() && results.isEmpty() && !searching) {
            item { EmptyState("Gak ada hasil buat \"$query\".") }
        } else if (results.isNotEmpty()) {
            item {
                SectionHeader("Hasil")
                Spacer(modifier = Modifier.height(4.dp))
            }
            items(results.size) { index ->
                val track = results[index]
                SongRow(
                    track = track,
                    isCurrent = currentTrack?.id == track.id,
                    isFavorite = favorites.any { it.id == track.id },
                    onClick = { vm.playTrack(track, results) },
                    onToggleFavorite = { vm.toggleFavorite(track) }
                )
            }
        }
        item { Spacer(modifier = Modifier.height(120.dp)) }
    }
}
