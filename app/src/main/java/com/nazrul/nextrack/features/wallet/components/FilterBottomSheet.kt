package com.nazrul.nextrack.features.wallet.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.wallet.data.TransactionViewType
import com.nazrul.nextrack.features.wallet.data.WalletSortType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheet(
    selectedType: TransactionViewType,
    selectedSort: WalletSortType,
    onTypeSelect: (TransactionViewType) -> Unit,
    onSortSelect: (WalletSortType) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.xl)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.xl)
        ) {
            Text(
                text = "Filter & Sort",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            // Transaction Type
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Text(
                    text = "Transaction Type",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    TransactionViewType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { onTypeSelect(type) },
                            label = { 
                                Text(
                                    text = type.name.lowercase().replaceFirstChar { it.uppercase() }
                                ) 
                            },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primary.copy(alpha = 0.15f),
                                selectedLabelColor = colors.primary
                            )
                        )
                    }
                }
            }

            // Sorting
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Text(
                    text = "Sort By",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(NexTheme.radius.lg))
                ) {
                    WalletSortType.entries.forEach { sort ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selectedSort == sort,
                                    onClick = { onSortSelect(sort) }
                                )
                                .padding(vertical = spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedSort == sort,
                                onClick = { onSortSelect(sort) },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.primary)
                            )
                            Spacer(Modifier.width(spacing.md))
                            Text(
                                text = when (sort) {
                                    WalletSortType.NEWEST -> "Newest First"
                                    WalletSortType.OLDEST -> "Oldest First"
                                    WalletSortType.HIGHEST_AMOUNT -> "Highest Amount"
                                    WalletSortType.LOWEST_AMOUNT -> "Lowest Amount"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selectedSort == sort) colors.textPrimary else colors.textSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.md))
            
            AppButton(
                text = "Apply",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(spacing.xl))
        }
    }
}
