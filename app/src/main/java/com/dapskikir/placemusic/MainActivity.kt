package com.dapskikir.placemusic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dapskikir.placemusic.data.lyrics.LyricsRepository
import com.dapskikir.placemusic.data.player.IslandState
import com.dapskikir.placemusic.data.player.PlayerManager
import com.dapskikir.placemusic.data.playlist.PlaylistRepository
import com.dapskikir.placemusic.data.remote.HttpClientProvider
import com.dapskikir.placemusic.data.settings.SettingsRepository
import com.dapskikir.placemusic.service.DynamicIslandOverlay
import com.dapskikir.placemusic.ui.components.DynamicIslandBar
import com.dapskikir.placemusic.ui.components.IslandActions
import com.dapskikir.placemusic.ui.components.MiniPlayerBar
import com.dapskikir.placemusic.ui.components.PlaceBottomNav
import com.dapskikir.placemusic.ui.navigation.PlaceNavHost
import com.dapskikir.placemusic.ui.screens.PlayerScreen
import com.dapskikir.placemusic.ui.theme.PlaceTheme
import com.dapskikir.placemusic.ui.theme.buildPlaceColors
import com.dapskikir.placemusic.viewmodel.MusicViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        HttpClientProvider.init(applicationContext)

        val settingsRepository = SettingsRepository(applicationContext)
        val playlistRepository = PlaylistRepository(applicationContext)
        val playerManager = PlayerManager(applicationContext)
        val lyricsRepository = LyricsRepository()

        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle()
            PlaceTheme(settings = settings) {
                PlaceMusicRoot(
                    settingsRepository = settingsRepository,
                    playlistRepository = playlistRepository,
                    playerManager = playerManager,
                    lyricsRepository = lyricsRepository
                )
            }
        }
    }

    override fun onDestroy() {
        DynamicIslandOverlay.hide()
        super.onDestroy()
    }
}

@Composable
fun PlaceMusicRoot(
    settingsRepository: SettingsRepository,
    playlistRepository: PlaylistRepository,
    playerManager: PlayerManager,
    lyricsRepository: LyricsRepository
) {
    val vm: MusicViewModel = viewModel(
        factory = MusicViewModel.factory(
            player = playerManager,
            library = playlistRepository,
            settings = settingsRepository,
            lyrics = lyricsRepository
        )
    )
    val settings by vm.settings.collectAsStateWithLifecycle()
    val playerOpen by vm.playerOpen.collectAsStateWithLifecycle()
    val currentTrack by vm.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by vm.isPlaying.collectAsStateWithLifecycle()
    val positionMs by vm.positionMs.collectAsStateWithLifecycle()
    val durationMs by vm.durationMs.collectAsStateWithLifecycle()
    val islandSnapshot by IslandState.snapshot.collectAsStateWithLifecycle()
    var currentRoute by rememberSaveable { mutableStateOf(com.dapskikir.placemusic.ui.navigation.PlaceRoutes.HOME) }

    val placeColors = remember(settings) { buildPlaceColors(settings) }
    val progress = if (durationMs > 0) positionMs.toFloat() / durationMs else 0f
    val islandActions = IslandActions(
        onTogglePlay = { vm.togglePlayPause() },
        onNext = { vm.next() },
        onPrev = { vm.previous() },
        onOpenPlayer = { vm.openPlayer() }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        placeColors.backgroundGradientTop,
                        placeColors.backgroundGradientBottom
                    )
                )
            )
    ) {
        if (playerOpen) {
            PlayerScreen(vm = vm)
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Content area with the floating island on top
                Box(modifier = Modifier.weight(1f)) {
                    PlaceNavHost(
                        vm = vm,
                        currentRoute = currentRoute,
                        onRouteChange = { currentRoute = it }
                    )
                    DynamicIslandBar(
                        snapshot = islandSnapshot,
                        actions = islandActions,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                    )
                }
                // Mini player + bottom navigation dock
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    MiniPlayerBar(
                        track = currentTrack,
                        isPlaying = isPlaying,
                        progress = progress,
                        onClick = { vm.openPlayer() },
                        onTogglePlay = { vm.togglePlayPause() },
                        onNext = { vm.next() },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    PlaceBottomNav(
                        currentRoute = currentRoute,
                        onSelect = { currentRoute = it }
                    )
                }
            }
        }
    }
}
