package com.nazrul.nextrack.features.work.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactProjectRow(
    log: WorkLog,
    client: NetworkEntity?,
    onClick: () -> Unit,
    onStatusChange: (String) -> Unit = {}
) {
    val statusColor = when (log.status) {
        "Completed" -> Success400
        "In Progress" -> Primary400
        "Confirmed" -> Color(0xFF4ECDC4)
        "Pending" -> Warning400
        "Cancelled" -> Error400
        else -> Neutral500
    }
    val netProfit = log.paidAmount - log.expense
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .combinedClickable(onClick = onClick, onLongClick = { showMenu = true }),
        color = Color.Transparent,
        shape = RoundedCornerShape(8.dp)
    ) {
        Box {
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status dot
                Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                Spacer(Modifier.width(10.dp))

                // Content — 2 lines
                Column(Modifier.weight(1f)) {
                    // Line 1: Title
                    Text(
                        log.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Neutral100,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Line 2: Client · Category · Progress
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            client?.name ?: "—",
                            style = MaterialTheme.typography.labelSmall,
                            color = Neutral500,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 80.dp)
                        )
                        Text("·", color = Neutral700)
                        Text(formatRelative(log.date), style = MaterialTheme.typography.labelSmall, color = Neutral500)
                        if (log.progress in 1..99) {
                            Text("·", color = Neutral700)
                            Text("${log.progress}%", style = MaterialTheme.typography.labelSmall, color = statusColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Amount
                if (log.income > 0 || netProfit != 0.0) {
                    Text(
                        if (netProfit != 0.0) netProfit.formatToBDT() else log.income.formatToBDT(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (netProfit > 0) Success400 else if (netProfit < 0) Error400 else Neutral300
                    )
                }
            }

            // Context menu
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(text = { Text("View") }, onClick = { showMenu = false; onClick() }, leadingIcon = { Icon(Icons.Default.OpenInNew, null) })
                val statuses = listOf("Pending", "Confirmed", "In Progress", "Completed", "Cancelled")
                statuses.filter { it != log.status }.forEach { status ->
                    DropdownMenuItem(text = { Text(status) }, onClick = { showMenu = false; onStatusChange(status) }, leadingIcon = { Icon(Icons.Default.SwapHoriz, null) })
                }
            }
        }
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
