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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun DueWarningChip(totalDue: Double, onClick: () -> Unit) {
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenPadding),
        color = colors.warning.copy(alpha = 0.1f),
        shape = RoundedCornerShape(NexTheme.radius.sm),
        onClick = onClick
    ) {
        Row(modifier = Modifier.padding(horizontal = spacing.md + 2.dp, vertical = spacing.sm + 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm + 2.dp)) {
            Icon(Icons.Default.Warning, null, tint = colors.warning, modifier = Modifier.size(18.dp))
            Text("Due warning: ${totalDue.formatToBDT()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.warning, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Preview(showBackground=true)
@Composable

private fun DueWarningClipPrevirew(){
    NexTrackTheme {
        DueWarningChip(
            totalDue = 5000.99,
            {}
        )
    }
}
