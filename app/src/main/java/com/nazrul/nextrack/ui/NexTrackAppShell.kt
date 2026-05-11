package com.nazrul.nextrack.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.analytics.AnalyticsScreen
import com.nazrul.nextrack.features.backup.BackupScreen
import com.nazrul.nextrack.features.calendar.CalendarScreen
import com.nazrul.nextrack.features.dashboard.DashboardScreen
import com.nazrul.nextrack.features.due.DueDetailsScreen
import com.nazrul.nextrack.features.due.DueScreen
import com.nazrul.nextrack.features.goals.GoalDetailsScreen
import com.nazrul.nextrack.features.goals.GoalsScreen
import com.nazrul.nextrack.features.network.AddNetworkEntityScreen
import com.nazrul.nextrack.features.network.MemberDetailsScreen
import com.nazrul.nextrack.features.network.NetworkScreen
import com.nazrul.nextrack.features.timeline.TimelineScreen
import com.nazrul.nextrack.features.transaction.AddTransactionScreen
import com.nazrul.nextrack.features.transfer.TransferScreen
import com.nazrul.nextrack.features.wallet.AddWalletScreen
import com.nazrul.nextrack.features.wallet.WalletScreen
import com.nazrul.nextrack.features.work.AddWorkScreen
import com.nazrul.nextrack.features.work.WorkScreen
import com.nazrul.nextrack.navigation.*

@Composable
fun NexTrackAppShell() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var activeModal by remember { mutableStateOf<AppModal>(AppModal.None) }

    val topLevelRoutes = remember { bottomNavItems.map { it.route } + profileHubItems.map { it.route } }
    val showBottomBar = currentRoute in topLevelRoutes

    when (activeModal) {
        AppModal.ProfileHub -> ProfileHubSheet(
            onDismiss = { activeModal = AppModal.None },
            onItemClick = { screen ->
                activeModal = AppModal.None
                navController.navigate(screen.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true; restoreState = true
                }
            }
        )
        AppModal.QuickActions -> QuickActionsSheet(
            onDismiss = { activeModal = AppModal.None },
            onActionClick = { route -> activeModal = AppModal.None; navController.navigate(route) }
        )
        AppModal.None -> {}
    }

    Box(modifier = Modifier.fillMaxSize().background(Neutral900)) {
        NexTrackScaffold(
            topBar = {
                // Show top bar on ALL top-level screens EXCEPT Dashboard
                when (currentRoute) {
                    Screen.Analytics.route -> AppTopBar(title = "Analytics", subtitle = "Financial insights", onProfileClick = { activeModal = AppModal.ProfileHub })
                    Screen.Timeline.route -> AppTopBar(title = "Timeline", subtitle = "Activity history", onProfileClick = { activeModal = AppModal.ProfileHub })
                    Screen.Calendar.route -> AppTopBar(title = "Calendar", subtitle = "Schedule view", onProfileClick = { activeModal = AppModal.ProfileHub })
                    Screen.Wallets.route -> AppTopBar(title = "Wallets", subtitle = "Manage accounts", onProfileClick = { activeModal = AppModal.ProfileHub })
                    Screen.Work.route -> AppTopBar(title = "Work", subtitle = "Track projects", onProfileClick = { activeModal = AppModal.ProfileHub })
                    Screen.Goals.route -> AppTopBar(title = "Goals", subtitle = "Savings targets", onProfileClick = { activeModal = AppModal.ProfileHub })
                    Screen.Dues.route -> AppTopBar(title = "Dues", subtitle = "Receivables & payables", onProfileClick = { activeModal = AppModal.ProfileHub })
                    Screen.Network.route -> AppTopBar(title = "Network", subtitle = "Contacts & clients", onProfileClick = { activeModal = AppModal.ProfileHub })
                    Screen.Settings.route -> AppTopBar(title = "Settings", onProfileClick = { activeModal = AppModal.ProfileHub })
                    Screen.Backup.route -> AppTopBar(title = "Backup", subtitle = "Data management", onProfileClick = { activeModal = AppModal.ProfileHub })
                    else -> {} // Detail/Add screens handle their own top bar
                }
            },
            bottomBar = {
                if (showBottomBar) {
                    FloatingBottomBar(
                        items = bottomNavItems.map { NavigationItem(it.route, it.icon, it.title) },
                        currentRoute = currentRoute,
                        onItemClick = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true; restoreState = true
                            }
                        },
                        onCenterClick = { activeModal = AppModal.QuickActions }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = if (currentRoute == Screen.Dashboard.route) 0.dp else innerPadding.calculateTopPadding()),
                enterTransition = { fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) },
                exitTransition = { fadeOut(spring(stiffness = Spring.StiffnessMediumLow)) },
                popEnterTransition = { fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) },
                popExitTransition = { fadeOut(spring(stiffness = Spring.StiffnessMediumLow)) }
            ) {
                // Bottom Nav
                composable(Screen.Dashboard.route) {
                    DashboardScreen(
                        onNavigateToGoals = { navController.navigate(Screen.Goals.route) },
                        onNavigateToGoalDetails = { id -> navController.navigate(Screen.GoalDetails.createRoute(id)) },
                        onNavigateToAddTransaction = { type -> navController.navigate(Screen.AddTransaction.createRoute(type)) },
                        onNavigateToAddDue = { navController.navigate(Screen.AddDue.route) },
                        onNavigateToAddWallet = { navController.navigate(Screen.AddWallet.route) },
                        onProfileClick = { activeModal = AppModal.ProfileHub }
                    )
                }
                composable(Screen.Analytics.route) { AnalyticsScreen() }
                composable(Screen.Timeline.route) { TimelineScreen() }
                composable(Screen.Calendar.route) {
                    CalendarScreen(
                        onAddWorkLog = { activeModal = AppModal.QuickActions },
                        onOpenLog = { /* navigate to details if implemented */ }
                    )
                }

                // Profile Hub
                composable(Screen.Wallets.route) { WalletScreen(onNavigateToAddWallet = { navController.navigate(Screen.AddWallet.route) }) }
                composable(Screen.Work.route) { WorkScreen(onNavigateToAddWork = { date -> navController.navigate(Screen.AddWork.createRoute(date)) }) }
                composable(Screen.Goals.route) { GoalsScreen() }
                composable(Screen.Dues.route) { DueScreen(onNavigateToDetails = { id -> navController.navigate(Screen.DueDetails.createRoute(id)) }) }
                composable(Screen.Network.route) { 
                    NetworkScreen(
                        onNavigateToAddNetworkEntity = { navController.navigate(Screen.AddNetworkEntity.route) },
                        onNavigateToRequest = { /* Handle request navigation */ },
                        onNavigateToSettlement = { /* Handle settlement navigation */ },
                        onNavigateToReminders = { /* Handle reminders navigation */ },
                        onNavigateToMemberDetails = { id -> navController.navigate(Screen.MemberDetails.createRoute(id)) }
                    )
                }
                composable(Screen.Settings.route) { Text("Settings", color = Neutral100, modifier = Modifier.padding(20.dp)) }
                composable(Screen.Backup.route) { BackupScreen() }

                // Detail Screens
                composable(Screen.DueDetails.route, arguments = listOf(navArgument("dueId") { type = NavType.LongType })) {
                    DueDetailsScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.GoalDetails.route, arguments = listOf(navArgument("goalId") { type = NavType.LongType })) {
                    GoalDetailsScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.MemberDetails.route, arguments = listOf(navArgument("memberId") { type = NavType.LongType })) {
                    MemberDetailsScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.Transfer.route) { TransferScreen(onBack = { navController.popBackStack() }) }

                // Add Screens
                composable(Screen.AddTransaction.route, arguments = listOf(navArgument("type") { type = NavType.StringType })) { entry ->
                    AddTransactionScreen(type = entry.arguments?.getString("type") ?: "expense", onBack = { navController.popBackStack() })
                }
                composable(Screen.AddWork.route, arguments = listOf(navArgument("date") { type = NavType.LongType })) { entry ->
                    AddWorkScreen(date = entry.arguments?.getLong("date") ?: System.currentTimeMillis(), onBack = { navController.popBackStack() })
                }
                composable(Screen.AddWallet.route) { AddWalletScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.AddDue.route) { DueScreen(onNavigateToDetails = { id -> navController.navigate(Screen.DueDetails.createRoute(id)) }) }
                composable(Screen.AddNetworkEntity.route) { AddNetworkEntityScreen(onBack = { navController.popBackStack() }) }
            }
        }
    }
}

