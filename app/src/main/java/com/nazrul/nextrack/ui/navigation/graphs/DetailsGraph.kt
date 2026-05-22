package com.nazrul.nextrack.ui.navigation.graphs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.features.calendar.CalendarScreen
import com.nazrul.nextrack.features.due.DueDetailsScreen
import com.nazrul.nextrack.features.due.DueItemsHistoryScreen
import com.nazrul.nextrack.features.due.DueScreen
import com.nazrul.nextrack.features.due.PersonDuesScreen
import com.nazrul.nextrack.features.goals.GoalDetailsScreen
import com.nazrul.nextrack.features.goals.GoalsScreen
import com.nazrul.nextrack.features.timeline.TimelineScreen
import com.nazrul.nextrack.navigation.Screen
import com.nazrul.nextrack.ui.components.ScreenContainer
import com.nazrul.nextrack.ui.navigation.NavTransitions
import com.nazrul.nextrack.ui.navigation.NexNavigator
import com.nazrul.nextrack.ui.shell.AppShellState

fun NavGraphBuilder.detailsGraph(
    navigator: NexNavigator,
    shellState: AppShellState
) {
    composable(Screen.Timeline.route) {
        ScreenContainer(
            title = "Timeline",
            subtitle = "Activity history",
            shellState = shellState
        ) {
            TimelineScreen(searchQuery = shellState.searchQuery)
        }
    }

    composable(Screen.Calendar.route) {
        ScreenContainer(
            title = "Calendar",
            subtitle = "Schedule view",
            shellState = shellState
        ) {
            CalendarScreen(
                onAddWorkLog = { date -> navigator.navigate(Screen.AddWork.createRoute(date)) },
                onOpenLog = { id -> navigator.navigate(Screen.ProjectDetails.createRoute(id)) },
                searchQuery = shellState.searchQuery
            )
        }
    }

    composable(Screen.Goals.route) {
        ScreenContainer(
            title = "Goals",
            subtitle = "Savings targets",
            shellState = shellState
        ) {
            GoalsScreen()
        }
    }

    composable(Screen.Dues.route) {
        ScreenContainer(
            title = "Dues",
            subtitle = "Receivables & payables",
            shellState = shellState
        ) {
            DueScreen(
                onNavigateToDetails = { id -> navigator.navigate(Screen.DueDetails.createRoute(id)) },
                onNavigateToPersonDues = { personId, dueType -> navigator.navigate(Screen.PersonDues.createRoute(personId, dueType)) },
                searchQuery = shellState.searchQuery
            )
        }
    }

    composable(
        Screen.DueDetails.route,
        arguments = listOf(navArgument("dueId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        DueDetailsScreen(
            onBack = { navigator.back() },
            onNavigateToAllItems = { id -> navigator.navigate(Screen.DueItemsHistory.createRoute(id)) }
        )
    }

    composable(
        Screen.PersonDues.route,
        arguments = listOf(
            navArgument("personId") { type = NavType.LongType },
            navArgument("dueType") { type = NavType.StringType }
        ),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        PersonDuesScreen(
            onBack = { navigator.back() },
            onNavigateToDueDetails = { id -> navigator.navigate(Screen.DueDetails.createRoute(id)) }
        )
    }

    composable(
        Screen.DueItemsHistory.route,
        arguments = listOf(navArgument("dueId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        DueItemsHistoryScreen(onBack = { navigator.back() })
    }

    composable(
        Screen.GoalDetails.route,
        arguments = listOf(navArgument("goalId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        GoalDetailsScreen(onBack = { navigator.back() })
    }

    composable(
        Screen.SmsDebug.route,
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        com.nazrul.nextrack.features.debug.SmsDebugScreen(onBack = { navigator.back() })
    }

    composable(
        Screen.AddDue.route,
        enterTransition = { NavTransitions.modalEnter },
        exitTransition = { NavTransitions.modalExit },
        popEnterTransition = { NavTransitions.fadeEnter },
        popExitTransition = { NavTransitions.modalExit }
    ) {
        ScreenContainer(
            title = "New Due",
            shellState = shellState,
            navigationIcon = {
                IconButton(onClick = { navigator.back() }) {
                    Icon(Icons.Default.Close, "Close")
                }
            },
            actions = {} // No search on this specific top bar setup from original code
        ) {
            DueScreen(
                onNavigateToDetails = { id -> navigator.navigate(Screen.DueDetails.createRoute(id)) },
                onNavigateToPersonDues = { personId, dueType -> navigator.navigate(Screen.PersonDues.createRoute(personId, dueType)) },
                initiallyShowAddDialog = true
            )
        }
    }
}
