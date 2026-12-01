package com.dapskikir.placemusic.data.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.dapskikir.placemusic.data.model.Track
import com.dapskikir.placemusic.data.remote.MusicRepository
import com.dapskikir.placemusic.service.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Media3 MediaController wrapper. Resolves stream urls lazily and keeps the
 * whole playback surface (queue, position, play state) observable via flows.
 */
class PlayerManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack

    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs

    private val _isShuffled = MutableStateFlow(false)
    val isShuffled: StateFlow<Boolean> = _isShuffled

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    var controller: MediaController? = null
        private set

    private var positionJob: Job? = null
    private val playlistTracks = mutableListOf<Track>()

    fun connect(onReady: () -> Unit = {}) {
        if (controller != null) {
            onReady()
            return
        }
        val executor = androidx.core.content.ContextCompat.getMainExecutor(context)
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            try {
                val ctrl = future.get()
                controller = ctrl
                ctrl.addListener(playerListener)
                onReady()
            } catch (e: Exception) {
                android.util.Log.e("PlayerManager", "MediaController connect failed: ${e.message}")
            }
        }, executor)
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) startPositionTicker() else IslandState.publish(
                _currentTrack.value, false, _positionMs.value, _durationMs.value
            )
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId ?: return
            val track = playlistTracks.firstOrNull { it.id == id }
            if (track != null && track.id != _currentTrack.value?.id) {
                _currentTrack.value = track
                onTrackStarted?.invoke(track)
            }
        }
    }

    /** Called whenever a new track begins, used for history + lyrics prefetch. */
    var onTrackStarted: ((Track) -> Unit)? = null

    private fun startPositionTicker() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (isActive) {
                val ctrl = controller ?: break
                val pos = ctrl.currentPosition.coerceAtLeast(0L)
                val dur = ctrl.duration.coerceAtLeast(0L)
                _positionMs.value = pos
                _durationMs.value = dur
                IslandState.publish(_currentTrack.value, ctrl.isPlaying, pos, dur)
                delay(100L)
            }
        }
    }

    /** Prepares the queue and starts the given track, resolving its stream url. */
    fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        playlistTracks.clear()
        playlistTracks.addAll(tracks)
        _queue.value = tracks
        playAt(startIndex)
    }

    fun playAt(index: Int) {
        val track = playlistTracks.getOrNull(index) ?: return
        _isLoading.value = true
        scope.launch {
            val resolved = resolve(track)
            val mediaItems = playlistTracks.mapIndexed { i, t ->
                if (i == index) {
                    mediaItemFor(t.copy(streamUrl = resolved))
                } else mediaItemFor(t)
            }
            withContext(Dispatchers.Main) {
                val ctrl = controller ?: return@withContext
                ctrl.setMediaItems(mediaItems, index, 0L)
                ctrl.prepare()
                ctrl.play()
            }
            _isLoading.value = false
        }
    }

    fun playSingle(track: Track) {
        playQueue(listOf(track), 0)
    }

    private suspend fun resolve(track: Track): String? {
        return withContext(Dispatchers.IO) {
            track.streamUrl ?: MusicRepository.fetchStreamUrl(track)
        }
    }

    private fun mediaItemFor(track: Track): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setArtworkUri(track.thumbnailUrl.takeIf { it.isNotBlank() }?.let(android.net.Uri::parse))
            .build()
        val builder = MediaItem.Builder()
            .setMediaId(track.id)
            .setMediaMetadata(metadata)
        track.streamUrl?.let { builder.setUri(it) }
        return builder.build()
    }

    fun togglePlayPause() {
        val ctrl = controller ?: return
        if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
        _positionMs.value = positionMs
    }

    fun toggleShuffle() {
        val ctrl = controller ?: return
        val next = !ctrl.shuffleModeEnabled
        ctrl.shuffleModeEnabled = next
        _isShuffled.value = next
    }

    fun release() {
        positionJob?.cancel()
        controller?.release()
        controller = null
    }
}
