package com.nazrul.nextrack.ui.shell

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import com.nazrul.nextrack.navigation.Screen
import com.nazrul.nextrack.ui.navigation.NavTransitions
import com.nazrul.nextrack.ui.navigation.NexNavigator
import com.nazrul.nextrack.ui.navigation.graphs.*

@Composable
fun AppNavHost(
    navigator: NexNavigator,
    shellState: AppShellState,
    onLogout: () -> Unit,
    onPhotoUpdated: (String) -> Unit
) {
    NavHost(
        navController = navigator.navController,
        startDestination = Screen.Dashboard.route,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { NavTransitions.fadeEnter },
        exitTransition = { NavTransitions.fadeExit },
        popEnterTransition = { NavTransitions.fadeEnter },
        popExitTransition = { NavTransitions.fadeExit }
    ) {
        dashboardGraph(navigator, shellState)
        walletGraph(navigator, shellState)
        workGraph(navigator, shellState)
        networkGraph(navigator, shellState)
        settingsGraph(navigator, shellState, onLogout, onPhotoUpdated)
        detailsGraph(navigator, shellState)
    }
}
