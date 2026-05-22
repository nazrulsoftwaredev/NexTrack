package com.nazrul.nextrack.ui.navigation.graphs

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nazrul.nextrack.features.analytics.AnalyticsScreen
import com.nazrul.nextrack.features.transaction.AddTransactionScreen
import com.nazrul.nextrack.features.transfer.TransferScreen
import com.nazrul.nextrack.features.wallet.AddWalletScreen
import com.nazrul.nextrack.features.wallet.WalletActivityScreen
import com.nazrul.nextrack.features.wallet.WalletScreen
import com.nazrul.nextrack.features.wallet.detail.WalletDetailScreen
import com.nazrul.nextrack.features.wallet.detail.WalletTransactionsScreen
import com.nazrul.nextrack.navigation.Screen
import com.nazrul.nextrack.ui.components.ScreenContainer
import com.nazrul.nextrack.ui.navigation.NavTransitions
import com.nazrul.nextrack.ui.navigation.NexNavigator
import com.nazrul.nextrack.ui.shell.AppShellState

fun NavGraphBuilder.walletGraph(
    navigator: NexNavigator,
    shellState: AppShellState
) {
    composable(Screen.Analytics.route) {
        ScreenContainer(
            title = "Analytics",
            subtitle = "Financial insights",
            shellState = shellState
        ) {
            AnalyticsScreen()
        }
    }

    composable(Screen.Wallets.route) {
        ScreenContainer(
            title = "Wallets",
            subtitle = "Manage accounts",
            shellState = shellState
        ) {
            WalletScreen(
                onNavigateToAddWallet = { navigator.navigateSub(Screen.AddWallet.route) },
                onNavigateToWalletDetail = { id -> navigator.navigateSub(Screen.WalletDetail.createRoute(id)) },
                onNavigateToAllActivity = { navigator.navigateSub(Screen.WalletActivity.route) },
            )
        }
    }

    composable(
        Screen.WalletDetail.route,
        arguments = listOf(navArgument("walletId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        WalletDetailScreen(
            onBackClick = { navigator.back() },
            onViewAllTransactions = { id -> navigator.navigateSub(Screen.WalletTransactions.createRoute(id)) }
        )
    }

    composable(
        Screen.WalletTransactions.route,
        arguments = listOf(navArgument("walletId") { type = NavType.LongType }),
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        WalletTransactionsScreen(onBack = { navigator.back() })
    }

    composable(
        Screen.WalletActivity.route,
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        WalletActivityScreen(onBack = { navigator.back() })
    }

    composable(
        Screen.Transfer.route,
        enterTransition = { NavTransitions.pushEnter },
        exitTransition = { NavTransitions.pushExit },
        popEnterTransition = { NavTransitions.popEnter },
        popExitTransition = { NavTransitions.popExit }
    ) {
        TransferScreen(onBack = { navigator.back() })
    }

    composable(
        Screen.AddTransaction.route,
        arguments = listOf(navArgument("type") { type = NavType.StringType }),
        enterTransition = { NavTransitions.modalEnter },
        exitTransition = { NavTransitions.modalExit },
        popEnterTransition = { NavTransitions.fadeEnter },
        popExitTransition = { NavTransitions.modalExit }
    ) { entry ->
        AddTransactionScreen(
            type = entry.arguments?.getString("type") ?: "expense",
            onBack = { navigator.back() }
        )
    }

    composable(
        Screen.AddWallet.route,
        enterTransition = { NavTransitions.modalEnter },
        exitTransition = { NavTransitions.modalExit },
        popEnterTransition = { NavTransitions.fadeEnter },
        popExitTransition = { NavTransitions.modalExit }
    ) {
        AddWalletScreen(onBack = { navigator.back() })
    }
}
