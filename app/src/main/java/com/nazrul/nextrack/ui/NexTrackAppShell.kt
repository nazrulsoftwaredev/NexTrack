package com.nazrul.nextrack.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.Primary
import com.nazrul.nextrack.features.analytics.AnalyticsScreen
import com.nazrul.nextrack.features.backup.BackupScreen
import com.nazrul.nextrack.features.calendar.CalendarScreen
import com.nazrul.nextrack.features.dashboard.DashboardScreen
import com.nazrul.nextrack.features.due.DueScreen
import com.nazrul.nextrack.features.goals.GoalsScreen
import com.nazrul.nextrack.features.network.NetworkScreen
import com.nazrul.nextrack.features.timeline.TimelineScreen
import com.nazrul.nextrack.features.wallet.WalletScreen
import com.nazrul.nextrack.features.work.WorkScreen
import com.nazrul.nextrack.navigation.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexTrackAppShell() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    var activeModal by remember { mutableStateOf<AppModal>(AppModal.None) }

    // Modal Orchestration System
    when (val modal = activeModal) {
        AppModal.ProfileHub -> {
            ProfileHubSheet(
                onDismiss = { activeModal = AppModal.None },
                onItemClick = { screen ->
                    activeModal = AppModal.None
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
        AppModal.QuickActions -> {
            AddOptionsSheet(
                onDismiss = { activeModal = AppModal.None },
                onActionClick = { route ->
                    activeModal = AppModal.None
                    navController.navigate(route)
                }
            )
        }
        AppModal.None -> {}
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NexTrackScaffold(
            topBar = {
                if (currentDestination?.route == Screen.Dashboard.route) {
                    SmartHeader(
                        userName = "Naz",
                        onProfileClick = { activeModal = AppModal.ProfileHub },
                        insight = "2 dues approaching"
                    )
                } else {
                    AppTopBar(
                        title = currentDestination?.route?.replaceFirstChar { it.uppercase() } ?: "NexTrack",
                        actions = {
                            ProfileAvatar(onClick = { activeModal = AppModal.ProfileHub })
                        },
                        centerTitle = false
                    )
                }
            },
            bottomBar = {
                FloatingBottomBar(
                    items = bottomNavItems.map { NavigationItem(it.route, it.icon, it.title) },
                    currentRoute = currentDestination?.route,
                    onItemClick = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingCommandPill(onClick = { activeModal = AppModal.QuickActions })
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route,
                modifier = Modifier.padding(innerPadding),
                enterTransition = { 
                    fadeIn(animationSpec = spring(stiffness = Spring.StiffnessLow)) + 
                    scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy))
                },
                exitTransition = { 
                    fadeOut(animationSpec = spring(stiffness = Spring.StiffnessLow))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = spring(stiffness = Spring.StiffnessLow)) + 
                    scaleIn(initialScale = 1.08f, animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy))
                },
                popExitTransition = {
                    fadeOut(animationSpec = spring(stiffness = Spring.StiffnessLow))
                }
            ) {
                // Bottom Nav Destinations
                composable(Screen.Dashboard.route) {
                    DashboardScreen(
                        onNavigateToGoals = { navController.navigate(Screen.Goals.route) },
                        onNavigateToGoalDetails = { id -> navController.navigate(Screen.GoalDetails.createRoute(id)) },
                        onNavigateToAddTransaction = { type -> navController.navigate(Screen.AddTransaction.createRoute(type)) },
                        onNavigateToAddDue = { navController.navigate(Screen.AddDue.route) }
                    )
                }
                composable(Screen.Analytics.route) { AnalyticsScreen() }
                composable(Screen.Timeline.route) { TimelineScreen() }
                composable(Screen.Calendar.route) { CalendarScreen() }

                // Other Destinations
                composable(Screen.Wallets.route) {
                    WalletScreen(onNavigateToAddWallet = { navController.navigate(Screen.AddWallet.route) })
                }
                composable(Screen.Work.route) {
                    WorkScreen(onNavigateToAddWork = { date -> navController.navigate(Screen.AddWork.createRoute(date)) })
                }
                composable(Screen.Network.route) {
                    NetworkScreen(onNavigateToAddNetworkEntity = { navController.navigate(Screen.AddNetworkEntity.route) })
                }
                composable(Screen.Goals.route) { GoalsScreen() }
                composable(Screen.Dues.route) {
                    DueScreen(onNavigateToDetails = { id -> navController.navigate(Screen.DueDetails.createRoute(id)) })
                }
                composable(Screen.Settings.route) { Text("Settings Screen") }
                composable(Screen.Backup.route) { BackupScreen() }

                // Add Screens (Consider converting these to modals later)
                composable(Screen.AddTransaction.route) { Text("Add Transaction Screen") }
                composable(Screen.AddWork.route) { Text("Add Work Screen") }
                composable(Screen.AddWallet.route) { Text("Add Wallet Screen") }
                composable(Screen.AddDue.route) { Text("Add Due Screen") }
            }
        }
    }
}

