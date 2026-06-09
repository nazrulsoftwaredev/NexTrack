package com.nazrul.nextrack.features.settings

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.AppNotification
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotificationCenterScreen(
    onBack: () -> Unit,
    onNavigateToPreferences: () -> Unit,
    viewModel: NotificationCenterViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()

    var longPressedNotification by remember { mutableStateOf<AppNotification?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val groupedNotifications = remember(notifications) {
        notifications.groupBy { notification ->
            val calendar = Calendar.getInstance().apply { timeInMillis = notification.timestamp }
            val today = Calendar.getInstance()
            val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

            when {
                isSameDay(calendar, today) -> "Today"
                isSameDay(calendar, yesterday) -> "Yesterday"
                else -> {
                    val sdf = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
                    sdf.format(Date(notification.timestamp))
                }
            }
        }
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Notifications",
                subtitle = if (unreadCount > 0) "$unreadCount unread" else "All caught up",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    if (notifications.isNotEmpty()) {
                        IconButton(onClick = { viewModel.markAllAsRead() }) {
                            Icon(Icons.Default.DoneAll, "Mark all read", tint = colors.primary)
                        }
                        IconButton(onClick = { showClearConfirm = true }) {
                            Icon(Icons.Default.DeleteSweep, "Clear all", tint = colors.textMuted)
                        }
                    }
                    IconButton(onClick = onNavigateToPreferences) {
                        Icon(Icons.Default.Settings, "Settings", tint = colors.textSecondary)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(colors.background)
        ) {
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(80.dp),
                            shape = CircleShape,
                            color = colors.primary.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.15f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsNone,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.lg))

                        Text(
                            text = "Inbox is clean",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "We will alert you on updates and summaries.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = spacing.xl,
                        end = spacing.xl,
                        top = spacing.md,
                        bottom = 100.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    groupedNotifications.forEach { (dateHeader, items) ->
                        stickyHeader(key = "header_$dateHeader") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.background)
                                    .padding(vertical = spacing.sm)
                            ) {
                                Text(
                                    text = dateHeader,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primary,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }

                        items(items, key = { it.id }) { notification ->
                            NotificationItemCard(
                                notification = notification,
                                onClick = { viewModel.markAsRead(notification) },
                                onLongPress = { longPressedNotification = notification }
                            )
                        }
                    }
                }
            }
        }
    }

    longPressedNotification?.let { notification ->
        val actions = mutableListOf(
            LongPressAction(
                label = "Delete",
                icon = Icons.Default.Delete,
                destructive = true
            ) {
                viewModel.deleteNotification(notification)
                longPressedNotification = null
            }
        )
        if (!notification.isRead) {
            actions.add(
                0,
                LongPressAction(
                    label = "Mark as read",
                    icon = Icons.Default.Check
                ) {
                    viewModel.markAsRead(notification)
                    longPressedNotification = null
                }
            )
        }
        LongPressActionSheet(
            title = notification.title,
            subtitle = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(notification.timestamp)),
            actions = actions,
            onDismiss = { longPressedNotification = null }
        )
    }

    if (showClearConfirm) {
        DeleteConfirmDialog(
            title = "Clear All Notifications?",
            message = "This will permanently wipe your local notification inbox history.",
            onConfirm = {
                viewModel.clearAll()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotificationItemCard(
    notification: AppNotification,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val timeStr = remember(notification.timestamp) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(notification.timestamp))
    }

    val (bgColor, tintColor, icon) = remember(notification.type) {
        when {
            notification.type.contains("TRANSACTION", true) || notification.type.contains("BATCH", true) -> {
                Triple(colors.success.copy(alpha = 0.08f), colors.success, Icons.Default.AccountBalanceWallet)
            }
            notification.type.contains("BALANCE", true) || notification.type.contains("OVERDUE", true) || notification.type.contains("ALERT", true) -> {
                Triple(colors.error.copy(alpha = 0.08f), colors.error, Icons.Default.Warning)
            }
            notification.type.contains("WORKFLOW", true) || notification.type.contains("STEP", true) -> {
                Triple(colors.info.copy(alpha = 0.08f), colors.info, Icons.Default.Route)
            }
            notification.type.contains("WORK", true) -> {
                Triple(colors.info.copy(alpha = 0.08f), colors.info, Icons.Default.BusinessCenter)
            }
            else -> {
                Triple(colors.primary.copy(alpha = 0.08f), colors.primary, Icons.Default.Info)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(radius.lg),
        color = if (notification.isRead) colors.card else colors.primary.copy(alpha = 0.03f),
        border = BorderStroke(
            1.dp,
            if (notification.isRead) colors.border else colors.primary.copy(alpha = 0.15f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress
            )
    ) {
        Row(
            modifier = Modifier.padding(spacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(radius.md))
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tintColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(spacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notification.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (notification.isRead) FontWeight.Medium else FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = notification.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(spacing.md))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
                if (!notification.isRead) {
                    Spacer(modifier = Modifier.height(spacing.xs))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors.primary)
                    )
                }
            }
        }
    }
}

private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}
