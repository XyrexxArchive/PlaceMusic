package com.dapskikir.placemusic.data.player

import com.dapskikir.placemusic.data.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Shared playback state bus. The PlayerManager publishes here;
 * the in-app Dynamic Island bar and the system overlay island both observe it.
 */
object IslandState {

    data class Snapshot(
        val track: Track? = null,
        val isPlaying: Boolean = false,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val islandStage: Int = 0
    )

    private val _snapshot = MutableStateFlow(Snapshot())
    val snapshot: StateFlow<Snapshot> = _snapshot

    fun publish(
        track: Track?,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long
    ) {
        _snapshot.value = _snapshot.value.copy(
            track = track,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs
        )
    }

    fun setStage(stage: Int) {
        _snapshot.value = _snapshot.value.copy(islandStage = stage.coerceIn(0, 2))
    }

    fun cycleStage() {
        val next = (_snapshot.value.islandStage + 1) % 3
        setStage(next)
    }
}
