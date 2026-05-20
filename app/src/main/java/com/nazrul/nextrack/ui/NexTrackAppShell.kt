package com.nazrul.nextrack.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.*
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
import androidx.hilt.navigation.compose.hiltViewModel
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
import com.nazrul.nextrack.features.common.*
import com.nazrul.nextrack.features.dashboard.DashboardScreen
import com.nazrul.nextrack.features.due.DueDetailsScreen
import com.nazrul.nextrack.features.due.PersonDuesScreen
import com.nazrul.nextrack.features.due.DueItemsHistoryScreen
import com.nazrul.nextrack.features.due.DueScreen
import com.nazrul.nextrack.features.due.DueViewModel
import com.nazrul.nextrack.features.goals.GoalDetailsScreen
import com.nazrul.nextrack.features.goals.GoalsScreen
import com.nazrul.nextrack.features.network.AddNetworkEntityScreen
import com.nazrul.nextrack.features.network.EditNetworkEntityScreen
import com.nazrul.nextrack.features.network.MemberDetailsScreen
import com.nazrul.nextrack.features.network.NetworkScreen
import com.nazrul.nextrack.features.timeline.TimelineScreen
import com.nazrul.nextrack.features.transaction.AddTransactionScreen
import com.nazrul.nextrack.features.transfer.TransferScreen
import com.nazrul.nextrack.features.wallet.AddWalletScreen
import com.nazrul.nextrack.features.wallet.WalletScreen
import com.nazrul.nextrack.features.wallet.detail.WalletDetailScreen
import com.nazrul.nextrack.features.work.AddWorkScreen
import com.nazrul.nextrack.features.work.WorkScreen
import com.nazrul.nextrack.features.work.details.ProjectDetailsScreen
import com.nazrul.nextrack.features.work.workflow.WorkflowSettingsScreen
import com.nazrul.nextrack.features.items.ItemsScreenState
import com.nazrul.nextrack.navigation.*

