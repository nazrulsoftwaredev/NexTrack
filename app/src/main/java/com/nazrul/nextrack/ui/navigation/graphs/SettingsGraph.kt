package com.nazrul.nextrack.ui.navigation.graphs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
    onLogout: () -> Unit
) {
    composable(Screen.Settings.route) {
        SettingsScreen(
            onBack = { navigator.back() },
            onNavigateToBackup = { navigator.navigateSub(Screen.Backup.route) },
            onNavigateToItems = { navigator.navigateSub(Screen.Items.route) },
            onNavigateToProfile = { navigator.navigateSub(Screen.Profile.route) },
            onNavigateToWorkflow = { navigator.navigateSub(Screen.WorkflowSettings.route) },
            onNavigateToNotifications = { navigator.navigateSub(Screen.NotificationSettings.route) },
            onNavigateToSmsAutomation = { navigator.navigateSub(Screen.SmsSettings.route) },
            onNavigateToDataStorage = { navigator.navigateSub(Screen.DataSettings.route) },
            onNavigateToAppearance = { navigator.navigateSub(Screen.AppearanceSettings.route) },
            onNavigateToAbout = { navigator.navigateSub(Screen.AboutSettings.route) },
            onNavigateToQuickDue = { navigator.navigateSub(Screen.QuickDueSettings.route) },
            onLogout = onLogout
        )
    }

    composable(Screen.Profile.route) {
        ScreenContainer(
            title = "Profile",
            subtitle = "Account settings",
            shellState = shellState,
            navigationIcon = {
                IconButton(onClick = { navigator.back() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
            }
        ) {
            ProfileScreen(
                onAccountDeleted = { onLogout() },
                onBack = { navigator.back() }
            )
        }
    }

    composable(Screen.Backup.route) {
        ScreenContainer(
            title = "Backup",
            subtitle = "Data management",
            shellState = shellState,
            navigationIcon = {
                IconButton(onClick = { navigator.back() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
            }
        ) {
            BackupScreen()
        }
    }

    composable(Screen.Items.route) {
        com.nazrul.nextrack.features.items.ItemsScreen(
            onBack = { navigator.back() }
        )
    }

    composable(Screen.NotificationSettings.route) {
        com.nazrul.nextrack.features.settings.NotificationCenterScreen(
            onBack = { navigator.back() },
            onNavigateToPreferences = { navigator.navigateSub(Screen.NotificationPreferences.route) }
        )
    }
    composable(Screen.NotificationPreferences.route) {
        com.nazrul.nextrack.features.settings.NotificationPreferencesScreen(onBack = { navigator.back() })
    }
    composable(Screen.SmsSettings.route) {
        com.nazrul.nextrack.features.settings.SmsAutomationSettingsScreen(
            onBack = { navigator.back() },
            onNavigateToSmsTest = { navigator.navigateSub(Screen.SmsTest.route) }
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
    composable(Screen.QuickDueSettings.route) {
        com.nazrul.nextrack.features.settings.QuickDueSettingsScreen(onBack = { navigator.back() })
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
