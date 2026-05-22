package com.nazrul.nextrack.ui.navigation.graphs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nazrul.nextrack.core.ui.theme.Neutral300
import com.nazrul.nextrack.features.work.AddWorkScreen
import com.nazrul.nextrack.features.work.WorkScreen
import com.nazrul.nextrack.features.work.details.ProjectDetailsScreen
import com.nazrul.nextrack.features.work.workflow.WorkflowSettingsScreen
import com.nazrul.nextrack.navigation.Screen
import com.nazrul.nextrack.ui.components.ScreenContainer
import com.nazrul.nextrack.ui.navigation.NavTransitions
import com.nazrul.nextrack.ui.navigation.NexNavigator
import com.nazrul.nextrack.ui.shell.AppShellState

fun NavGraphBuilder.workGraph(
    navigator: NexNavigator,
    shellState: AppShellState
) {
    composable(Screen.Work.route) {
        ScreenContainer(
            title = "Projects",
            subtitle = "Track operations",
            shellState = shellState,
            actions = {
                IconButton(onClick = { navigator.navigate(Screen.WorkflowSettings.route) }) {
                    Icon(Icons.Default.Settings, "Workflow Settings", tint = Neutral300)
                }
            }
        ) {
            WorkScreen(
                onNavigateToAddWork = { date -> navigator.navigate(Screen.AddWork.createRoute(date)) },
                onNavigateToProjectDetails = { id -> navigator.navigate(Screen.ProjectDetails.createRoute(id)) },
                searchQuery = shellState.searchQuery
            )
        }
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
        popExitTransition = { NavTransitions.popExit }
    ) {
        ProjectDetailsScreen(
            onBack = { navigator.back() },
            onNavigateToEdit = { id -> navigator.navigate(Screen.EditProject.createRoute(id)) }
        )
    }

    composable(
        Screen.EditProject.route,
        arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        com.nazrul.nextrack.features.work.details.EditProjectScreen(onBack = { navigator.back() })
    }

    composable(
        Screen.AddWork.route,
        arguments = listOf(navArgument("date") { type = NavType.LongType }),
        enterTransition = { NavTransitions.modalEnter },
        exitTransition = { NavTransitions.modalExit },
        popEnterTransition = { NavTransitions.fadeEnter },
        popExitTransition = { NavTransitions.modalExit }
    ) { entry ->
        AddWorkScreen(
            date = entry.arguments?.getLong("date") ?: System.currentTimeMillis(),
            onBack = { navigator.back() }
        )
    }
}
