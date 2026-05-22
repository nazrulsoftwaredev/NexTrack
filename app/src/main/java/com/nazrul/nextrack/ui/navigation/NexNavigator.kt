package com.nazrul.nextrack.ui.navigation

import androidx.compose.runtime.Stable
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

@Stable
class NexNavigator(
    val navController: NavHostController
) {
    fun navigate(route: String, popUpTo: String? = null, inclusive: Boolean = false) {
        navController.navigate(route) {
            val popTo = popUpTo ?: navController.graph.findStartDestination().route
            popTo?.let {
                popUpTo(it) {
                    saveState = true
                    this.inclusive = inclusive
                }
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateWithoutPopUp(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true
        }
    }

    /**
     * Navigates to a sub-screen without popping the backstack.
     * Use this for details, forms, or any screen that should go "back" to the current one.
     */
    fun navigateSub(route: String) {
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