@Composable
fun ProfileAvatar(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(end = 16.dp)
            .size(36.dp)
            .clip(CircleShape)
            .background(Primary.copy(alpha = 0.1f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "NI",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Primary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileHubSheet(
    onDismiss: () -> Unit,
    onItemClick: (Screen) -> Unit
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            // Profile Header Command Center
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("NI", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Primary)
                }
                Spacer(modifier = Modifier.width(20.dp))
                Column {
                    Text("Nazrul Islam", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Premium Member", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Quick Stats / Toggles Group
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileStatItem(label = "Streaks", value = "12 Days", modifier = Modifier.weight(1f))
                ProfileStatItem(label = "Health", value = "92%", modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text("Management", style = MaterialTheme.typography.labelLarge, color = Primary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    profileHubItems.forEach { screen ->
                        AppListItem(
                            headline = screen.title,
                            leadingContent = { Icon(screen.icon, contentDescription = null, tint = Primary, modifier = Modifier.size(20.dp)) },
                            trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            onClick = { onItemClick(screen) },
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun ProfileStatItem(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOptionsSheet(
    onDismiss: () -> Unit,
    onActionClick: (String) -> Unit
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                "Command Palette",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(24.dp))
            
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(28.dp),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionItem(
                            title = "Transaction",
                            icon = Icons.Default.AddCard,
                            color = Color(0xFF4CAF50),
                            modifier = Modifier.weight(1f),
                            onClick = { onActionClick(Screen.AddTransaction.createRoute("expense")) }
                        )
                        QuickActionItem(
                            title = "Work Log",
                            icon = Icons.Default.WorkHistory,
                            color = Color(0xFF2196F3),
                            modifier = Modifier.weight(1f),
                            onClick = { onActionClick(Screen.AddWork.createRoute(System.currentTimeMillis())) }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionItem(
                            title = "New Wallet",
                            icon = Icons.Default.AccountBalanceWallet,
                            color = Color(0xFFFF9800),
                            modifier = Modifier.weight(1f),
                            onClick = { onActionClick(Screen.AddWallet.route) }
                        )
                        QuickActionItem(
                            title = "New Due",
                            icon = Icons.Default.Flag,
                            color = Color(0xFFF44336),
                            modifier = Modifier.weight(1f),
                            onClick = { onActionClick(Screen.AddDue.route) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun QuickActionItem(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.1f),
        modifier = modifier.height(100.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, color = color)
        }
    }
}

@Composable
fun FloatingCommandPill(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0xFF1E1E1E), // Darker, more premium pill
        modifier = Modifier
            .height(52.dp)
            .padding(horizontal = 4.dp),
        shadowElevation = 12.dp,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                "Quick Add",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
    }
}


sealed class AppModal {
    object None : AppModal()
    object ProfileHub : AppModal()
    object QuickActions : AppModal()
}
