package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.dashboard.utils.DashboardDimens

@Composable
fun DueWarningChip(totalDue: Double, onClick: () -> Unit) {
    val warningBackground = Color(0xFFFFF3B0)
    val warningText = Color(0xFF7A5B00)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DashboardDimens.ScreenPadding),
        color = warningBackground,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, warningText.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = warningText,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Due warning: ${totalDue.formatToBDT()}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = warningText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
