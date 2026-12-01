package com.dapskikir.placemusic.data.lyrics

import com.dapskikir.placemusic.data.model.Track
import com.dapskikir.placemusic.data.model.LyricLine
import com.dapskikir.placemusic.data.model.LyricsData
import com.dapskikir.placemusic.data.native.PlaceNativeCore
import com.dapskikir.placemusic.data.remote.HttpClientProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Lyrics fetch pipeline, ported from the heast-music backend:
 * 1. Lyra-style aggregated multi-provider payload via native place-core parser.
 * 2. LRCLIB public API (synced + plain lyrics, FOSS).
 * 3. Plain-text fallback.
 */
class LyricsRepository {

    /** Fetches lyrics for a track, trying every provider in order. */
    suspend fun fetch(track: Track, durationMs: Long): LyricsData? = withContext(Dispatchers.IO) {
        fetchLyra(track, durationMs)
            ?: fetchLrcLib(track, durationMs)
    }

    private fun fetchLyra(track: Track, durationMs: Long): LyricsData? {
        val raw = lyraRequest(track) ?: return null
        return PlaceNativeCore.parseLyra(raw, durationMs, track.id, track.title, track.artist)
    }

    private fun lyraRequest(track: Track): String? {
        return try {
            val client = HttpClientProvider.client
            val title = PlaceNativeCore.sanitizeTitle(track.title)
            val url = "https://lyricsapi.moe/api/lyrics?" +
                "title=${java.net.URLEncoder.encode(title, "UTF-8")}" +
                "&artist=${java.net.URLEncoder.encode(track.artist, "UTF-8")}" +
                "&duration=${track.durationSeconds}" +
                "&videoId=${track.id}"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", HttpClientProvider.USER_AGENT)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchLrcLib(track: Track, durationMs: Long): LyricsData? {
        return try {
            val client = HttpClientProvider.client
            val title = PlaceNativeCore.sanitizeTitle(track.title)
            val url = "https://lrclib.net/api/get?" +
                "artist_name=${java.net.URLEncoder.encode(track.artist, "UTF-8")}" +
                "&track_name=${java.net.URLEncoder.encode(title, "UTF-8")}" +
                "&duration=${track.durationSeconds}"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", HttpClientProvider.USER_AGENT)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                parseLrcLib(body, track, durationMs)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseLrcLib(body: String, track: Track, durationMs: Long): LyricsData? {
        return try {
            val root = org.json.JSONObject(body)
            val synced = root.optString("syncedLyrics", "")
            val plain = root.optString("plainLyrics", "")
            if (synced.isNotBlank()) {
                val lines = LrcParser.parse(synced).let { LrcParser.sanitizeLines(it) }
                if (lines.isNotEmpty()) {
                    return LyricsData(
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        lines = lines,
                        isSynced = true,
                        provider = "lrclib"
                    )
                }
            }
            if (plain.isNotBlank()) {
                val lines = plain.lines()
                    .mapNotNull { LrcParser.sanitizeLyricText(it) }
                    .map { LyricLine(0L, it) }
                if (lines.isNotEmpty()) {
                    return LyricsData(
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        lines = lines,
                        isSynced = false,
                        provider = "lrclib"
                    )
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val DEEPL_USER_AGENT =
            "DeepL/26.41.0 (com.deepl.mobiletranslator; build:264100; Android 14)"
        const val DEEPL_ENDPOINT = "https://oneshot.fal.free.deepl.com/v1/translate"
    }

    /** Translates lyric lines via the DeepL payload builder from the native core. */
    suspend fun translateLines(lines: List<String>, targetLang: String): List<String> =
        withContext(Dispatchers.IO) {
            try {
                val client = HttpClientProvider.client
                val payload = PlaceNativeCore.buildDeepLRequestPayload(lines, targetLang)
                val req = Request.Builder()
                    .url(DEEPL_ENDPOINT)
                    .header("User-Agent", DEEPL_USER_AGENT)
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val body = resp.body?.string() ?: return@use emptyList()
                    PlaceNativeCore.parseDeepLResponseTranslations(body)
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
}
