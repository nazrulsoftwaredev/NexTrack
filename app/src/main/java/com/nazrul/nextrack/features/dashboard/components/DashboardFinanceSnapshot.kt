package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun DashboardFinanceSnapshot(
    income: Double,
    expense: Double,
    pendingReceivables: Double,
    pendingPayables: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = Neutral850,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            // Row 1: Primary Cashflow
            Row(modifier = Modifier.fillMaxWidth()) {
                CompactStatItem(
                    label = "Income",
                    amount = income,
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    color = Success400,
                    modifier = Modifier.weight(1f)
                )
                CompactStatItem(
                    label = "Expense",
                    amount = expense,
                    icon = Icons.AutoMirrored.Rounded.TrendingDown,
                    color = Error400,
                    modifier = Modifier.weight(1f)
                )
            }
            
            // Divider
            HorizontalDivider(color = Color.White.copy(alpha = 0.05f), thickness = 1.dp)

            // Row 2: Secondary Dues
            Row(modifier = Modifier.fillMaxWidth()) {
                CompactStatItem(
                    label = "Receivable",
                    amount = pendingReceivables,
                    icon = Icons.AutoMirrored.Rounded.CallReceived,
                    color = Accent400,
                    modifier = Modifier.weight(1f)
                )
                CompactStatItem(
                    label = "Payable",
                    amount = pendingPayables,
                    icon = Icons.AutoMirrored.Rounded.CallMade,
                    color = Warning400,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CompactStatItem(
    label: String,
    amount: Double,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(color.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
        }
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Neutral400
            )
            Text(
                text = amount.formatToBDT(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Neutral100
            )
        }
    }
}
