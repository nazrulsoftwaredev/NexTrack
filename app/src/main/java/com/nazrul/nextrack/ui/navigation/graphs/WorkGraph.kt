package com.nazrul.nextrack.ui.navigation.graphs

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nazrul.nextrack.features.work.AddWorkScreen
import com.nazrul.nextrack.features.work.AllWorksScreen
import com.nazrul.nextrack.features.work.WorkScreen
import com.nazrul.nextrack.features.work.details.WorkDetailsScreen
import com.nazrul.nextrack.features.work.details.FinishProjectScreen
import com.nazrul.nextrack.features.work.workflow.WorkflowSettingsScreen
import com.nazrul.nextrack.navigation.Screen
import com.nazrul.nextrack.ui.components.ScreenContainer
import com.nazrul.nextrack.ui.navigation.NavTransitions
import com.nazrul.nextrack.ui.navigation.NexNavigator
import com.nazrul.nextrack.ui.shell.AppShellState

fun NavGraphBuilder.workGraph(
    navigator: NexNavigator, shellState: AppShellState
) {
    composable(Screen.Work.route) {
        WorkScreen(
            onNavigateToAddWork = { date -> navigator.navigateSub(Screen.AddWork.createRoute(date)) },
            onNavigateToProjectDetails = { id ->
                navigator.navigateSub(
                    Screen.ProjectDetails.createRoute(id)
                )
            },
            onNavigateToAllProjects = { status -> navigator.navigateSub(Screen.AllProjects.createRoute(status)) },
            userInitials = shellState.userInitials,
            userPhotoUrl = shellState.userPhotoUrl,
            onProfileClick = shellState.onProfileClick
        )
    }

    composable(
        Screen.AllProjects.route,
        arguments = listOf(navArgument("status") {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) { backStackEntry ->
        val status = backStackEntry.arguments?.getString("status")
        AllWorksScreen(
            onBack = { navigator.back() },
            onNavigateToProjectDetails = { id -> navigator.navigateSub(Screen.ProjectDetails.createRoute(id)) },
            initialStatus = status
        )
    }

    composable(Screen.WorkflowSettings.route) {
        WorkflowSettingsScreen(onBack = { navigator.back() })
    }

    composable(
        Screen.ProjectDetails.route,
        arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }) {
        WorkDetailsScreen(
            onBack = { navigator.back() },
            onNavigateToEdit = { id -> navigator.navigateSub(Screen.EditProject.createRoute(id)) },
            onNavigateToFinish = { id -> navigator.navigateSub(Screen.FinishProject.createRoute(id)) })
    }

    composable(
        Screen.FinishProject.route,
        arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }) {
        FinishProjectScreen(onBack = { navigator.back() })
    }

    composable(
        Screen.EditProject.route,
        arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }) {
        com.nazrul.nextrack.features.work.details.EditProjectScreen(onBack = { navigator.back() })
    }

    composable(
        route = Screen.AddWork.route,
        arguments = listOf(navArgument("date") { type = NavType.LongType }),
        enterTransition = { NavTransitions.modalEnter },
        exitTransition = { NavTransitions.modalExit },
        popEnterTransition = { NavTransitions.fadeEnter },
        popExitTransition = { NavTransitions.modalExit }) { entry ->
        val selectedDate = entry.arguments?.getLong("date") ?: System.currentTimeMillis()

        AddWorkScreen(
            date = selectedDate, onBack = { navigator.back() },
            viewModel = hiltViewModel(),
            shellState = shellState
        )
    }
}
