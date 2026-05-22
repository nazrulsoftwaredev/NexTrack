package com.nazrul.nextrack.features.work.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.work.data.WorkFilter
import com.nazrul.nextrack.features.work.data.WorkSortType

@Composable
fun ActiveFilterPills(
    filter: WorkFilter,
    onRemoveStatus: () -> Unit,
    onRemoveDate: () -> Unit,
    onRemoveSort: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors

    val pills = buildList {
        filter.status?.let { add("Status: $it" to onRemoveStatus) }
        if (filter.fromDate != null) add("Date filtered" to onRemoveDate)
        if (filter.sortBy != WorkSortType.DATE_DESC) add("Sort: ${filter.sortBy.name.replace("_", " ").lowercase()}" to onRemoveSort)
    }

    if (pills.isEmpty()) return

    LazyRow(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(pills.size) { i ->
            val (label, onRemove) = pills[i]
            InputChip(
                selected = true,
                onClick = onRemove,
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                trailingIcon = { Icon(Icons.Default.Close, null, Modifier.size(14.dp)) },
                shape = RoundedCornerShape(16.dp),
                colors = InputChipDefaults.inputChipColors(selectedContainerColor = colors.primary.copy(alpha = 0.15f), selectedLabelColor = colors.primary, selectedTrailingIconColor = colors.primary),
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
