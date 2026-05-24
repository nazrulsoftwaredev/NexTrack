package com.nazrul.nextrack.ui.navigation.graphs

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nazrul.nextrack.features.work.AddWorkScreen
import com.nazrul.nextrack.features.work.AllWorksScreen
import com.nazrul.nextrack.features.work.WorkScreen
import com.nazrul.nextrack.features.work.details.ProjectDetailsScreen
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
        ScreenContainer(
            title = "Projects", subtitle = "Track operations", shellState = shellState, 
            showSearch = true) {
            WorkScreen(
                onNavigateToAddWork = { date -> navigator.navigateSub(Screen.AddWork.createRoute(date)) },
                onNavigateToProjectDetails = { id ->
                    navigator.navigateSub(
                        Screen.ProjectDetails.createRoute(id)
                    )
                },
                onNavigateToAllProjects = { navigator.navigateSub(Screen.AllProjects.route) },
            )
        }
    }

    composable(
        Screen.AllProjects.route,
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        AllWorksScreen(
            onBack = { navigator.back() },
            onNavigateToProjectDetails = { id -> navigator.navigateSub(Screen.ProjectDetails.createRoute(id)) }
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
        ProjectDetailsScreen(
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
