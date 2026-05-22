package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*

data class FilterPill(val label: String, val onRemove: () -> Unit)

@Composable
fun AppFilterPills(
    pills: List<FilterPill>,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (pills.isEmpty()) return

    val colors = NexTheme.colors
    LazyRow(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(pills, key = { it.label }) { pill ->
            InputChip(
                selected = true,
                onClick = pill.onRemove,
                label = { Text(pill.label, style = MaterialTheme.typography.labelSmall) },
                trailingIcon = { Icon(Icons.Default.Close, null, Modifier.size(14.dp)) },
                shape = RoundedCornerShape(16.dp),
                colors = InputChipDefaults.inputChipColors(
                    selectedContainerColor = colors.primary.copy(alpha = 0.15f),
                    selectedLabelColor = colors.primary,
                    selectedTrailingIconColor = colors.primary
                ),
                border = null
            )
        }
        if (pills.size > 1) {
            item {
                TextButton(onClick = onClearAll, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("Clear all", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
            }
        }
    }
}
