package com.nazrul.nextrack.ui.navigation.graphs

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nazrul.nextrack.features.backup.BackupScreen
import com.nazrul.nextrack.features.profile.ProfileScreen
import com.nazrul.nextrack.features.settings.SettingsScreen
import com.nazrul.nextrack.navigation.Screen
import com.nazrul.nextrack.ui.components.ScreenContainer
import com.nazrul.nextrack.ui.navigation.NavTransitions
import com.nazrul.nextrack.ui.navigation.NexNavigator
import com.nazrul.nextrack.ui.shell.AppShellState

fun NavGraphBuilder.settingsGraph(
    navigator: NexNavigator,
    shellState: AppShellState,
    onLogout: () -> Unit,
    onPhotoUpdated: (String) -> Unit
) {
    composable(Screen.Settings.route) {
        SettingsScreen(
            onBack = { navigator.back() },
            onNavigateToBackup = { navigator.navigate(Screen.Backup.route) },
            onNavigateToItems = { navigator.navigate(Screen.Items.route) },
            onNavigateToProfile = { navigator.navigate(Screen.Profile.route) },
            onNavigateToWorkflow = { navigator.navigate(Screen.WorkflowSettings.route) },
            onNavigateToNotifications = { navigator.navigate(Screen.NotificationSettings.route) },
            onNavigateToSmsAutomation = { navigator.navigate(Screen.SmsSettings.route) },
            onNavigateToDataStorage = { navigator.navigate(Screen.DataSettings.route) },
            onNavigateToAppearance = { navigator.navigate(Screen.AppearanceSettings.route) },
            onNavigateToAbout = { navigator.navigate(Screen.AboutSettings.route) },
            onLogout = onLogout
        )
    }

    composable(Screen.Profile.route) {
        ScreenContainer(
            title = "Profile",
            subtitle = "Account settings",
            shellState = shellState
        ) {
            ProfileScreen(
                onAccountDeleted = { onLogout() },
                onPhotoUpdated = onPhotoUpdated
            )
        }
    }

    composable(Screen.Backup.route) {
        ScreenContainer(
            title = "Backup",
            subtitle = "Data management",
            shellState = shellState
        ) {
            BackupScreen()
        }
    }

    composable(Screen.Items.route) {
        ScreenContainer(
            title = "Items",
            subtitle = "Quick-add presets",
            shellState = shellState
        ) {
            com.nazrul.nextrack.features.items.ItemsScreen()
        }
    }

    composable(Screen.NotificationSettings.route) {
        com.nazrul.nextrack.features.settings.NotificationSettingsScreen(onBack = { navigator.back() })
    }
    composable(Screen.SmsSettings.route) {
        com.nazrul.nextrack.features.settings.SmsAutomationSettingsScreen(
            onBack = { navigator.back() },
            onNavigateToSmsTest = { navigator.navigate(Screen.SmsTest.route) }
        )
    }
    composable(Screen.DataSettings.route) {
        com.nazrul.nextrack.features.settings.DataStorageSettingsScreen(onBack = { navigator.back() })
    }
    composable(Screen.AppearanceSettings.route) {
        com.nazrul.nextrack.features.settings.AppearanceSettingsScreen(onBack = { navigator.back() })
    }
    composable(Screen.AboutSettings.route) {
        com.nazrul.nextrack.features.settings.AboutSettingsScreen(onBack = { navigator.back() })
    }

    composable(
        Screen.SmsTest.route,
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        com.nazrul.nextrack.features.settings.smstest.SmsTestScreen(
            onBack = { navigator.back() }
        )
    }
}
