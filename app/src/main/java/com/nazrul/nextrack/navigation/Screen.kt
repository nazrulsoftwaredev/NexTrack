package com.nazrul.nextrack.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    // Bottom Nav (New)
    object Dashboard : Screen("dashboard", "Home", Icons.Default.Dashboard)
    object Analytics : Screen("analytics", "Analytics", Icons.Default.BarChart)
    object Timeline : Screen("timeline", "Timeline", Icons.Default.History)
    object Calendar : Screen("calendar", "Calendar", Icons.Default.CalendarMonth)

    // Other Screens / Hub Items
    object Wallets : Screen("wallets", "Money", Icons.Default.AccountBalanceWallet)
    object Work : Screen("work", "Work", Icons.Default.Work)
    object Goals : Screen("goals", "Goals", Icons.Default.Star)
    object Dues : Screen("dues", "Dues", Icons.Default.Flag)
    object Network : Screen("network", "My Network", Icons.Default.People)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    object Backup : Screen("backup", "Backup", Icons.Default.Backup)

    // Details
    object DueDetails : Screen("due_details/{dueId}", "Due Details", Icons.Default.Flag) {
        fun createRoute(dueId: Long) = "due_details/$dueId"
    }

    object GoalDetails : Screen("goal_details/{goalId}", "Goal Details", Icons.Default.Star) {
        fun createRoute(goalId: Long) = "goal_details/$goalId"
    }

    object Transfer : Screen("transfer", "Transfer", Icons.Default.SwapHoriz)

    // Modal routes
    object AddWork : Screen("add_work/{date}", "Add Work", Icons.Default.Add) {
        fun createRoute(date: Long) = "add_work/$date"
    }

    object AddTransaction : Screen("add_transaction/{type}", "Add Transaction", Icons.Default.Add) {
        fun createRoute(type: String) = "add_transaction/$type"
    }

    object AddWallet : Screen("add_wallet", "Add Wallet", Icons.Default.Add)
    object AddDue : Screen("add_due", "Add Due", Icons.Default.Add)
    object AddNetworkEntity : Screen("add_network_entity", "Add Contact", Icons.Default.Add)
}

val bottomNavItems = listOf(
    Screen.Dashboard,
    Screen.Analytics,
    Screen.Timeline,
    Screen.Calendar
)

val profileHubItems = listOf(
    Screen.Wallets,
    Screen.Work,
    Screen.Goals,
    Screen.Dues,
    Screen.Network,
    Screen.Settings,
    Screen.Backup
)