// ─── Quick Actions Sheet ────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionsSheet(onDismiss: () -> Unit, onActionClick: (String) -> Unit) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Create New", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Neutral100)
                Surface(onClick = onDismiss, shape = CircleShape, color = Neutral750) {
                    Icon(Icons.Default.Close, null, tint = Neutral400, modifier = Modifier.padding(8.dp).size(16.dp))
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard("Income", Icons.Default.ArrowDownward, Success400, Modifier.weight(1f)) { onActionClick(Screen.AddTransaction.createRoute("Income")) }
                QuickActionCard("Expense", Icons.Default.ArrowUpward, Error400, Modifier.weight(1f)) { onActionClick(Screen.AddTransaction.createRoute("Expense")) }
                QuickActionCard("Transfer", Icons.Default.SwapHoriz, Primary400, Modifier.weight(1f)) { onActionClick(Screen.Transfer.route) }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard("Work Log", Icons.Default.WorkHistory, Accent400, Modifier.weight(1f)) { onActionClick(Screen.AddWork.createRoute(System.currentTimeMillis())) }
                QuickActionCard("New Due", Icons.Default.Flag, Warning400, Modifier.weight(1f)) { onActionClick(Screen.AddDue.route) }
                QuickActionCard("Wallet", Icons.Default.AccountBalanceWallet, Primary300, Modifier.weight(1f)) { onActionClick(Screen.AddWallet.route) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuickActionCard(title: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.aspectRatio(1f), shape = RoundedCornerShape(NexTheme.radius.md), color = color.copy(alpha = 0.08f), border = BorderStroke(0.5.dp, color.copy(alpha = 0.12f))) {
        Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(40.dp).background(color.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Medium)
        }
    }
}

// ─── Profile Hub Sheet (Grid) ───────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileHubSheet(onDismiss: () -> Unit, onItemClick: (Screen) -> Unit) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Primary500.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                    Text("NI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Primary500)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Nazrul Islam", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
                    Text("Premium Member", style = MaterialTheme.typography.bodySmall, color = Neutral400)
                }
            }
            Spacer(Modifier.height(24.dp))
            val items = profileHubItems
            for (i in items.indices step 2) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileNavCard(items[i], Modifier.weight(1f)) { onItemClick(items[i]) }
                    if (i + 1 < items.size) ProfileNavCard(items[i + 1], Modifier.weight(1f)) { onItemClick(items[i + 1]) }
                    else Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProfileNavCard(screen: Screen, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.height(56.dp), shape = RoundedCornerShape(NexTheme.radius.sm), color = Neutral800) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(screen.icon, null, tint = Primary400, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(screen.title, style = MaterialTheme.typography.titleSmall, color = Neutral200, fontWeight = FontWeight.Medium)
        }
    }
}

sealed class AppModal {
    object None : AppModal()
    object ProfileHub : AppModal()
    object QuickActions : AppModal()
}
