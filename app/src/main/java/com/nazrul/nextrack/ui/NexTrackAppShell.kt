package com.nazrul.nextrack.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.FloatingBottomBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.ProfileAvatar
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.navigation.Screen
import com.nazrul.nextrack.ui.navigation.NexNavigator
import com.nazrul.nextrack.ui.navigation.bottomNavigationItems
import com.nazrul.nextrack.ui.navigation.profileHubNavigationItems
import com.nazrul.nextrack.ui.navigation.topLevelRoutes
import com.nazrul.nextrack.ui.shell.AppNavHost
import com.nazrul.nextrack.ui.shell.AppShellState

@Composable
fun NexTrackAppShell(
    userName: String = "User",
    userEmail: String = "",
    userPhotoUrl: String? = null,
    onLogout: () -> Unit = {},
    startDestination: String? = null
) {
    val navController = rememberNavController()
    val navigator = remember(navController) { NexNavigator(navController) }
    val navBackStackEntry by navController.currentBackStackEntryAsState()

    val currentRoute by remember(navBackStackEntry) {
        derivedStateOf { navBackStackEntry?.destination?.route }
    }

    var activeModal by remember { mutableStateOf<AppModal>(AppModal.None) }

    val userInitials = remember(userName) {
        userName.split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("")
    }

    // Navigate to deep link destination on first composition
    LaunchedEffect(startDestination) {
        if (startDestination != null && startDestination != "dashboard") {
            navigator.navigate(startDestination)
        }
    }

    val showBottomBar by remember(currentRoute) {
        derivedStateOf { currentRoute in topLevelRoutes }
    }

    val shellState =
        remember(userInitials, userPhotoUrl) {
            AppShellState(
                userInitials = userInitials,
                userPhotoUrl = userPhotoUrl,
                onProfileClick = { activeModal = AppModal.ProfileHub })
        }

    when (activeModal) {
        AppModal.ProfileHub -> ProfileHubSheet(
            userName = userName,
            userEmail = userEmail,
            userInitials = userInitials,
            userPhotoUrl = userPhotoUrl,
            onDismiss = { activeModal = AppModal.None },
            onItemClick = { screen ->
                activeModal = AppModal.None
                navigator.navigate(screen.route)
            })

        AppModal.QuickActions -> QuickActionsSheet(
            onDismiss = { activeModal = AppModal.None },
            onActionClick = { route ->
                activeModal = AppModal.None
                navigator.navigateSub(route)
            })

        AppModal.None -> {}
    }

    Box(modifier = Modifier
        .fillMaxSize()
        .background(NexTheme.colors.background)) {
        NexTrackScaffold(topBar = {}, bottomBar = {
            if (showBottomBar) {
                FloatingBottomBar(
                    items = bottomNavigationItems.map {
                    com.nazrul.nextrack.core.ui.components.NavigationItem(
                        it.route,
                        it.icon,
                        it.title
                    )
                },
                    currentRoute = currentRoute,
                    onItemClick = { route -> navigator.navigate(route) })
            }
        }) { _ ->
            AppNavHost(
                navigator = navigator,
                shellState = shellState,
                onLogout = onLogout)
        }
    }
}

// ─── Quick Actions Sheet ────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionsSheet(onDismiss: () -> Unit, onActionClick: (String) -> Unit) {
    val colors = NexTheme.colors
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Create New",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Surface(onClick = onDismiss, shape = CircleShape, color = colors.surfaceVariant) {
                    Icon(
                        Icons.Default.Close,
                        null,
                        tint = colors.textMuted,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard(
                    "Income",
                    Icons.Default.ArrowDownward,
                    colors.success,
                    Modifier.weight(1f)
                ) { onActionClick(Screen.AddTransaction.createRoute("Income")) }
                QuickActionCard(
                    "Expense",
                    Icons.Default.ArrowUpward,
                    colors.error,
                    Modifier.weight(1f)
                ) { onActionClick(Screen.AddTransaction.createRoute("Expense")) }
                QuickActionCard(
                    "Transfer",
                    Icons.Default.SwapHoriz,
                    colors.primary,
                    Modifier.weight(1f)
                ) { onActionClick(Screen.Transfer.route) }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard(
                    "Project",
                    Icons.Default.BusinessCenter,
                    colors.accent,
                    Modifier.weight(1f)
                ) { onActionClick(Screen.AddWork.createRoute(System.currentTimeMillis())) }
                QuickActionCard(
                    "New Due",
                    Icons.Default.Flag,
                    colors.warning,
                    Modifier.weight(1f)
                ) { onActionClick(Screen.AddDue.route) }
                QuickActionCard(
                    "Wallet",
                    Icons.Default.AccountBalanceWallet,
                    colors.primaryVariant,
                    Modifier.weight(1f)
                ) { onActionClick(Screen.AddWallet.route) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.12f))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(color.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ─── Profile Hub Sheet (Minimal) ────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileHubSheet(
    userName: String,
    userEmail: String,
    userInitials: String,
    userPhotoUrl: String? = null,
    onDismiss: () -> Unit,
    onItemClick: (Screen) -> Unit
) {
    val colors = NexTheme.colors
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)) {
            // Profile header with photo
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ProfileAvatar(initials = userInitials, photoUrl = userPhotoUrl, onClick = {})
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        userName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Surface(onClick = onDismiss, shape = CircleShape, color = colors.surfaceVariant) {
                    Icon(
                        Icons.Default.Close,
                        null,
                        tint = colors.textMuted,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(14.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Navigation items — clean list style
            profileHubNavigationItems.forEach { item ->
                Surface(
                    onClick = {
                        // Find the original Screen object to maintain compatibility with onItemClick(Screen)
                        val screen =
                            (com.nazrul.nextrack.navigation.bottomNavItems + com.nazrul.nextrack.navigation.profileHubItems).find { it.route == item.route }
                        if (screen != null) onItemClick(screen)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Transparent
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            item.icon,
                            null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            item.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

sealed class AppModal {
    object None : AppModal()
    object ProfileHub : AppModal()
    object QuickActions : AppModal()
}
