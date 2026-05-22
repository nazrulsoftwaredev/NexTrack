package com.nazrul.nextrack.features.transaction

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionBottomSheet(
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onConfirm: (Long, Double, String, String) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var amount by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Expense") }
    var category by remember { mutableStateOf("Other") }
    var selectedWalletId by remember { mutableStateOf(wallets.firstOrNull()?.id ?: 0L) }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(spacing.lg)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            Text("Add Transaction", style = MaterialTheme.typography.headlineSmall)
            
            AppTextField(
                value = amount,
                onValueChange = { amount = it },
                label = "Amount",
                modifier = Modifier.fillMaxWidth()
            )

            // Simple type selector
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                listOf("Income", "Expense").forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t) }
                    )
                }
            }

            // Wallet selector (Simple dropdown or chips for now)
            Text("Select Wallet", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                wallets.forEach { wallet ->
                    FilterChip(
                        selected = selectedWalletId == wallet.id,
                        onClick = { selectedWalletId = wallet.id },
                        label = { Text(wallet.name) }
                    )
                }
            }

            AppTextField(
                value = category,
                onValueChange = { category = it },
                label = "Category",
                modifier = Modifier.fillMaxWidth()
            )

            AppButton(
                text = "Add Transaction",
                onClick = {
                    onConfirm(
                        selectedWalletId,
                        amount.toDoubleOrNull() ?: 0.0,
                        type,
                        category
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0 && selectedWalletId != 0L
            )
            
            Spacer(modifier = Modifier.height(spacing.xxxl))
        }
    }
}