@Composable
fun NexTrackAppShell(
    userName: String = "User",
    userEmail: String = "",
    userPhotoUrl: String? = null,
    onLogout: () -> Unit = {},
    startDestination: String? = null
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var activeModal by remember { mutableStateOf<AppModal>(AppModal.None) }
    
    val dueViewModel: DueViewModel = hiltViewModel(viewModelStoreOwner = LocalActivity.current as ComponentActivity)

    val userInitials = userName.split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("")

    // Navigate to deep link destination on first composition
    LaunchedEffect(startDestination) {
        if (startDestination != null && startDestination != "dashboard") {
            navController.navigate(startDestination) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
            }
        }
    }

    val topLevelRoutes = remember { bottomNavItems.map { it.route } + profileHubItems.map { it.route } }
    val showBottomBar = currentRoute in topLevelRoutes

    when (activeModal) {
        AppModal.ProfileHub -> ProfileHubSheet(
            userName = userName,
            userEmail = userEmail,
            userInitials = userInitials,
            onDismiss = { activeModal = AppModal.None },
            onItemClick = { screen ->
                activeModal = AppModal.None
                navController.navigate(screen.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true; restoreState = true
                }
            },
            onLogout = { activeModal = AppModal.None; onLogout() }
        )
        AppModal.QuickActions -> QuickActionsSheet(
            onDismiss = { activeModal = AppModal.None },
            onActionClick = { route -> activeModal = AppModal.None; navController.navigate(route) }
        )
        AppModal.None -> {}
    }

    Box(modifier = Modifier.fillMaxSize().background(Neutral900)) {
        NexTrackScaffold(
            topBar = {},
            bottomBar = {
                if (showBottomBar) {
                    val centerIcon = when (currentRoute) {
                        Screen.Dashboard.route -> Icons.Default.Add
                        Screen.Analytics.route -> Icons.Default.BarChart
                        Screen.Calendar.route -> Icons.Default.NoteAdd
                        Screen.Network.route -> Icons.Default.PersonAdd
                        Screen.Wallets.route -> Icons.Default.AccountBalanceWallet
                        Screen.Work.route -> Icons.Default.BusinessCenter
                        Screen.Goals.route -> Icons.Default.Star
                        Screen.Dues.route -> Icons.Default.Flag
                        Screen.Timeline.route -> Icons.Default.History
                        else -> Icons.Default.Add
                    }
                    FloatingBottomBar(
                        items = bottomNavItems.map { NavigationItem(it.route, it.icon, it.title) },
                        currentRoute = currentRoute,
                        centerIcon = centerIcon,
                        onItemClick = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true; restoreState = true
                            }
                        },
                        onCenterClick = {
                            when (currentRoute) {
                                Screen.Dashboard.route -> activeModal = AppModal.QuickActions
                                Screen.Calendar.route -> navController.navigate(Screen.AddWork.createRoute(System.currentTimeMillis()))
                                Screen.Network.route -> navController.navigate(Screen.AddNetworkEntity.route)
                                Screen.Wallets.route -> navController.navigate(Screen.AddWallet.route)
                                Screen.Work.route -> navController.navigate(Screen.AddWork.createRoute(System.currentTimeMillis()))
                                Screen.Goals.route -> activeModal = AppModal.QuickActions
                                Screen.Dues.route -> dueViewModel.triggerAdd()
                                Screen.Items.route -> ItemsScreenState.onAddClick?.invoke() ?: run { activeModal = AppModal.QuickActions }
                                else -> activeModal = AppModal.QuickActions
                            }
                        }
                    )
                }
            }
        ) { _ ->
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { Animations.fadeEnter },
                exitTransition = { Animations.fadeExit },
                popEnterTransition = { Animations.fadeEnter },
                popExitTransition = { Animations.fadeExit }
            ) {
                // Bottom Nav
                composable(Screen.Dashboard.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(title = "Dashboard", subtitle = "Overview", userInitials = userInitials, userPhotoUrl = userPhotoUrl, onProfileClick = { activeModal = AppModal.ProfileHub })
                        DashboardScreen(
                            onNavigateToGoals = { navController.navigate(Screen.Goals.route) },
                            onNavigateToWork = { navController.navigate(Screen.Work.route) },
                            onNavigateToAddWork = { date -> navController.navigate(Screen.AddWork.createRoute(date)) },
                            onNavigateToWorkDetails = { id -> navController.navigate(Screen.ProjectDetails.createRoute(id)) },
                            onNavigateToGoalDetails = { id -> navController.navigate(Screen.GoalDetails.createRoute(id)) },
                            onNavigateToAddTransaction = { type -> navController.navigate(Screen.AddTransaction.createRoute(type)) },
                            onNavigateToTransfer = { navController.navigate(Screen.Transfer.route) },
                            onNavigateToAddDue = { navController.navigate(Screen.Dues.route) },
                            onNavigateToDueDetails = { id -> navController.navigate(Screen.DueDetails.createRoute(id)) },
                            onNavigateToAddWallet = { navController.navigate(Screen.AddWallet.route) },
                            onNavigateToTimeline = { navController.navigate(Screen.Timeline.route) },
                            onNavigateToDues = { navController.navigate(Screen.Dues.route) },
                            onNavigateToWallets = { navController.navigate(Screen.Wallets.route) },
                            onProfileClick = { activeModal = AppModal.ProfileHub }
                        )
                    }
                }
                composable(Screen.Analytics.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(title = "Analytics", subtitle = "Financial insights", onProfileClick = { activeModal = AppModal.ProfileHub }, userInitials = userInitials, userPhotoUrl = userPhotoUrl)
                        AnalyticsScreen()
                    }
                }
                composable(Screen.Timeline.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(title = "Timeline", subtitle = "Activity history", onProfileClick = { activeModal = AppModal.ProfileHub }, userInitials = userInitials, userPhotoUrl = userPhotoUrl)
                        TimelineScreen()
                    }
                }
                composable(Screen.Calendar.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(title = "Calendar", subtitle = "Schedule view", onProfileClick = { activeModal = AppModal.ProfileHub }, userInitials = userInitials, userPhotoUrl = userPhotoUrl)
                        CalendarScreen(
                            onAddWorkLog = { date -> navController.navigate(Screen.AddWork.createRoute(date)) },
                            onOpenLog = { id -> navController.navigate(Screen.ProjectDetails.createRoute(id)) }
                        )
                    }
                }

                // Profile Hub
                composable(Screen.Wallets.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(title = "Wallets", subtitle = "Manage accounts", onProfileClick = { activeModal = AppModal.ProfileHub }, userInitials = userInitials, userPhotoUrl = userPhotoUrl)
                        WalletScreen(
                            onNavigateToAddWallet = { navController.navigate(Screen.AddWallet.route) },
                            onNavigateToWalletDetail = { id -> navController.navigate(Screen.WalletDetail.createRoute(id)) },
                            onNavigateToAllActivity = { navController.navigate(Screen.WalletActivity.route) }
                        )
                    }
                }
                composable(Screen.Work.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(
                            title = "Projects",
                            subtitle = "Track operations",
                            onProfileClick = { activeModal = AppModal.ProfileHub },
                            userInitials = userInitials,
                            userPhotoUrl = userPhotoUrl,
                            actions = {
                                IconButton(onClick = { navController.navigate(Screen.WorkflowSettings.route) }) {
                                    Icon(Icons.Default.Settings, "Workflow Settings", tint = Neutral300)
                                }
                            }
                        )
                        WorkScreen(
                            onNavigateToAddWork = { date -> navController.navigate(Screen.AddWork.createRoute(date)) },
                            onNavigateToProjectDetails = { id -> navController.navigate(Screen.ProjectDetails.createRoute(id)) }
                        )
                    }
                }
                composable(Screen.WorkflowSettings.route) {
                    WorkflowSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    Screen.ProjectDetails.route,
                    arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) {
                    ProjectDetailsScreen(onBack = { navController.popBackStack() }, onNavigateToEdit = { id -> navController.navigate(Screen.EditProject.createRoute(id)) })
                }
                composable(
                    Screen.EditProject.route,
                    arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) {
                    com.nazrul.nextrack.features.work.details.EditProjectScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.Goals.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(title = "Goals", subtitle = "Savings targets", onProfileClick = { activeModal = AppModal.ProfileHub }, userInitials = userInitials, userPhotoUrl = userPhotoUrl)
                        GoalsScreen()
                    }
                }
                composable(Screen.Dues.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(title = "Dues", subtitle = "Receivables & payables", onProfileClick = { activeModal = AppModal.ProfileHub }, userInitials = userInitials, userPhotoUrl = userPhotoUrl)
                        DueScreen(
                            onNavigateToDetails = { id -> navController.navigate(Screen.DueDetails.createRoute(id)) },
                            onNavigateToPersonDues = { personId, dueType -> navController.navigate(Screen.PersonDues.createRoute(personId, dueType)) }
                        )
                    }
                }
                composable(Screen.Network.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(title = "Network", subtitle = "Contacts & clients", onProfileClick = { activeModal = AppModal.ProfileHub }, userInitials = userInitials, userPhotoUrl = userPhotoUrl)
                        NetworkScreen(
                            onNavigateToAddNetworkEntity = { navController.navigate(Screen.AddNetworkEntity.route) },
                            onNavigateToMemberDetails = { id -> navController.navigate(Screen.MemberDetails.createRoute(id)) }
                        )
                    }
                }
                composable(Screen.Backup.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(title = "Backup", subtitle = "Data management", onProfileClick = { activeModal = AppModal.ProfileHub }, userInitials = userInitials, userPhotoUrl = userPhotoUrl)
                        BackupScreen(onNavigateToSmsDebug = { navController.navigate(Screen.SmsDebug.route) })
                    }
                }

                composable(Screen.Items.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(title = "Items", subtitle = "Quick-add presets", onProfileClick = { activeModal = AppModal.ProfileHub }, userInitials = userInitials, userPhotoUrl = userPhotoUrl)
                        com.nazrul.nextrack.features.items.ItemsScreen()
                    }
                }

                composable(Screen.Profile.route) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(title = "Profile", subtitle = "Account settings", onProfileClick = { activeModal = AppModal.ProfileHub }, userInitials = userInitials, userPhotoUrl = userPhotoUrl)
                        com.nazrul.nextrack.features.profile.ProfileScreen(
                            onAccountDeleted = { onLogout() }
                        )
                    }
                }

                // Detail Screens
                composable(
                    Screen.DueDetails.route,
                    arguments = listOf(navArgument("dueId") { type = NavType.LongType }),
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) {
                    DueDetailsScreen(
                        onBack = { navController.popBackStack() },
                        onNavigateToAllItems = { id -> navController.navigate(Screen.DueItemsHistory.createRoute(id)) }
                    )
                }
                composable(
                    Screen.PersonDues.route,
                    arguments = listOf(
                        navArgument("personId") { type = NavType.LongType },
                        navArgument("dueType") { type = NavType.StringType }
                    ),
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) {
                    PersonDuesScreen(
                        onBack = { navController.popBackStack() },
                        onNavigateToDueDetails = { id -> navController.navigate(Screen.DueDetails.createRoute(id)) }
                    )
                }
                composable(
                    Screen.DueItemsHistory.route,
                    arguments = listOf(navArgument("dueId") { type = NavType.LongType }),
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) {
                    DueItemsHistoryScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    Screen.SmsDebug.route,
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) {
                    com.nazrul.nextrack.features.debug.SmsDebugScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    Screen.GoalDetails.route,
                    arguments = listOf(navArgument("goalId") { type = NavType.LongType }),
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) {
                    GoalDetailsScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    Screen.MemberDetails.route,
                    arguments = listOf(navArgument("memberId") { type = NavType.LongType }),
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) {
                    MemberDetailsScreen(
                        onBack = { navController.popBackStack() },
                        onEdit = { memberId -> navController.navigate(Screen.EditNetworkEntity.createRoute(memberId)) },
                        onNavigateToDueDetails = { dueId -> navController.navigate(Screen.DueDetails.createRoute(dueId)) }
                    )
                }
                composable(
                    Screen.EditNetworkEntity.route,
                    arguments = listOf(navArgument("memberId") { type = NavType.LongType }),
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) {
                    EditNetworkEntityScreen(
                        onBack = { navController.popBackStack() },
                        onDeleted = {
                            navController.popBackStack(Screen.Network.route, inclusive = false)
                        }
                    )
                }
                composable(
                    Screen.Transfer.route,
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) { TransferScreen(onBack = { navController.popBackStack() }) }

                composable(
                    Screen.WalletActivity.route,
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) { com.nazrul.nextrack.features.wallet.WalletActivityScreen(onBack = { navController.popBackStack() }) }

                composable(
                    Screen.WalletActivity.route,
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) { com.nazrul.nextrack.features.wallet.WalletActivityScreen(onBack = { navController.popBackStack() }) }

                composable(
                    Screen.WalletDetail.route,
                    arguments = listOf(navArgument("walletId") { type = NavType.LongType }),
                    enterTransition = { Animations.slideInFromRight },
                    exitTransition = { Animations.slideOutToRight },
                    popEnterTransition = { Animations.slideInFromLeft },
                    popExitTransition = { Animations.slideOutToRight }
                ) {
                    WalletDetailScreen(onBackClick = { navController.popBackStack() })
                }

                // Add Screens
                composable(
                    Screen.AddTransaction.route,
                    arguments = listOf(navArgument("type") { type = NavType.StringType }),
                    enterTransition = { Animations.slideUpEnter },
                    exitTransition = { Animations.slideUpExit },
                    popEnterTransition = { Animations.fadeEnter },
                    popExitTransition = { Animations.slideUpExit }
                ) { entry ->
                    AddTransactionScreen(type = entry.arguments?.getString("type") ?: "expense", onBack = { navController.popBackStack() })
                }
                composable(
                    Screen.AddWork.route,
                    arguments = listOf(navArgument("date") { type = NavType.LongType }),
                    enterTransition = { Animations.slideUpEnter },
                    exitTransition = { Animations.slideUpExit },
                    popEnterTransition = { Animations.fadeEnter },
                    popExitTransition = { Animations.slideUpExit }
                ) { entry ->
                    AddWorkScreen(date = entry.arguments?.getLong("date") ?: System.currentTimeMillis(), onBack = { navController.popBackStack() })
                }
                composable(
                    Screen.AddWallet.route,
                    enterTransition = { Animations.slideUpEnter },
                    exitTransition = { Animations.slideUpExit },
                    popEnterTransition = { Animations.fadeEnter },
                    popExitTransition = { Animations.slideUpExit }
                ) { AddWalletScreen(onBack = { navController.popBackStack() }) }
                composable(
                    Screen.AddDue.route,
                    enterTransition = { Animations.slideUpEnter },
                    exitTransition = { Animations.slideUpExit },
                    popEnterTransition = { Animations.fadeEnter },
                    popExitTransition = { Animations.slideUpExit }
                ) {
                    Column(Modifier.fillMaxSize()) {
                        AppTopBar(
                            title = "New Due",
                            navigationIcon = {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(Icons.Default.Close, "Close")
                                }
                            }
                        )
                        DueScreen(
                            onNavigateToDetails = { id -> navController.navigate(Screen.DueDetails.createRoute(id)) },
                            onNavigateToPersonDues = { personId, dueType -> navController.navigate(Screen.PersonDues.createRoute(personId, dueType)) },
                            initiallyShowAddDialog = true
                        )
                    }
                }
                composable(
                    Screen.AddNetworkEntity.route,
                    enterTransition = { Animations.slideUpEnter },
                    exitTransition = { Animations.slideUpExit },
                    popEnterTransition = { Animations.fadeEnter },
                    popExitTransition = { Animations.slideUpExit }
                ) { AddNetworkEntityScreen(onBack = { navController.popBackStack() }) }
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
                QuickActionCard("Project", Icons.Default.BusinessCenter, Accent400, Modifier.weight(1f)) { onActionClick(Screen.AddWork.createRoute(System.currentTimeMillis())) }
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
fun ProfileHubSheet(
    userName: String,
    userEmail: String,
    userInitials: String,
    onDismiss: () -> Unit,
    onItemClick: (Screen) -> Unit,
    onLogout: () -> Unit
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Primary500.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                    Text(userInitials, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Primary500)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(userName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
                    Text(userEmail, style = MaterialTheme.typography.bodySmall, color = Neutral400)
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
            Surface(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(NexTheme.radius.sm),
                color = Color(0xFFE53935).copy(alpha = 0.1f)
            ) {
                Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.Logout, null, tint = Color(0xFFE53935), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Logout", style = MaterialTheme.typography.titleSmall, color = Color(0xFFE53935), fontWeight = FontWeight.Medium)
                }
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
