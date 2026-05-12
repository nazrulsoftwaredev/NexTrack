package com.nazrul.nextrack.features.wallet.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.wallet.data.DateRange

@Composable
fun WalletFilterBar(
    selectedDateRange: DateRange?,
    onDateRangeClick: () -> Unit,
    onFilterClick: () -> Unit,
    onSortClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(horizontal = spacing.screenPadding, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Simplified Chips
            FilterChip(
                selected = selectedDateRange == null,
                onClick = { /* ViewModel handled via DateRangeClick or other logic */ },
                label = { Text("All") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.primary.copy(alpha = 0.15f),
                    selectedLabelColor = colors.primary,
                    containerColor = colors.surface.copy(alpha = 0.2f),
                    labelColor = colors.textMuted
                ),
                border = null
            )
            
            FilterChip(
                selected = selectedDateRange != null,
                onClick = onDateRangeClick,
                label = { Text(selectedDateRange?.label ?: "Date") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.primary.copy(alpha = 0.15f),
                    selectedLabelColor = colors.primary,
                    containerColor = colors.surface.copy(alpha = 0.2f),
                    labelColor = colors.textMuted
                ),
                border = null
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            IconButton(
                onClick = onSortClick,
                modifier = Modifier
                    .size(40.dp)
                    .background(colors.surface.copy(alpha = 0.3f), RoundedCornerShape(NexTheme.radius.full))
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Sort,
                    contentDescription = "Sort",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onFilterClick,
                modifier = Modifier
                    .size(40.dp)
                    .background(colors.surface.copy(alpha = 0.3f), RoundedCornerShape(NexTheme.radius.full))
            ) {
                Icon(
                    Icons.Rounded.FilterList,
                    contentDescription = "Filters",
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
