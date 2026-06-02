package com.nazrul.nextrack.features.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProjectExpenseModal(
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, category: String, walletId: Long, note: String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Materials") }
    var selectedWallet by remember { mutableStateOf(wallets.firstOrNull()) }
    var note by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val colors = NexTheme.colors

    LaunchedEffect(Unit) { delay(300); focusRequester.requestFocus() }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                "Record Project Expense",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            AppTextField(
                value = amount,
                onValueChange = { if (it.all { ch -> ch.isDigit() || ch == '.' }) amount = it },
                label = "Amount (৳)",
                placeholder = "0.00",
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            AppTextField(
                value = category,
                onValueChange = { category = it },
                label = "Expense Category",
                placeholder = "Materials, Fuel, etc.",
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Paid From",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(wallets) { wallet ->
                        WalletSmallCard(
                            wallet = wallet,
                            isSelected = selectedWallet?.id == wallet.id,
                            onClick = { selectedWallet = wallet })
                    }
                }
            }

            AppTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (Optional)",
                placeholder = "Add details...",
                modifier = Modifier.fillMaxWidth()
            )

            AppButton(
                text = "Record Expense",
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0; selectedWallet?.let {
                    onConfirm(
                        amt,
                        category,
                        it.id,
                        note
                    )
                }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0 && selectedWallet != null
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}



// ── Record Payment Modal ──────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentModal(
    wallets: List<Wallet>,
    remaining: Double,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, walletId: Long, note: String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf(wallets.firstOrNull()) }
    var note by remember { mutableStateOf("") }
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardPaddingLarge)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.xl)
        ) {
            Text(
                "Record Payment",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            if (remaining > 0) {
                Surface(
                    shape = RoundedCornerShape(NexTheme.radius.md),
                    color = colors.warning.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = "Remaining: ${remaining.formatToBDT()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.warning,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.sm)
                    )
                }
            }

            AppTextField(
                value = amount,
                onValueChange = { if (it.all { ch -> ch.isDigit() || ch == '.' }) amount = it },
                label = "Amount (৳)",
                placeholder = "0.00",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            if (wallets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Text(
                        "Received In",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        wallets.forEach { wallet ->
                            WalletSmallCard(
                                wallet = wallet,
                                isSelected = selectedWallet?.id == wallet.id,
                                onClick = { selectedWallet = wallet })
                        }
                    }
                }
            }

            AppTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (Optional)",
                placeholder = "Add details...",
                modifier = Modifier.fillMaxWidth()
            )

            AppButton(
                text = "Record Payment",
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    selectedWallet?.let { onConfirm(amt, it.id, note) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0 && selectedWallet != null
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}


// ── Previews ─────────────────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
fun RecordPaymentModalPreview() {
    val wallets = remember {
        listOf(
            Wallet(id = 1, name = "Cash", type = "Wallet", balance = 5000.0),
            Wallet(id = 2, name = "bKash", type = "Mobile Banking", balance = 12000.0),
            Wallet(id = 3, name = "Bank", type = "Savings", balance = 45000.0)
        )
    }
    NexTrackTheme {
        RecordPaymentModal(
            wallets = wallets,
            remaining = 2500.0,
            onDismiss = {},
            onConfirm = { _, _, _ -> }
        )
    }
}
 