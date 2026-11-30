package com.dapskikir.placemusic.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dapskikir.placemusic.ui.screens.HomeScreen
import com.dapskikir.placemusic.ui.screens.PlaylistScreen
import com.dapskikir.placemusic.ui.screens.SearchScreen
import com.dapskikir.placemusic.ui.screens.SettingsScreen
import com.dapskikir.placemusic.viewmodel.MusicViewModel

object PlaceRoutes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val PLAYLIST = "playlist"
    const val SETTINGS = "settings"
}

@Composable
fun PlaceNavHost(
    vm: MusicViewModel,
    currentRoute: String,
    onRouteChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()

    LaunchedEffect(currentRoute) {
        val current = navController.currentBackStackEntry?.destination?.route
        if (current != currentRoute) {
            navController.navigate(currentRoute) {
                popUpTo(0) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = PlaceRoutes.HOME,
        modifier = modifier
    ) {
        composable(PlaceRoutes.HOME) { HomeScreen(vm = vm) }
        composable(PlaceRoutes.SEARCH) { SearchScreen(vm = vm) }
        composable(PlaceRoutes.PLAYLIST) { PlaylistScreen(vm = vm) }
        composable(PlaceRoutes.SETTINGS) { SettingsScreen(vm = vm) }
    }
}
