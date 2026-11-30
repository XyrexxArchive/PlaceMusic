package com.dapskikir.placemusic.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.dapskikir.placemusic.data.model.Track
import com.dapskikir.placemusic.data.player.IslandState
import com.dapskikir.placemusic.ui.theme.LocalPlaceColors

private enum class IslandStage(val width: androidx.compose.ui.unit.Dp, val height: androidx.compose.ui.unit.Dp) {
    COMPACT(96.dp, 30.dp),
    EXPANDED(230.dp, 42.dp),
    LARGE(260.dp, 92.dp)
}

class IslandActions(
    val onTogglePlay: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onPrev: () -> Unit = {},
    val onOpenPlayer: () -> Unit = {}
)

/**
 * iOS-style Dynamic Island pill, three stages (compact / expanded / large)
 * cycled by tapping — the signature interaction ported from the heast-music
 * floating player, rebuilt for PlaceMusic.
 */
@Composable
fun DynamicIslandBar(
    snapshot: IslandState.Snapshot,
    actions: IslandActions,
    modifier: Modifier = Modifier
) {
    val stage = when (snapshot.islandStage) {
        0 -> IslandStage.COMPACT
        1 -> IslandStage.EXPANDED
        else -> IslandStage.LARGE
    }

    val width by animateDpAsState(
        targetValue = stage.width,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 220f),
        label = "islandWidth"
    )
    val height by animateDpAsState(
        targetValue = stage.height,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 220f),
        label = "islandHeight"
    )

    val colors = LocalPlaceColors.current
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color(0xF2020408))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (snapshot.islandStage >= 2) actions.onOpenPlayer()
                else IslandState.cycleStage()
            }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        when (stage) {
            IslandStage.COMPACT -> CompactIslandContent(snapshot, colors.accent)
            IslandStage.EXPANDED -> ExpandedIslandContent(snapshot, colors.accent, actions)
            IslandStage.LARGE -> LargeIslandContent(snapshot, colors.accent, actions)
        }
    }
}

@Composable
private fun CompactIslandContent(snapshot: IslandState.Snapshot, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MiniArt(track = snapshot.track, size = 20)
        Spacer(modifier = Modifier.width(6.dp))
        EqualizerBars(color = accent, playing = snapshot.isPlaying)
    }
}

@Composable
private fun ExpandedIslandContent(
    snapshot: IslandState.Snapshot,
    accent: Color,
    actions: IslandActions
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MiniArt(track = snapshot.track, size = 28)
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = snapshot.track?.title ?: "PlaceMusic",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = snapshot.track?.artist ?: "",
                color = Color(0x99FFFFFF),
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        EqualizerBars(color = accent, playing = snapshot.isPlaying)
        Spacer(modifier = Modifier.width(2.dp))
        IslandPlayButton(snapshot = snapshot, compact = true, onTogglePlay = actions.onTogglePlay)
    }
}

@Composable
private fun LargeIslandContent(
    snapshot: IslandState.Snapshot,
    accent: Color,
    actions: IslandActions
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiniArt(track = snapshot.track, size = 44)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = snapshot.track?.title ?: "PlaceMusic",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = snapshot.track?.artist ?: "",
                    color = Color(0x99FFFFFF),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            EqualizerBars(color = accent, playing = snapshot.isPlaying)
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = actions.onPrev, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Sebelumnya",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            IslandPlayButton(snapshot = snapshot, compact = false, onTogglePlay = actions.onTogglePlay)
            IconButton(onClick = actions.onNext, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Berikutnya",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun IslandPlayButton(
    snapshot: IslandState.Snapshot,
    compact: Boolean,
    onTogglePlay: () -> Unit
) {
    val size = if (compact) 20.dp else 26.dp
    val iconSize = if (compact) 14.dp else 18.dp
    Box(
        modifier = Modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTogglePlay
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = "Putar / Jeda",
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun MiniArt(track: Track?, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0x22FFFFFF)),
        contentAlignment = Alignment.Center
    ) {
        if (track?.thumbnailUrl?.isNotBlank() == true) {
            AsyncImage(
                model = track.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size.dp)
            )
        }
    }
}

/** Overlay-mode island content rendered by DynamicIslandOverlay (system window). */
@Composable
fun SystemIslandContent(
    snapshot: kotlinx.coroutines.flow.StateFlow<IslandState.Snapshot>,
    actions: IslandActions
) {
    // collectAsState (not lifecycle-aware): overlay windows have no LifecycleOwner.
    val value by snapshot.collectAsState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 30.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        DynamicIslandBar(snapshot = value, actions = actions)
    }
}
