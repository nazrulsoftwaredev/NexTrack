package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun DueWarningChip(totalDue: Double, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        color = Warning500.copy(alpha = 0.1f),
        shape = RoundedCornerShape(NexTheme.radius.sm),
        onClick = onClick
    ) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Default.Warning, null, tint = Warning400, modifier = Modifier.size(18.dp))
            Text("Due warning: ${totalDue.formatToBDT()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Warning400, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
