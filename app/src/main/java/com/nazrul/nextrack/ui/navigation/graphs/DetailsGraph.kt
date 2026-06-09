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
import com.nazrul.nextrack.features.debug.SmsDebugScreen
import com.nazrul.nextrack.features.due.AddPayableScreen
import com.nazrul.nextrack.features.due.AddReceivableScreen
import com.nazrul.nextrack.features.due.DueDetailsScreen
import com.nazrul.nextrack.features.due.DueItemsHistoryScreen
import com.nazrul.nextrack.features.due.DueScreen
import com.nazrul.nextrack.features.due.EditDueScreen
import com.nazrul.nextrack.features.due.PersonDuesScreen
import com.nazrul.nextrack.features.goals.AllGoalsScreen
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
            TimelineScreen(
                onOpenWorkLog = { id -> navigator.navigateSub(Screen.ProjectDetails.createRoute(id)) },
                onOpenDue = { id -> navigator.navigateSub(Screen.DueDetails.createRoute(id)) }
            )
        } 
    }

    composable(Screen.Calendar.route) {
        ScreenContainer(
            title = "Calendar",
            subtitle = "Schedule view",
            shellState = shellState
        ) {
            CalendarScreen(
                onAddWorkLog = { date -> navigator.navigateSub(Screen.AddWork.createRoute(date)) },
                onOpenLog = { id -> navigator.navigateSub(Screen.ProjectDetails.createRoute(id)) },
            )
        }
    }

    composable(Screen.Goals.route) {
        ScreenContainer(
            title = "Goals",
            subtitle = "Savings targets",
            shellState = shellState,
            showSearch = true
        ) {
            GoalsScreen(
                onGoalClick = { id -> navigator.navigateSub(Screen.GoalDetails.createRoute(id)) },
                onNavigateToAllGoals = { navigator.navigateSub(Screen.AllGoals.route) }
            )
        }
    }

    composable(
        Screen.AllGoals.route,
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        AllGoalsScreen(
            onBack = { navigator.back() },
            onGoalClick = { id -> navigator.navigateSub(Screen.GoalDetails.createRoute(id)) }
        )
    }

    composable(Screen.Dues.route) {
        ScreenContainer(
            title = "Dues",
            subtitle = "Receivables & payables",
            shellState = shellState,
            showSearch = true
        ) {
            DueScreen(
                onNavigateToDetails = { id -> navigator.navigateSub(Screen.DueDetails.createRoute(id)) },
                onNavigateToPersonDues = { personId, dueType -> navigator.navigateSub(Screen.PersonDues.createRoute(personId, dueType)) },
                onNavigateToEdit = { id -> navigator.navigateSub(Screen.EditDue.createRoute(id)) },
                onNavigateToAddReceivable = { navigator.navigateSub(Screen.AddReceivable.route) },
                onNavigateToAddPayable = { navigator.navigateSub(Screen.AddPayable.route) }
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
            onNavigateToAllItems = { id -> navigator.navigateSub(Screen.DueItemsHistory.createRoute(id)) },
            onNavigateToEdit = { id -> navigator.navigateSub(Screen.EditDue.createRoute(id)) }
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
            onNavigateToDueDetails = { id -> navigator.navigateSub(Screen.DueDetails.createRoute(id)) }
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
        Screen.EditDue.route,
        arguments = listOf(navArgument("dueId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        EditDueScreen(onBack = { navigator.back() })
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
        SmsDebugScreen(onBack = { navigator.back() })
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
                onNavigateToDetails = { id -> navigator.navigateSub(Screen.DueDetails.createRoute(id)) },
                onNavigateToPersonDues = { personId, dueType -> navigator.navigateSub(Screen.PersonDues.createRoute(personId, dueType)) },
                onNavigateToEdit = { id -> navigator.navigateSub(Screen.EditDue.createRoute(id)) },
                onNavigateToAddReceivable = { navigator.navigateSub(Screen.AddReceivable.route) },
                onNavigateToAddPayable = { navigator.navigateSub(Screen.AddPayable.route) },
            )
        }
    }

    composable(
        Screen.AddReceivable.route,
        enterTransition = { NavTransitions.modalEnter },
        exitTransition = { NavTransitions.modalExit },
        popEnterTransition = { NavTransitions.fadeEnter },
        popExitTransition = { NavTransitions.modalExit }
    ) {
        AddReceivableScreen(onBack = { navigator.back() })
    }

    composable(
        Screen.AddPayable.route,
        enterTransition = { NavTransitions.modalEnter },
        exitTransition = { NavTransitions.modalExit },
        popEnterTransition = { NavTransitions.fadeEnter },
        popExitTransition = { NavTransitions.modalExit }
    ) {
        AddPayableScreen(onBack = { navigator.back() })
    }
}
