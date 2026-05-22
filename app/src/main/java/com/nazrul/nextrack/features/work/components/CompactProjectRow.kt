package com.nazrul.nextrack.features.work.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog
import com.nazrul.nextrack.core.ui.components.LongPressAction
import com.nazrul.nextrack.core.ui.components.LongPressActionSheet
import com.nazrul.nextrack.core.ui.components.ProjectItem
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CompactProjectRow(
    log: WorkLog,
    client: NetworkEntity?,
    onClick: () -> Unit,
    onStatusChange: (String) -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val colors = NexTheme.colors

    val statusColor = when (log.status) {
        "Completed" -> colors.success
        "In Progress" -> colors.primary
        "Confirmed" -> Color(0xFF4ECDC4)
        "Pending" -> colors.warning
        "Cancelled" -> colors.error
        else -> colors.textMuted
    }
    val netProfit = log.paidAmount - log.expense
    var showActions by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ProjectItem(
        title = log.title,
        statusColor = statusColor,
        clientName = client?.name,
        date = formatRelative(log.date),
        progress = log.progress,
        amount = if (log.income > 0 || netProfit != 0.0) {
            if (netProfit != 0.0) netProfit.formatToBDT() else log.income.formatToBDT()
        } else null,
        amountColor = if (netProfit > 0) colors.success else if (netProfit < 0) colors.error else colors.textSecondary,
        onClick = onClick,
        onLongClick = { showActions = true }
    )

    if (showActions) {
        LongPressActionSheet(
            title = log.title,
            subtitle = "${log.status} • ${log.category}",
            actions = buildList {
                add(LongPressAction("View Details", Icons.Default.OpenInNew) { onClick(); showActions = false })
                if (log.status == "Pending") {
                    add(LongPressAction("Confirm", Icons.Default.CheckCircle) { onStatusChange("Confirmed"); showActions = false })
                    add(LongPressAction("Cancel Project", Icons.Default.Cancel, destructive = true) { onStatusChange("Cancelled"); showActions = false })
                } else if (log.status == "Confirmed" || log.status == "In Progress") {
                    add(LongPressAction("Mark Completed", Icons.Default.Done) { onStatusChange("Completed"); showActions = false })
                }
                add(LongPressAction("Delete", Icons.Default.Delete, destructive = true) { showDeleteConfirm = true; showActions = false })
            },
            onDismiss = { showActions = false }
        )
    }

    if (showDeleteConfirm) {
        DeleteConfirmDialog(
            title = "Delete Project?",
            message = "This will permanently remove \"${log.title}\" and all associated data.",
            onConfirm = { onDelete(); showDeleteConfirm = false },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

private fun formatRelative(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val days = diff / 86400000
    return when {
        days < 0 -> {
            val futureDays = -days
            when {
                futureDays == 0L -> "Today"
                futureDays == 1L -> "Tomorrow"
                futureDays < 7 -> "In ${futureDays}d"
                else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestamp))
            }
        }
        days == 0L -> "Today"
        days == 1L -> "Yesterday"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestamp))
    }
}
