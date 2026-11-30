package com.dapskikir.placemusic.data.playlist

import android.content.Context
import com.dapskikir.placemusic.data.model.PlaylistInfo
import com.dapskikir.placemusic.data.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local library: favorites, history and user playlists, persisted as JSON
 * (no database dependency — stays light on low-end phones).
 */
class PlaylistRepository(context: Context) {

    private val file = File(context.filesDir, "place_library.json")

    private val _favorites = MutableStateFlow<List<Track>>(emptyList())
    val favorites: StateFlow<List<Track>> = _favorites

    private val _history = MutableStateFlow<List<Track>>(emptyList())
    val history: StateFlow<List<Track>> = _history

    private val _playlists = MutableStateFlow<List<PlaylistInfo>>(emptyList())
    val playlists: StateFlow<List<PlaylistInfo>> = _playlists

    private val tracksById = LinkedHashMap<String, Track>()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        try {
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            val all = root.optJSONArray("tracks") ?: JSONArray()
            for (i in 0 until all.length()) {
                val t = trackFromJson(all.optJSONObject(i) ?: continue)
                tracksById[t.id] = t
            }
            _favorites.value = idList(root, "favorites")
            _history.value = idList(root, "history")
            val pls = root.optJSONArray("playlists") ?: JSONArray()
            val list = mutableListOf<PlaylistInfo>()
            for (i in 0 until pls.length()) {
                val p = pls.optJSONObject(i) ?: continue
                list.add(
                    PlaylistInfo(
                        id = p.optString("id"),
                        name = p.optString("name"),
                        trackIds = stringList(p.optJSONArray("trackIds")),
                        createdAt = p.optLong("createdAt")
                    )
                )
            }
            _playlists.value = list
        } catch (_: Exception) {
        }
    }

    private fun idList(root: JSONObject, key: String): List<Track> {
        val ids = stringList(root.optJSONArray(key))
        return ids.mapNotNull { tracksById[it] }
    }

    private fun stringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i)
            if (s.isNotBlank()) out.add(s)
        }
        return out
    }

    private fun trackFromJson(obj: JSONObject): Track = Track(
        id = obj.optString("id"),
        title = obj.optString("title"),
        artist = obj.optString("artist"),
        url = obj.optString("url"),
        thumbnailUrl = obj.optString("thumbnailUrl"),
        durationSeconds = obj.optLong("durationSeconds")
    )

    private fun trackToJson(t: Track): JSONObject = JSONObject()
        .put("id", t.id)
        .put("title", t.title)
        .put("artist", t.artist)
        .put("url", t.url)
        .put("thumbnailUrl", t.thumbnailUrl)
        .put("durationSeconds", t.durationSeconds)

    @Synchronized
    private fun persist() {
        try {
            val root = JSONObject()
            val all = JSONArray()
            tracksById.values.forEach { all.put(trackToJson(it)) }
            root.put("tracks", all)
            root.put("favorites", JSONArray(_favorites.value.map { it.id }))
            root.put("history", JSONArray(_history.value.map { it.id }))
            val pls = JSONArray()
            _playlists.value.forEach { p ->
                pls.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("name", p.name)
                        .put("trackIds", JSONArray(p.trackIds))
                        .put("createdAt", p.createdAt)
                )
            }
            root.put("playlists", pls)
            file.writeText(root.toString())
        } catch (_: Exception) {
        }
    }

    fun remember(track: Track) {
        tracksById[track.id] = track
        val current = _favorites.value
        if (current.any { it.id == track.id }) return
        _favorites.value = listOf(track) + current
        persist()
    }

    fun isFavorite(trackId: String): Boolean = _favorites.value.any { it.id == trackId }

    fun toggleFavorite(track: Track) {
        tracksById[track.id] = track
        val current = _favorites.value
        _favorites.value = if (current.any { it.id == track.id }) {
            current.filterNot { it.id == track.id }
        } else {
            listOf(track) + current
        }
        persist()
    }

    fun addToHistory(track: Track) {
        tracksById[track.id] = track
        val filtered = _history.value.filterNot { it.id == track.id }
        _history.value = (listOf(track) + filtered).take(50)
        persist()
    }

    fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val playlist = PlaylistInfo(
            id = "pl_${System.currentTimeMillis()}",
            name = trimmed
        )
        _playlists.value = _playlists.value + playlist
        persist()
    }

    fun deletePlaylist(playlistId: String) {
        _playlists.value = _playlists.value.filterNot { it.id == playlistId }
        persist()
    }

    fun addToPlaylist(playlistId: String, track: Track) {
        tracksById[track.id] = track
        _playlists.value = _playlists.value.map { pl ->
            if (pl.id == playlistId && pl.trackIds.none { it == track.id }) {
                pl.copy(trackIds = pl.trackIds + track.id)
            } else pl
        }
        persist()
    }

    fun removeFromPlaylist(playlistId: String, trackId: String) {
        _playlists.value = _playlists.value.map { pl ->
            if (pl.id == playlistId) pl.copy(trackIds = pl.trackIds - trackId) else pl
        }
        persist()
    }

    fun tracksOf(playlist: PlaylistInfo): List<Track> = playlist.trackIds.mapNotNull { tracksById[it] }

    fun tracksById(ids: List<String>): List<Track> = ids.mapNotNull { tracksById[it] }
}
