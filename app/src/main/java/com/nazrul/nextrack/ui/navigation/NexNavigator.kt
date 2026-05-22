package com.nazrul.nextrack.ui.navigation

import androidx.compose.runtime.Stable
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

@Stable
class NexNavigator(
    val navController: NavHostController
) {
    fun navigate(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true

            // Optional: Customize popUpTo behavior if needed
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
        }
    }

    fun navigateWithoutPopUp(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true
        }
    }

    fun back() {
        navController.popBackStack()
    }
    
    fun popBackStack(route: String, inclusive: Boolean) {
        navController.popBackStack(route, inclusive)
    }
}
