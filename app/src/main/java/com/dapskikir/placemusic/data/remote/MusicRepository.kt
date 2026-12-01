package com.dapskikir.placemusic.data.remote

import com.dapskikir.placemusic.data.model.Track
import com.dapskikir.placemusic.data.native.PlaceNativeCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request as PipeRequest
import org.schabi.newpipe.extractor.downloader.Response as PipeResponse
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.stream.StreamInfo

/**
 * Music backend, ported from the heast-music architecture:
 * - YouTube Music innertube (WEB_REMIX) for search / radio / suggestions
 * - Native place-core fast-parsers with a Kotlin fallback
 * - NewPipeExtractor ("Pipe") for audio stream resolution
 */
object MusicRepository {

    private const val INNERTUBE_HOST = "https://music.youtube.com/youtubei/v1"
    private const val CLIENT_VERSION = "1.20240401.01.00"

    val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    fun init() {
        NewPipe.init(PlaceDownloader())
    }

    private fun innertubeContext(): JSONObject {
        val client = JSONObject()
            .put("clientName", "WEB_REMIX")
            .put("clientVersion", CLIENT_VERSION)
            .put("hl", "id")
            .put("gl", "ID")
        return JSONObject().put("context", JSONObject().put("client", client))
    }

    private fun post(endpoint: String, body: JSONObject): String? {
        return try {
            val req = Request.Builder()
                .url("$INNERTUBE_HOST/$endpoint?prettyPrint=false")
                .header("User-Agent", HttpClientProvider.USER_AGENT)
                .header("Content-Type", "application/json")
                .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            HttpClientProvider.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Searches songs on YouTube Music. */
    suspend fun searchTracks(query: String): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val body = innertubeContext().put("query", query)
        val raw = post("search", body) ?: return@withContext emptyList()

        PlaceNativeCore.parseYtmSearch(raw) ?: parseYtmSearchKotlin(raw)
    }

    private fun parseYtmSearchKotlin(raw: String): List<Track> {
        return try {
            val root = JSONObject(raw)
            val items = mutableListOf<JSONObject>()
            collectByName(root, "musicResponsiveListItemRenderer", items)
            val tracks = mutableListOf<Track>()
            val seen = mutableSetOf<String>()
            for (item in items) {
                val id = findVideoId(item) ?: continue
                if (!seen.add(id)) continue
                val cols = item.optJSONArray("flexColumns") ?: continue
                val title = runsText(cols.optJSONObject(0))
                if (title.isBlank()) continue
                var artist = ""
                for (i in 1 until cols.length()) {
                    val t = runsText(cols.optJSONObject(i))
                    if (t.isNotBlank()) {
                        artist = t
                        break
                    }
                }
                tracks.add(
                    Track(
                        id = id,
                        title = title,
                        artist = artist.ifBlank { "Unknown Artist" },
                        url = "https://www.youtube.com/watch?v=$id",
                        thumbnailUrl = bestThumbnail(item),
                        durationSeconds = findDuration(item)
                    )
                )
            }
            tracks.take(60)
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Fetches YouTube Music Automix / radio queue seeded by the current track. */
    suspend fun fetchAutomix(videoId: String): List<Track> = withContext(Dispatchers.IO) {
        val body = innertubeContext()
            .put("playlistId", "RDAMVM$videoId")
            .put("params", "wgYCCAI%3D")
        val raw = post("next", body) ?: return@withContext emptyList()

        val parsed = PlaceNativeCore.parseAutomix(raw, videoId)
        val tracks = parsed ?: parseAutomixKotlin(raw, videoId)
        PlaceNativeCore.rankRadioTracks(tracks, emptyMap(), emptyList())
    }

    private fun parseAutomixKotlin(raw: String, currentVideoId: String): List<Track> {
        return try {
            val root = JSONObject(raw)
            val items = mutableListOf<JSONObject>()
            collectByName(root, "playlistPanelVideoRenderer", items)
            val tracks = mutableListOf<Track>()
            val seen = mutableSetOf<String>()
            for (item in items) {
                val id = item.optString("videoId").ifBlank { findVideoId(item) ?: "" }
                if (id.isBlank() || id == currentVideoId || !seen.add(id)) continue
                val title = runsText(item.optJSONObject("title"))
                if (title.isBlank()) continue
                tracks.add(
                    Track(
                        id = id,
                        title = title,
                        artist = runsText(item.optJSONObject("longBylineText")).ifBlank { "Unknown Artist" },
                        url = "https://www.youtube.com/watch?v=$id",
                        thumbnailUrl = bestThumbnail(item),
                        durationSeconds = findDuration(item)
                    )
                )
            }
            tracks.take(50)
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Search suggestion strings for the search bar. */
    suspend fun searchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val body = innertubeContext().put("input", query)
        val raw = post("get_search_suggestions", body) ?: return@withContext emptyList()
        try {
            val root = JSONObject(raw)
            val out = mutableListOf<String>()
            val suggestions = mutableListOf<JSONObject>()
            collectByName(root, "searchSuggestionRenderer", suggestions)
            for (s in suggestions) {
                val text = runsText(s.optJSONObject("suggestion"))
                if (text.isNotBlank()) out.add(text)
            }
            out.distinct().take(10)
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Home feed for low-end devices: a handful of curated searches, merged and deduped. */
    suspend fun fetchHomeTracks(): List<Track> = withContext(Dispatchers.IO) {
        val seeds = listOf(
            "trending lagu indonesia",
            "top hits 2026",
            "lagu viral terbaru"
        )
        val merged = mutableListOf<Track>()
        val seen = mutableSetOf<String>()
        for (seed in seeds) {
            if (merged.size >= 30) break
            for (track in searchTracks(seed)) {
                if (seen.add(track.id)) merged.add(track)
                if (merged.size >= 30) break
            }
        }
        merged
    }

    /** Resolves a playable audio stream url via NewPipeExtractor, innertube player fallback. */
    suspend fun fetchStreamUrl(track: Track): String? = withContext(Dispatchers.IO) {
        fetchStreamNewPipe(track.id) ?: fetchStreamInnertube(track.id)
    }

    private fun fetchStreamNewPipe(videoId: String): String? {
        return try {
            val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
            info.audioStreams
                .maxByOrNull { it.averageBitrate }
                ?.content
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchStreamInnertube(videoId: String): String? {
        return try {
            val client = JSONObject()
                .put("clientName", "ANDROID")
                .put("clientVersion", "19.09.37")
                .put("androidSdkVersion", 34)
                .put("hl", "id")
                .put("gl", "ID")
            val body = JSONObject().put("context", JSONObject().put("client", client))
                .put("videoId", videoId)
            val raw = post("player", body) ?: return null
            val root = JSONObject(raw)
            val formats = root.optJSONObject("streamingData")?.optJSONArray("adaptiveFormats")
                ?: return null
            var bestUrl: String? = null
            var bestBitrate = -1L
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val mime = f.optString("mimeType", "")
                if (!mime.startsWith("audio")) continue
                val bitrate = f.optLong("bitrate", 0L)
                val url = f.optString("url", "")
                if (bitrate > bestBitrate && url.isNotBlank()) {
                    bestBitrate = bitrate
                    bestUrl = url
                }
            }
            bestUrl
        } catch (_: Exception) {
            null
        }
    }

    // ---- shared JSON helpers -------------------------------------------------

    private fun findVideoId(item: JSONObject): String? {
        // breadth-first walk for navigationEndpoint.watchEndpoint.videoId
        var found: String? = null
        val queue = ArrayDeque<Any>()
        queue.add(item)
        var visited = 0
        while (found == null && queue.isNotEmpty() && visited < 400) {
            when (val node = queue.removeFirst()) {
                is JSONObject -> {
                    visited++
                    val watch = node.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("watchEndpoint")
                    val vid = watch?.optString("videoId", "")
                    if (!vid.isNullOrBlank()) {
                        found = vid
                    } else {
                        for (key in node.keys()) {
                            val v = node.opt(key)
                            if (v is JSONObject || v is JSONArray) queue.add(v)
                        }
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        val v = node.opt(i)
                        if (v is JSONObject || v is JSONArray) queue.add(v)
                    }
                }
            }
        }
        return found
    }

    private fun runsText(col: JSONObject?): String {
        if (col == null) return ""
        val text = col.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text") ?: return ""
        val runs = text.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text", ""))
        }
        return sb.toString().trim()
    }

    private fun bestThumbnail(item: JSONObject): String {
        val thumbs = mutableListOf<JSONObject>()
        collectByName(item, "thumbnails", thumbs)
        var best = ""
        var bestWidth = -1
        for (container in thumbs) {
            val entries = container.optJSONArray("thumbnails") ?: continue
            for (i in 0 until entries.length()) {
                val th = entries.optJSONObject(i) ?: continue
                val url = th.optString("url", "")
                val width = th.optInt("width", 0)
                if (url.isNotBlank() && width >= bestWidth) {
                    best = url
                    bestWidth = width
                }
            }
        }
        return best
    }

    private fun findDuration(item: JSONObject): Long {
        val durations = mutableListOf<JSONObject>()
        collectByName(item, "durationText", durations)
        collectByName(item, "longDurationText", durations)
        for (d in durations) {
            val text = runsText(d)
            val seconds = parseDuration(text)
            if (seconds > 0) return seconds
        }
        return 0L
    }

    private fun parseDuration(text: String): Long {
        val parts = text.split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            2 -> parts[0] * 60 + parts[1]
            else -> 0L
        }
    }

    private fun <T> collectByName(root: Any, name: String, out: MutableList<T>) {
        when (root) {
            is JSONObject -> {
                for (key in root.keys()) {
                    val v = root.opt(key)
                    if (key == name && v is JSONObject) {
                        @Suppress("UNCHECKED_CAST")
                        out.add(v as T)
                    }
                    if (v != null) collectByName(v, name, out)
                }
            }
            is JSONArray -> {
                for (i in 0 until root.length()) {
                    val v = root.opt(i)
                    if (v != null) collectByName(v, name, out)
                }
            }
        }
    }

    /** NewPipeExtractor downloader backed by OkHttp. */
    private class PlaceDownloader : Downloader() {
        override fun execute(request: PipeRequest): PipeResponse {
            val method = request.httpMethod().uppercase()
            val data = request.dataToSend()
            val builder = okhttp3.Request.Builder().url(request.url())
            when {
                method == "POST" && data != null ->
                    builder.post(data.toRequestBody(JSON_MEDIA_TYPE))
                method == "POST" ->
                    builder.post("".toRequestBody(JSON_MEDIA_TYPE))
                method == "HEAD" -> builder.head()
                else -> builder.get()
            }
            for ((name, values) in request.headers()) {
                for (value in values) builder.header(name, value)
            }
            val ok = HttpClientProvider.client.newCall(builder.build()).execute()
            val body = ok.body?.string() ?: ""
            if (ok.code == 429) {
                throw ReCaptchaException("reCaptcha Challenge requested", ok.request.url.toString())
            }
            return PipeResponse(ok.code, ok.message, ok.headers.toMultimap(), body, ok.request.url.toString())
        }
    }
}
