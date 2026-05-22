package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*

@Composable
fun <T> FilterChipGroup(
    items: List<T>,
    selected: T?,
    onSelect: (T?) -> Unit,
    labelOf: (T) -> String
) {
    val colors = NexTheme.colors
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val isSelected = item == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(if (isSelected) null else item) },
                label = { Text(labelOf(item)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.primary,
                    selectedLabelColor = Color.White,
                    containerColor = colors.surface,
                    labelColor = colors.textSecondary
                ),
                border = null
            )
        }
    }
}

@Composable
fun <T> FilterChipGroupMulti(
    items: List<T>,
    selected: Set<T>,
    onToggle: (T) -> Unit,
    labelOf: (T) -> String
) {
    val colors = NexTheme.colors
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val isSelected = item in selected
            FilterChip(
                selected = isSelected,
                onClick = { onToggle(item) },
                label = { Text(labelOf(item)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.primary,
                    selectedLabelColor = Color.White,
                    containerColor = colors.surface,
                    labelColor = colors.textSecondary
                ),
                border = null
            )
        }
    }
}
