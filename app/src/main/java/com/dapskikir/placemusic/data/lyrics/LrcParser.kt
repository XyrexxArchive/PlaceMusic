package com.dapskikir.placemusic.data.lyrics

import com.dapskikir.placemusic.data.model.LyricWord
import com.dapskikir.placemusic.data.model.LyricLine
import org.json.JSONObject

object LrcParser {

    private val LRC_LINE_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.,](\d{1,3}))?\]""")
    private val WORD_TAG_REGEX = Regex("""<(\d{1,2}):(\d{2})(?:[.,](\d{1,3}))?>""")
    private val NETEASE_TEXT_REGEX = Regex(""""text"\s*:\s*"((?:[^"\\]|\\.)*)"""")

    data class RawLine(val timeMs: Long, val text: String)

    /** Parses standard and enhanced (word-by-word) LRC text. */
    fun parse(lrcText: String): List<LyricLine> {
        val raw = mutableListOf<RawLine>()
        for (line in lrcText.lines()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("[ar:") || trimmed.startsWith("[ti:") ||
                trimmed.startsWith("[by:") || trimmed.startsWith("[offset:")
            ) continue
            val matches = LRC_LINE_REGEX.findAll(trimmed).toList()
            if (matches.isEmpty()) continue
            val body = trimmed.substring(matches.last().range.last + 1).trim()
            if (body.isEmpty()) continue
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: continue
                val sec = m.groupValues[2].toLongOrNull() ?: continue
                val frac = (m.groupValues[3] + "00").take(3).toLongOrNull() ?: 0L
                raw.add(RawLine(min * 60_000L + sec * 1000L + frac, body))
            }
        }
        raw.sortBy { it.timeMs }
        return raw.map { buildLine(it) }
    }

    private fun buildLine(raw: RawLine): LyricLine {
        val wordMatches = WORD_TAG_REGEX.findAll(raw.text).toList()
        if (wordMatches.isEmpty()) {
            return LyricLine(raw.timeMs, sanitizeLyricText(raw.text) ?: raw.text)
        }
        // Enhanced LRC: [00:01.00]<00:01.20>Bergema <00:02.40>selamanya ...
        val clean = WORD_TAG_REGEX.replace(raw.text, " ").collapseSpaces()
        val words = mutableListOf<LyricWord>()
        for (i in wordMatches.indices) {
            val m = wordMatches[i]
            val start = toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3])
            val end = if (i + 1 < wordMatches.size) {
                val next = wordMatches[i + 1]
                toMs(next.groupValues[1], next.groupValues[2], next.groupValues[3])
            } else {
                start + 1500L
            }
            val textStart = m.range.last + 1
            val textEnd = if (i + 1 < wordMatches.size) wordMatches[i + 1].range.first else raw.text.length
            val wordText = raw.text.substring(
                textStart.coerceAtMost(raw.text.length),
                textEnd.coerceAtMost(raw.text.length)
            ).trim()
            if (wordText.isNotEmpty()) {
                words.add(LyricWord(wordText, start, end))
            }
        }
        return LyricLine(raw.timeMs, clean, words = words)
    }

    private fun toMs(min: String, sec: String, frac: String): Long {
        val m = min.toLongOrNull() ?: 0L
        val s = sec.toLongOrNull() ?: 0L
        val f = (frac + "00").take(3).toLongOrNull() ?: 0L
        return m * 60_000L + s * 1000L + f
    }

    private fun String.collapseSpaces(): String =
        replace(Regex("\\s+"), " ").trim()

    fun sanitizeLyricText(raw: String): String? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        if (isJunkOrCreditLine(cleaned)) return null
        return cleaned
    }

    fun isJunkOrCreditLine(text: String): Boolean {
        val t = text.trim().lowercase()
        if (t.isEmpty()) return true
        val creditPrefixes = listOf(
            "lyrics provided", "lyrics by", "music by", "written by", "produced by",
            "composer", "songwriter", "provider:", "source:", "lyricist"
        )
        if (creditPrefixes.any { t.startsWith(it) }) return true
        if (t.startsWith("[") && t.endsWith("]") &&
            (t.contains(":") || t.contains("\u2460") || t.contains("\u2461"))
        ) return true
        return false
    }

    /** Removes junk/credit lines and enforces strictly increasing timestamps. */
    fun sanitizeLines(lines: List<LyricLine>): List<LyricLine> {
        val sorted = lines.sortedBy { it.timeMs }
        val out = mutableListOf<LyricLine>()
        for (line in sorted) {
            val cleanText = sanitizeLyricText(line.text) ?: continue
            val time = out.lastOrNull()?.let { maxOf(line.timeMs, it.timeMs + 300L) } ?: line.timeMs
            out.add(line.copy(timeMs = time, text = cleanText))
        }
        return out
    }

    /** NetEase embeds some lines as {"time":..,"text":".."} JSON strings. */
    fun unwrapNetEaseJsonText(raw: String): Pair<Long, String>? {
        return try {
            val obj = JSONObject(raw)
            val time = obj.optLong("time", -1L)
            val text = NETEASE_TEXT_REGEX.find(raw)?.groupValues?.get(1)
                ?: obj.optString("text", "")
            if (time >= 0 && text.isNotBlank()) {
                val unescaped = text
                    .replace("\\n", " ")
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                time to unescaped
            } else null
        } catch (_: Exception) {
            null
        }
    }
}
