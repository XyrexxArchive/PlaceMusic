package com.dapskikir.placemusic.data.model

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val url: String,
    val thumbnailUrl: String,
    val durationSeconds: Long = 0L,
    /** Resolved playable audio stream url, set right before playback. */
    val streamUrl: String? = null
)

data class LyricWord(
    val text: String,
    val startMs: Long,
    val endMs: Long
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
    val endTimeMs: Long? = null,
    val words: List<LyricWord> = emptyList()
)

data class LyricsData(
    val trackId: String,
    val title: String,
    val artist: String,
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val provider: String = "lyra"
)

data class PlaylistInfo(
    val id: String,
    val name: String,
    val trackIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)
