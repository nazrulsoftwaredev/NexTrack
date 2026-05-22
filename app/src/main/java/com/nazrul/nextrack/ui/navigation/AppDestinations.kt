package com.nazrul.nextrack.ui.navigation

sealed interface AppRoute {
    val route: String
}

sealed class WalletRoute(override val route: String) : AppRoute {
    object Wallets : WalletRoute("wallets")
    object AddWallet : WalletRoute("wallets/add")
    object Activity : WalletRoute("wallets/activity")
    data class Details(val walletId: Long) : WalletRoute("wallet_detail/$walletId")
}

sealed class WorkRoute(override val route: String) : AppRoute {
    object Projects : WorkRoute("work")
    data class Details(val projectId: Long) : WorkRoute("project_details/$projectId")
    data class Edit(val projectId: Long) : WorkRoute("edit_project/$projectId")
    data class AddWork(val date: Long) : WorkRoute("add_work/$date")
    object Settings : WorkRoute("workflow_settings")
}

// Add more as needed or keep it simple for now and expand during modularization
