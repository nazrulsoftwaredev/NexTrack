package com.nazrul.nextrack.ui.navigation.graphs

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nazrul.nextrack.features.network.AddNetworkEntityScreen
import com.nazrul.nextrack.features.network.EditNetworkEntityScreen
import com.nazrul.nextrack.features.network.NetworkDetailsScreen
import com.nazrul.nextrack.features.network.NetworkScreen
import com.nazrul.nextrack.navigation.Screen
import com.nazrul.nextrack.ui.components.ScreenContainer
import com.nazrul.nextrack.ui.navigation.NavTransitions
import com.nazrul.nextrack.ui.navigation.NexNavigator
import com.nazrul.nextrack.ui.shell.AppShellState

fun NavGraphBuilder.networkGraph(
    navigator: NexNavigator,
    shellState: AppShellState
) {
    composable(Screen.Network.route) {
        ScreenContainer(
            title = "Network",
            subtitle = "Contacts & clients",
            shellState = shellState,
            showSearch = true
        ) {
            NetworkScreen(
                onNavigateToAddNetworkEntity = { navigator.navigateSub(Screen.AddNetworkEntity.route) },
                onNavigateToMemberDetails = { id -> navigator.navigateSub(Screen.MemberDetails.createRoute(id)) },
            )
        }
    }

    composable(
        Screen.MemberDetails.route,
        arguments = listOf(navArgument("memberId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        NetworkDetailsScreen(
            onBack = { navigator.back() },
            onEdit = { memberId -> navigator.navigateSub(Screen.EditNetworkEntity.createRoute(memberId)) },
            onNavigateToDueDetails = { dueId -> navigator.navigateSub(Screen.DueDetails.createRoute(dueId)) },
            onNavigateToWorkDetails = { workLogId -> navigator.navigateSub(Screen.ProjectDetails.createRoute(workLogId)) }
        )
    }

    composable(
        Screen.EditNetworkEntity.route,
        arguments = listOf(navArgument("memberId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        EditNetworkEntityScreen(
            onBack = { navigator.back() },
            onDeleted = {
                navigator.popBackStack(Screen.Network.route, inclusive = false)
            }
        )
    }

    composable(
        Screen.AddNetworkEntity.route,
        enterTransition = { NavTransitions.modalEnter },
        exitTransition = { NavTransitions.modalExit },
        popEnterTransition = { NavTransitions.fadeEnter },
        popExitTransition = { NavTransitions.modalExit }
    ) {
        AddNetworkEntityScreen(onBack = { navigator.back() })
    }
}
