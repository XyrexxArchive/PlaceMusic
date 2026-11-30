package com.dapskikir.placemusic.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dapskikir.placemusic.data.lyrics.LyricsData
import com.dapskikir.placemusic.data.lyrics.LyricsRepository
import com.dapskikir.placemusic.data.model.PlaylistInfo
import com.dapskikir.placemusic.data.model.Track
import com.dapskikir.placemusic.data.player.IslandState
import com.dapskikir.placemusic.data.player.PlayerManager
import com.dapskikir.placemusic.data.playlist.PlaylistRepository
import com.dapskikir.placemusic.data.remote.MusicRepository
import com.dapskikir.placemusic.data.settings.PlaceSettings
import com.dapskikir.placemusic.data.settings.SettingsRepository
import com.dapskikir.placemusic.data.settings.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MusicViewModel(
    private val player: PlayerManager,
    private val library: PlaylistRepository,
    private val settingsStore: SettingsRepository,
    private val lyricsRepository: LyricsRepository
) : ViewModel() {

    // ---- home ----------------------------------------------------------------
    private val _homeTracks = MutableStateFlow<List<Track>>(emptyList())
    val homeTracks: StateFlow<List<Track>> = _homeTracks

    private val _homeLoading = MutableStateFlow(true)
    val homeLoading: StateFlow<Boolean> = _homeLoading

    // ---- search ----------------------------------------------------------------
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _searchResults = MutableStateFlow<List<Track>>(emptyList())
    val searchResults: StateFlow<List<Track>> = _searchResults

    private val _suggestions = MutableStateFlow<List<String>>(emptyList())
    val suggestions: StateFlow<List<String>> = _suggestions

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching

    private var searchJob: Job? = null

    // ---- player ----------------------------------------------------------------
    val currentTrack: StateFlow<Track?> = player.currentTrack
    val isPlaying: StateFlow<Boolean> = player.isPlaying
    val positionMs: StateFlow<Long> = player.positionMs
    val durationMs: StateFlow<Long> = player.durationMs
    val isShuffled: StateFlow<Boolean> = player.isShuffled
    val queue: StateFlow<List<Track>> = player.queue

    // ---- lyrics ----------------------------------------------------------------
    private val _lyrics = MutableStateFlow<LyricsData?>(null)
    val lyrics: StateFlow<LyricsData?> = _lyrics

    private val _lyricsLoading = MutableStateFlow(false)
    val lyricsLoading: StateFlow<Boolean> = _lyricsLoading

    // ---- library ----------------------------------------------------------------
    val favorites: StateFlow<List<Track>> = library.favorites
    val history: StateFlow<List<Track>> = library.history
    val playlists: StateFlow<List<PlaylistInfo>> = library.playlists

    // ---- settings ----------------------------------------------------------------
    val settings: StateFlow<PlaceSettings> = settingsStore.settings

    // ---- ui ----------------------------------------------------------------
    private val _playerOpen = MutableStateFlow(false)
    val playerOpen: StateFlow<Boolean> = _playerOpen

    private val _selectedPlaylist = MutableStateFlow<PlaylistInfo?>(null)
    val selectedPlaylist: StateFlow<PlaylistInfo?> = _selectedPlaylist

    init {
        MusicRepository.init()
        player.connect {
            player.onTrackStarted = { track ->
                library.addToHistory(track)
                loadLyrics(track)
            }
        }
        loadHome()
    }

    private fun loadHome() {
        viewModelScope.launch {
            _homeLoading.value = true
            _homeTracks.value = MusicRepository.fetchHomeTracks()
            _homeLoading.value = false
        }
    }

    fun refreshHome() = loadHome()

    // ---- search ----------------------------------------------------------------

    fun onQueryChange(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            _suggestions.value = emptyList()
            _searching.value = false
            return
        }
        searchJob = viewModelScope.launch {
            delay(350) // debounce
            _searching.value = true
            _suggestions.value = MusicRepository.searchSuggestions(query)
            _searchResults.value = MusicRepository.searchTracks(query)
            _searching.value = false
        }
    }

    fun submitSearch(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        viewModelScope.launch {
            _searching.value = true
            _searchResults.value = MusicRepository.searchTracks(query)
            _searching.value = false
        }
    }

    // ---- playback ----------------------------------------------------------------

    fun playTrack(track: Track, fromList: List<Track> = listOf(track)) {
        val index = fromList.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        player.playQueue(fromList, index)
    }

    fun togglePlayPause() = player.togglePlayPause()
    fun next() = player.next()
    fun previous() = player.previous()
    fun seekTo(ms: Long) = player.seekTo(ms)
    fun toggleShuffle() = player.toggleShuffle()

    fun openPlayer() {
        _playerOpen.value = true
        IslandState.setStage(0)
    }

    fun closePlayer() {
        _playerOpen.value = false
    }

    // ---- lyrics ----------------------------------------------------------------

    fun loadLyrics(track: Track) {
        viewModelScope.launch {
            _lyricsLoading.value = true
            _lyrics.value = null
            val dur = durationMs.value.takeIf { it > 0 }
                ?: (track.durationSeconds * 1000L)
            val data = lyricsRepository.fetch(track, dur)
            val effective = data
            _lyrics.value = effective
            _lyricsLoading.value = false
            if (settings.value.translateLyrics && data != null) {
                applyTranslation(data)
            }
        }
    }

    private fun applyTranslation(data: LyricsData) {
        viewModelScope.launch {
            val lines = data.lines.map { it.text }
            val translated = lyricsRepository.translateLines(lines, "id")
            if (translated.size == lines.size) {
                _lyrics.value = data.copy(
                    lines = data.lines.mapIndexed { i, line ->
                        line.copy(text = translated[i].ifBlank { line.text })
                    }
                )
            }
        }
    }

    // ---- library ----------------------------------------------------------------

    fun toggleFavorite(track: Track) = library.toggleFavorite(track)

    fun isFavorite(trackId: String): Boolean = library.isFavorite(trackId)

    fun createPlaylist(name: String) = library.createPlaylist(name)

    fun deletePlaylist(id: String) {
        library.deletePlaylist(id)
        if (_selectedPlaylist.value?.id == id) _selectedPlaylist.value = null
    }

    fun addToPlaylist(playlistId: String, track: Track) = library.addToPlaylist(playlistId, track)

    fun removeFromPlaylist(playlistId: String, trackId: String) =
        library.removeFromPlaylist(playlistId, trackId)

    fun openPlaylist(playlist: PlaylistInfo) {
        _selectedPlaylist.value = playlist
    }

    fun closePlaylist() {
        _selectedPlaylist.value = null
    }

    fun tracksOf(playlist: PlaylistInfo): List<Track> = library.tracksOf(playlist)

    // ---- settings ----------------------------------------------------------------

    fun updateSettings(transform: (PlaceSettings) -> PlaceSettings) =
        settingsStore.update(transform)

    fun setThemeMode(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }

    fun setAccentColor(color: Long) = updateSettings { it.copy(accentColor = color) }

    fun setKaraoke(enabled: Boolean) = updateSettings { it.copy(karaokeLyrics = enabled) }

    fun setLyricsOffset(ms: Int) = updateSettings { it.copy(lyricsOffsetMs = ms) }

    fun setTranslateLyrics(enabled: Boolean) = updateSettings { it.copy(translateLyrics = enabled) }

    fun setLowPower(enabled: Boolean) = updateSettings { it.copy(lowPowerMode = enabled) }

    fun setDynamicIsland(enabled: Boolean) = updateSettings { it.copy(dynamicIsland = enabled) }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    companion object {
        fun factory(
            player: PlayerManager,
            library: PlaylistRepository,
            settings: SettingsRepository,
            lyrics: LyricsRepository
        ) = object : androidx.lifecycle.ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MusicViewModel(player, library, settings, lyrics) as T
            }
        }
    }
}
