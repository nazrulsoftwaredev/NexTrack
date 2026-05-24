package com.nazrul.nextrack.features.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailModal(
    transaction: Transaction, onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault()) }
    val colors = NexTheme.colors

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = transaction.category,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = transaction.type,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (transaction.type == "Income") colors.success else colors.warning,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${if (transaction.type == "Income") "+" else "-"} ${transaction.amount.formatToBDT()}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = if (transaction.type == "Income") colors.success else colors.error
                )
            }

            HorizontalDivider(color = colors.divider)
            DetailItem(label = "Date & Time", value = dateFormat.format(Date(transaction.date)))
            if (transaction.note.isNotBlank()) {
                DetailItem(label = "Notes", value = transaction.note)
            }
            DetailItem(label = "Transaction ID", value = "#TRX-${transaction.id}")
            Spacer(modifier = Modifier.height(12.dp))
            AppButton(text = "Close", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddIncomeModal(
    wallets: List<Wallet>,
    networkEntities: List<NetworkEntity>,
    onDismiss: () -> Unit,
    onConfirm: (walletId: Long, amount: Double, category: String, note: String) -> Unit
) {
    AddTransactionModal(
        wallets = wallets,
        networkEntities = networkEntities,
        onDismiss = onDismiss,
        onConfirm = { walletId, amount, _, category, note ->
            onConfirm(walletId, amount, category, note)
        },
        initialType = "Income",
        showTypeSelection = false
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseModal(
    wallets: List<Wallet>,
    networkEntities: List<NetworkEntity>,
    onDismiss: () -> Unit,
    onConfirm: (walletId: Long, amount: Double, category: String, note: String) -> Unit
) {
    AddTransactionModal(
        wallets = wallets,
        networkEntities = networkEntities,
        onDismiss = onDismiss,
        onConfirm = { walletId, amount, _, category, note ->
            onConfirm(walletId, amount, category, note)
        },
        initialType = "Expense",
        showTypeSelection = false
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddTransactionModal(
    wallets: List<Wallet>,
    networkEntities: List<NetworkEntity>,
    onDismiss: () -> Unit,
    onConfirm: (walletId: Long, amount: Double, type: String, category: String, note: String) -> Unit,
    initialType: String = "Expense",
    showTypeSelection: Boolean = true
) {
    var amount by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(initialType) }
    var selectedWallet by remember { mutableStateOf(wallets.firstOrNull()) }
    var category by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val focusRequester = remember { FocusRequester() }
    val colors = NexTheme.colors

    LaunchedEffect(Unit) {
        delay(300)
        focusRequester.requestFocus()
    }

    var showSuggestions by remember { mutableStateOf(false) }
    val filteredEntities = remember(category) {
        if (category.isEmpty()) emptyList()
        else networkEntities.filter { it.name.contains(category, ignoreCase = true) }
    }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = if (type == "Income") "Quick Income" else "Quick Expense",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Wallet", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(wallets) { wallet ->
                        WalletSmallCard(
                            wallet = wallet,
                            isSelected = selectedWallet?.id == wallet.id,
                            onClick = { selectedWallet = wallet }
                        )
                    }
                }
            }

            AppTextField(
                value = amount,
                onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) amount = it },
                label = "Amount (৳)",
                placeholder = "0.00",
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Box {
                AppTextField(
                    value = category,
                    onValueChange = { category = it; showSuggestions = it.isNotEmpty() },
                    label = if (type == "Income") "Source" else "Category",
                    placeholder = if (type == "Income") "e.g. Salary, Friend Name" else "e.g. Food, Rent",
                    modifier = Modifier.fillMaxWidth()
                )
                if (showSuggestions && filteredEntities.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 60.dp).zIndex(1f),
                        color = colors.card,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        tonalElevation = 8.dp
                    ) {
                        Column {
                            filteredEntities.take(3).forEach { entity ->
                                Text(
                                    text = entity.name,
                                    modifier = Modifier.fillMaxWidth().clickable { category = entity.name; showSuggestions = false }.padding(16.dp),
                                    color = colors.textPrimary
                                )
                                if (entity != filteredEntities.last()) HorizontalDivider(color = colors.divider)
                            }
                        }
                    }
                }
            }

            AppTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (Optional)",
                placeholder = "Add details...",
                modifier = Modifier.fillMaxWidth(),
                singleLine = false
            )

            if (showTypeSelection) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("Income", "Expense").forEach { t ->
                        val isSelected = type == t
                        AppButton(
                            onClick = { type = t },
                            modifier = Modifier.weight(1f),
                            containerColor = if (isSelected) { if (t == "Income") colors.success else colors.warning } else colors.surfaceVariant.copy(alpha = 0.3f),
                            contentColor = if (isSelected) Color.White else colors.textPrimary
                        ) { Text(t) }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AppButton(
                text = "Confirm ${if (type == "Income") "Income" else "Expense"}",
                onClick = {
                    val amountDouble = amount.toDoubleOrNull() ?: 0.0
                    selectedWallet?.let { onConfirm(it.id, amountDouble, type, category, note) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0 && selectedWallet != null && category.isNotBlank()
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
