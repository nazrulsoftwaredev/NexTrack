package com.nazrul.nextrack.ui.navigation.graphs

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nazrul.nextrack.features.dashboard.DashboardScreen
import com.nazrul.nextrack.navigation.Screen
import com.nazrul.nextrack.ui.components.ScreenContainer
import com.nazrul.nextrack.ui.navigation.NexNavigator
import com.nazrul.nextrack.ui.shell.AppShellState

fun NavGraphBuilder.dashboardGraph(
    navigator: NexNavigator,
    shellState: AppShellState
) {
    composable(Screen.Dashboard.route) {
        ScreenContainer(
            title = "Dashboard",
            subtitle = "Overview",
            shellState = shellState
        ) {
            DashboardScreen(
                onNavigateToGoals = { navigator.navigate(Screen.Goals.route) },
                onNavigateToWork = { navigator.navigate(Screen.Work.route) },
                onNavigateToAddWork = { date -> navigator.navigate(Screen.AddWork.createRoute(date)) },
                onNavigateToWorkDetails = { id -> navigator.navigate(Screen.ProjectDetails.createRoute(id)) },
                onNavigateToGoalDetails = { id -> navigator.navigate(Screen.GoalDetails.createRoute(id)) },
                onNavigateToAddTransaction = { type -> navigator.navigate(Screen.AddTransaction.createRoute(type)) },
                onNavigateToTransfer = { navigator.navigate(Screen.Transfer.route) },
                onNavigateToAddDue = { navigator.navigate(Screen.Dues.route) },
                onNavigateToDueDetails = { id -> navigator.navigate(Screen.DueDetails.createRoute(id)) },
                onNavigateToAddWallet = { navigator.navigate(Screen.AddWallet.route) },
                onNavigateToTimeline = { navigator.navigate(Screen.Timeline.route) },
                onNavigateToDues = { navigator.navigate(Screen.Dues.route) },
                onNavigateToWallets = { navigator.navigate(Screen.Wallets.route) },
                onProfileClick = shellState.onProfileClick,
                searchQuery = shellState.searchQuery
            )
        }
    }
}
