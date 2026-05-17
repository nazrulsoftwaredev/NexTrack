package com.nazrul.nextrack.features.work.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun WorkTableHeader(modifier: Modifier = Modifier) {
    val scrollState = rememberScrollState()
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .background(Neutral850)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TableCell("Title", 140.dp, FontWeight.Bold)
        TableCell("Client", 90.dp, FontWeight.Bold)
        TableCell("Status", 80.dp, FontWeight.Bold)
        TableCell("Budget", 70.dp, FontWeight.Bold)
        TableCell("Paid", 50.dp, FontWeight.Bold)
        TableCell("Profit", 70.dp, FontWeight.Bold)
        TableCell("Date", 70.dp, FontWeight.Bold)
    }
}

@Composable
fun WorkTableRow(
    log: WorkLog,
    client: NetworkEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val statusColor = when (log.status) {
        "Completed" -> Success400; "In Progress" -> Primary400; "Pending" -> Warning400; "Cancelled" -> Error400; else -> Neutral500
    }
    val profit = log.paidAmount - log.expense

    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Title
        Text(log.title, modifier = Modifier.width(140.dp), style = MaterialTheme.typography.bodySmall, color = Neutral100, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        // Client
        Text(client?.name ?: "—", modifier = Modifier.width(90.dp), style = MaterialTheme.typography.labelSmall, color = Neutral400, maxLines = 1, overflow = TextOverflow.Ellipsis)
        // Status
        Surface(shape = RoundedCornerShape(4.dp), color = statusColor.copy(alpha = 0.12f), modifier = Modifier.width(80.dp)) {
            Text(log.status, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = statusColor, maxLines = 1)
        }
        // Budget
        Text(if (log.income > 0) log.income.formatToBDT() else "—", modifier = Modifier.width(70.dp), style = MaterialTheme.typography.labelSmall, color = Neutral300, maxLines = 1)
        // Paid %
        Text(if (log.income > 0) "${(log.paymentProgress * 100).toInt()}%" else "—", modifier = Modifier.width(50.dp), style = MaterialTheme.typography.labelSmall, color = if (log.isFullyPaid) Success400 else Neutral400)
        // Profit
        Text(if (profit != 0.0) profit.formatToBDT() else "—", modifier = Modifier.width(70.dp), style = MaterialTheme.typography.labelSmall, color = if (profit > 0) Success400 else if (profit < 0) Error400 else Neutral500)
        // Date
        Text(formatShortDate(log.date), modifier = Modifier.width(70.dp), style = MaterialTheme.typography.labelSmall, color = Neutral500)
    }
}

@Composable
private fun TableCell(text: String, width: androidx.compose.ui.unit.Dp, weight: FontWeight = FontWeight.Normal) {
    Text(text, modifier = Modifier.width(width), style = MaterialTheme.typography.labelSmall, color = Neutral400, fontWeight = weight)
}

private fun formatShortDate(timestamp: Long): String {
    return java.text.SimpleDateFormat("dd MMM", java.util.Locale.getDefault()).format(java.util.Date(timestamp))
}
