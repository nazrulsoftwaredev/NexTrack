package com.nazrul.nextrack.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    // Bottom Nav
    object Dashboard : Screen("dashboard", "Home", Icons.Default.Dashboard)
    object Analytics : Screen("analytics", "Analytics", Icons.Default.BarChart)
    object Calendar : Screen("calendar", "Calendar", Icons.Default.CalendarMonth)
    object Network : Screen("network", "Network", Icons.Default.People)

    // Other Screens / Hub Items
    object Timeline : Screen("timeline", "Timeline", Icons.Default.History)
    object Wallets : Screen("wallets", "Wallets", Icons.Default.AccountBalanceWallet)
    object Work : Screen("work", "Works", Icons.Default.BusinessCenter)
    object Goals : Screen("goals", "Goals", Icons.Default.Star)
    object Dues : Screen("dues", "Dues", Icons.Default.Flag)
    object Backup : Screen("backup", "Backup", Icons.Default.Backup)

    // Details
    object WalletDetail : Screen("wallet_detail/{walletId}", "Wallet Details", Icons.Default.AccountBalanceWallet) {
        fun createRoute(walletId: Long) = "wallet_detail/$walletId"
    }

    object WalletTransactions : Screen("wallet_transactions/{walletId}", "Transaction History", Icons.Default.History) {
        fun createRoute(walletId: Long) = "wallet_transactions/$walletId"
    }

    object DueDetails : Screen("due_details/{dueId}", "Due Details", Icons.Default.Flag) {
        fun createRoute(dueId: Long) = "due_details/$dueId"
    }

    object PersonDues : Screen("person_dues/{personId}/{dueType}", "Person Dues", Icons.Default.Person) {
        fun createRoute(personId: Long, dueType: String) = "person_dues/$personId/$dueType"
    }

    object DueItemsHistory : Screen("due_items_history/{dueId}", "Item History", Icons.Default.List) {
        fun createRoute(dueId: Long) = "due_items_history/$dueId"
    }

    object EditDue : Screen("edit_due/{dueId}", "Edit Due", Icons.Default.Edit) {
        fun createRoute(dueId: Long) = "edit_due/$dueId"
    }

    object GoalDetails : Screen("goal_details/{goalId}", "Goal Details", Icons.Default.Star) {
        fun createRoute(goalId: Long) = "goal_details/$goalId"
    }

    object Transfer : Screen("transfer", "Transfer", Icons.Default.SwapHoriz)
    object WalletActivity : Screen("wallet_activity", "Activity", Icons.Default.Receipt)

    // Modal routes
    object AddWork : Screen("add_work/{date}", "New Project", Icons.Default.Add) {
        fun createRoute(date: Long) = "add_work/$date"
    }

    object AddTransaction : Screen("add_transaction/{type}", "Add Transaction", Icons.Default.Add) {
        fun createRoute(type: String) = "add_transaction/$type"
    }

    object AddWallet : Screen("add_wallet", "Add Wallet", Icons.Default.Add)
    object AddDue : Screen("add_due", "Add Due", Icons.Default.Add)
    object AddReceivable : Screen("add_receivable", "New Receivable", Icons.Default.Add)
    object AddPayable : Screen("add_payable", "New Payable", Icons.Default.Add)
    object AddNetworkEntity : Screen("add_network_entity", "Add Contact", Icons.Default.Add)
    object EditNetworkEntity : Screen("edit_network_entity/{memberId}", "Edit Contact", Icons.Default.Edit) {
        fun createRoute(memberId: Long) = "edit_network_entity/$memberId"
    }
    object MemberDetails : Screen("member_details/{memberId}", "Member Details", Icons.Default.Person) {
        fun createRoute(memberId: Long) = "member_details/$memberId"
    }

    object SmsDebug : Screen("sms_debug", "SMS Debug", Icons.Default.BugReport)

    object ProjectDetails : Screen("project_details/{projectId}", "Project Progress", Icons.Default.Route) {
        fun createRoute(projectId: Long) = "project_details/$projectId"
    }

    object EditProject : Screen("edit_project/{projectId}", "Edit Project", Icons.Default.Edit) {
        fun createRoute(projectId: Long) = "edit_project/$projectId"
    }

    object FinishProject : Screen("finish_project/{projectId}", "Finish Project", Icons.Default.CheckCircle) {
        fun createRoute(projectId: Long) = "finish_project/$projectId"
    }

    object Items : Screen("items", "Items", Icons.Default.Inventory2)
    object AllProjects : Screen("all_projects?status={status}&fromDate={fromDate}&toDate={toDate}", "All Projects", Icons.Default.BusinessCenter) {
        fun createRoute(status: String? = null, fromDate: Long? = null, toDate: Long? = null): String {
            val params = mutableListOf<String>()
            if (status != null) params.add("status=$status")
            if (fromDate != null) params.add("fromDate=$fromDate")
            if (toDate != null) params.add("toDate=$toDate")
            return if (params.isEmpty()) "all_projects" else "all_projects?" + params.joinToString("&")
        }
    }
    object AllGoals : Screen("all_goals", "All Goals", Icons.Default.Star)
    object WorkflowSettings : Screen("workflow_settings", "Workflows", Icons.Default.Route)
    object Profile : Screen("profile", "Profile", Icons.Default.Person)
    object Settings : Screen("settings", "Setting", Icons.Default.Settings)
    object NotificationSettings : Screen("notification_settings", "Notifications", Icons.Default.Notifications)
    object NotificationPreferences : Screen("notification_preferences", "Notification Settings", Icons.Default.Settings)
    object SmsSettings : Screen("sms_settings", "SMS Automation", Icons.Default.Sms)
    object DataSettings : Screen("data_settings", "Data & Storage", Icons.Default.Storage)
    object AppearanceSettings : Screen("appearance_settings", "Appearance", Icons.Default.Palette)
    object AboutSettings : Screen("about_settings", "About", Icons.Default.Info)
    object SmsTest : Screen("sms_test", "SMS Test", Icons.Default.BugReport)
    object QuickDueSettings : Screen("quick_due_settings", "Quick Due Settings", Icons.Default.Flag)
}

val bottomNavItems = listOf(
    Screen.Dashboard,
    Screen.Wallets,
    Screen.Work,
    Screen.Network,
    Screen.Calendar
)

val profileHubItems = listOf(
    Screen.Analytics,
    Screen.Timeline,
    Screen.Goals,
    Screen.Dues,
    Screen.Settings
)
