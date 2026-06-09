package com.nazrul.nextrack.features.work.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog
import com.nazrul.nextrack.core.ui.components.LongPressAction
import com.nazrul.nextrack.core.ui.components.LongPressActionSheet
import com.nazrul.nextrack.core.ui.components.items.WorkItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CompactProjectRow(
    log: WorkLog,
    client: NetworkEntity?,
    onClick: () -> Unit,
    onStatusChange: (String) -> Unit = {},
    onDelete: () -> Unit = {}
) {
    var showActions by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val formattedDate = remember(log.date) {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(log.date))
    }

    WorkItem(
        title = log.title,
        category = log.category,
        status = log.status,
        date = formattedDate,
        onClick = onClick,
        onLongClick = { showActions = true },
        id = log.id,
        location = log.location,
        progress = log.progress,
        isFullyPaid = log.isFullyPaid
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
