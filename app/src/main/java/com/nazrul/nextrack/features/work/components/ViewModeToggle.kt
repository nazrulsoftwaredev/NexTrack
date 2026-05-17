package com.nazrul.nextrack.features.work.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*

enum class WorkViewMode { COMPACT, TABLE }

@Composable
fun ViewModeToggle(
    current: WorkViewMode,
    onModeChange: (WorkViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        WorkViewMode.entries.forEach { mode ->
            val selected = mode == current
            val icon = when (mode) { WorkViewMode.COMPACT -> Icons.Default.ViewList; WorkViewMode.TABLE -> Icons.Default.TableRows }
            val label = when (mode) { WorkViewMode.COMPACT -> "Compact"; WorkViewMode.TABLE -> "Table" }
            Surface(
                onClick = { onModeChange(mode) },
                shape = RoundedCornerShape(8.dp),
                color = if (selected) Primary500.copy(alpha = 0.12f) else Color.Transparent,
                border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, Primary500.copy(alpha = 0.3f)) else null
            ) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(icon, null, tint = if (selected) Primary400 else Neutral500, modifier = Modifier.size(16.dp))
                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) Primary400 else Neutral500)
                }
            }
        }
    }
}
