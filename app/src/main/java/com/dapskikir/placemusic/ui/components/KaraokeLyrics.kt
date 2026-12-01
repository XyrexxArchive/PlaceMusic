package com.dapskikir.placemusic.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dapskikir.placemusic.data.model.LyricLine
import com.dapskikir.placemusic.ui.theme.LocalPlaceColors
import kotlin.math.max

/**
 * Modern karaoke lyrics: the current line lights up white and the fill sweeps
 * left-to-right, word by word, synced to the vocals. When no word timings are
 * available the timing is distributed evenly across the line duration.
 */
@Composable
fun KaraokeLyricsView(
    lines: List<LyricLine>,
    positionMs: Long,
    offsetMs: Int,
    modifier: Modifier = Modifier,
    centered: Boolean = false
) {
    val colors = LocalPlaceColors.current
    val syncedPosition = positionMs + offsetMs
    val activeIndex = rememberActiveLineIndex(lines, syncedPosition)
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && lines.size > 3) {
            listState.animateScrollToItem(
                index = max(activeIndex - 2, 0)
            )
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        item { Spacer(modifier = Modifier.height(12.dp)) }
        items(lines.size) { index ->
            val line = lines[index]
            if (index == activeIndex) {
                KaraokeActiveLine(
                    line = line,
                    syncedPosition = syncedPosition,
                    lines = lines
                )
            } else {
                Text(
                    text = line.text,
                    color = if (index < activeIndex) {
                        colors.textTertiary
                    } else {
                        colors.lyricInactive
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 26.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
        item { Spacer(modifier = Modifier.height(64.dp)) }
    }
}

@Composable
fun rememberActiveLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
    var index by remember(lines) { mutableIntStateOf(-1) }
    LaunchedEffect(lines, positionMs) {
        index = findActiveIndex(lines, positionMs)
    }
    return index
}

fun findActiveIndex(lines: List<LyricLine>, positionMs: Long): Int {
    if (lines.isEmpty()) return -1
    var low = 0
    var high = lines.size - 1
    var result = -1
    while (low <= high) {
        val mid = (low + high) / 2
        if (lines[mid].timeMs <= positionMs) {
            result = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return result
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KaraokeActiveLine(
    line: LyricLine,
    syncedPosition: Long,
    lines: List<LyricLine>
) {
    val colors = LocalPlaceColors.current
    val words = effectiveWords(line, lines)
    val activeColor = colors.lyricActive
    val inactiveColor = colors.lyricInactive

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            words.forEachIndexed { index, word ->
                val progress = wordProgress(word, syncedPosition)
                SweepingWord(
                    text = word.text,
                    progress = progress,
                    baseColor = inactiveColor,
                    fillColor = activeColor,
                    fontSize = 26.sp
                )
                if (index < words.lastIndex) {
                    Spacer(modifier = Modifier.width(10.dp))
                }
            }
        }
    }
}

/** Per-word white sweep from left to right, drawn by clipping the fill layer. */
@Composable
fun SweepingWord(
    text: String,
    progress: Float,
    baseColor: Color,
    fillColor: Color,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    Box {
        Text(
            text = text,
            color = baseColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            lineHeight = 36.sp
        )
        Text(
            text = text,
            color = fillColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            lineHeight = 36.sp,
            modifier = Modifier.drawWithContent {
                val p = progress.coerceIn(0f, 1f)
                if (p > 0f) {
                    clipRect(right = size.width * p) {
                        this@drawWithContent.drawContent()
                    }
                }
            }
        )
    }
}

private fun wordProgress(word: com.dapskikir.placemusic.data.model.LyricWord, positionMs: Long): Float {
    val duration = (word.endMs - word.startMs).coerceAtLeast(1L)
    return ((positionMs - word.startMs).toFloat() / duration).coerceIn(0f, 1f)
}

/** Falls back to evenly distributed word timing when word data is missing. */
fun effectiveWords(line: LyricLine, lines: List<LyricLine>): List<com.dapskikir.placemusic.data.model.LyricWord> {
    if (line.words.isNotEmpty()) return line.words
    val tokens = line.text.split(" ").filter { it.isNotBlank() }
    if (tokens.isEmpty()) return emptyList()
    val start = line.timeMs
    val end = line.endTimeMs
        ?: lines.getOrNull(findActiveIndex(lines, line.timeMs) + 1)?.timeMs
        ?: (start + 4000L)
    val duration = (end - start).coerceAtLeast(tokens.size * 120L)
    val per = duration / tokens.size
    return tokens.mapIndexed { i, token ->
        com.dapskikir.placemusic.data.model.LyricWord(
            text = token,
            startMs = start + i * per,
            endMs = start + (i + 1) * per
        )
    }
}

/** Simple three-bar equalizer used inside the Dynamic Island pill. */
@Composable
fun EqualizerBars(color: Color, playing: Boolean, barWidth: Int = 3) {
    val transition = rememberInfiniteTransition(label = "eq")
    val heights = listOf(0f, 0.35f, 0.65f).mapIndexed { index, phase ->
        transition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 420, delayMillis = index * 90, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar$index"
        )
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        heights.forEach { h ->
            val value by h
            val height = if (playing) (6 + 10 * value).dp else 5.dp
            Box(
                modifier = Modifier
                    .width(barWidth.dp)
                    .height(height)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}
