package com.nazrul.nextrack.features.wallet.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditWalletModal(
    wallet: Wallet,
    onDismiss: () -> Unit,
    onSave: (Wallet) -> Unit,
    onDelete: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var name by remember { mutableStateOf(wallet.name) }
    var accountNumber by remember { mutableStateOf(wallet.accountNumber ?: "") }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(spacing.xxl).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            Text("Edit Wallet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)

            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "Wallet Name",
                modifier = Modifier.fillMaxWidth()
            )

            if (wallet.type != "Physical") {
                AppTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it },
                    label = "Account Number",
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            Text("Type: ${wallet.type}", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)

            AppButton(
                text = "Save Changes",
                onClick = { onSave(wallet.copy(name = name, accountNumber = accountNumber.ifBlank { null })) },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank()
            )

            if (wallet.isRemovable) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(spacing.sm))
                    Text("Delete Wallet", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(spacing.lg))
        }
    }
}
