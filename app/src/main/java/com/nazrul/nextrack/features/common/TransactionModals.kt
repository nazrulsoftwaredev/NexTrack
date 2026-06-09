package com.nazrul.nextrack.features.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nazrul.nextrack.core.domain.model.Item
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.textField.SearchSuggestionTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.rounded.Category
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private fun cleanWalletType(type: String): String {
    val clean = type.replace("wallet.", "", ignoreCase = true)
        .replace("wallet", "", ignoreCase = true)
        .trim()
    return clean.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailModal(
    transaction: Transaction, onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault()) }
    val colors = NexTheme.colors

    val viewModel: TransactionDetailViewModel = hiltViewModel()
    val wallet by viewModel.wallet.collectAsStateWithLifecycle()
    val networkEntity by viewModel.networkEntity.collectAsStateWithLifecycle()

    LaunchedEffect(transaction.walletId, transaction.networkEntityId) {
        viewModel.loadDetails(transaction.walletId, transaction.networkEntityId)
    }

    val accentColor = when (transaction.type.lowercase()) {
        "income" -> colors.success
        "transfer" -> colors.primary
        else -> colors.error
    }

    val typeIcon = when (transaction.type.lowercase()) {
        "income" -> Icons.Default.ArrowDownward
        "transfer" -> Icons.Default.SwapHoriz
        else -> Icons.Default.ArrowUpward
    }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transaction.category,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = typeIcon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = transaction.type.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "${if (transaction.type.lowercase() == "income") "+" else "-"}${transaction.amount.formatToBDT()}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = accentColor
                )
            }

            HorizontalDivider(color = colors.divider)

            // Confirmation banner for unconfirmed SMS transactions
            val isUnconfirmed = remember(transaction.note) { transaction.note.startsWith("[UNCONFIRMED_SMS]") }
            if (isUnconfirmed) {
                var showWalletSelection by remember { mutableStateOf(false) }
                val allWallets by viewModel.allWallets.collectAsStateWithLifecycle()
                val otherWallets = remember(allWallets, transaction.walletId) {
                    allWallets.filter { it.id != transaction.walletId }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.warning.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Confirm Transaction Source",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.warning
                            )
                        }
                        Text(
                            text = "This transaction was automatically imported from an SMS. Please confirm if this is direct new Income or a Transfer from another wallet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )

                        if (!showWalletSelection) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.confirmAsIncome(transaction)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.success),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("New Income", color = Color.White)
                                }

                                Button(
                                    onClick = { showWalletSelection = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Transfer", color = Color.White)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.deleteTransaction(transaction)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                                border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Delete Transaction")
                            }
                        } else {
                            Text(
                                text = "Select Source Wallet:",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )

                            if (otherWallets.isEmpty()) {
                                Text("No other wallets available", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            } else {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(otherWallets) { w ->
                                        WalletSmallCard(
                                            wallet = w,
                                            isSelected = false,
                                            onClick = {
                                                viewModel.convertToTransfer(transaction, w.id)
                                                onDismiss()
                                            }
                                        )
                                    }
                                }
                            }

                            TextButton(
                                onClick = { showWalletSelection = false },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Back", color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            // Metadata card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.card),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    // Date & Time Row
                    PremiumDetailRow(
                        icon = Icons.Default.DateRange,
                        iconColor = colors.primary,
                        label = "Date & Time",
                        value = dateFormat.format(Date(transaction.date))
                    )

                    HorizontalDivider(color = colors.divider.copy(alpha = 0.5f))

                    // Wallet Row
                    val walletDisplay = wallet?.let { 
                        val cleanedType = cleanWalletType(it.type)
                        "${it.name} • $cleanedType" 
                    } ?: "Loading..."
                    PremiumDetailRow(
                        icon = Icons.Default.AccountBalanceWallet,
                        iconColor = colors.success,
                        label = "Wallet",
                        value = walletDisplay
                    )

                    // Network Entity Row (if present)
                    if (transaction.networkEntityId != null) {
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.5f))
                        val memberDisplay = networkEntity?.let { "${it.name} • ${it.relationshipType}" } ?: "Loading..."
                        PremiumDetailRow(
                            icon = Icons.Default.Person,
                            iconColor = colors.warning,
                            label = "Linked Member",
                            value = memberDisplay
                        )
                    }

                    // Merchant Row (if present)
                    val merchant = transaction.merchant
                    if (!merchant.isNullOrBlank()) {
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.5f))
                        PremiumDetailRow(
                            icon = Icons.Default.ShoppingCart,
                            iconColor = colors.primary,
                            label = "Merchant / Vendor",
                            value = merchant
                        )
                    }

                    // Fee Row (if fee > 0)
                    if (transaction.fee > 0.0) {
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.5f))
                        PremiumDetailRow(
                            icon = Icons.Default.Receipt,
                            iconColor = colors.error,
                            label = "Transaction Fee",
                            value = transaction.fee.formatToBDT()
                        )
                    }

                    // Balance After Row (if present)
                    val balanceAfter = transaction.balanceAfter
                    if (balanceAfter != null) {
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.5f))
                        PremiumDetailRow(
                            icon = Icons.Default.AccountBalance,
                            iconColor = colors.primary,
                            label = "Wallet Balance After",
                            value = balanceAfter.formatToBDT()
                        )
                    }

                    // External Transaction ID (if present)
                    val externalTxId = transaction.transactionId
                    if (!externalTxId.isNullOrBlank()) {
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.5f))
                        PremiumDetailRow(
                            icon = Icons.Default.Info,
                            iconColor = colors.success,
                            label = "External Reference ID",
                            value = externalTxId
                        )
                    }

                    HorizontalDivider(color = colors.divider.copy(alpha = 0.5f))

                    // System Transaction ID
                    PremiumDetailRow(
                        icon = Icons.Default.Info,
                        iconColor = colors.textMuted,
                        label = "System ID",
                        value = "#TRX-${transaction.id}"
                    )
                }
            }

            // Note Section (if present)
            if (transaction.note.isNotBlank()) {
                val displayNote = remember(transaction.note) {
                    transaction.note.replace("[UNCONFIRMED_SMS]", "").trim()
                }
                if (displayNote.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.primary.copy(alpha = 0.04f),
                        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.15f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Notes",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = displayNote,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            AppButton(text = "Close", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PremiumDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddIncomeModal(
    wallets: List<Wallet>,
    items: List<Item>,
    onDismiss: () -> Unit,
    onConfirm: (walletId: Long, amount: Double, category: String, note: String) -> Unit
) {
    AddTransactionModal(
        wallets = wallets,
        items = items,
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
    items: List<Item>,
    onDismiss: () -> Unit,
    onConfirm: (walletId: Long, amount: Double, category: String, note: String) -> Unit
) {
    AddTransactionModal(
        wallets = wallets,
        items = items,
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
    items: List<Item>,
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
    var isCategoryFocused by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        delay(300)
        focusRequester.requestFocus()
    }

    val filteredItems = remember(category, items) {
        if (category.isBlank()) items.take(10)
        else items.filter {
            it.name.contains(category, ignoreCase = true) ||
                    it.category.contains(category, ignoreCase = true)
        }.take(10)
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
                Text(
                    "Select Wallet",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(wallets) { wallet ->
                        WalletSmallCard(
                            wallet = wallet,
                            isSelected = selectedWallet?.id == wallet.id,
                            onClick = { selectedWallet = wallet })
                    }
                }
            }

            AppTextField(
                value = amount,
                onValueChange = {
                    if (it.all { char -> char.isDigit() || char == '.' }) amount = it
                },
                label = "Amount (৳)",
                placeholder = "0.00",
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            // Category Search Input
            SearchSuggestionTextField(
                value = category,
                onValueChange = { category = it },
                label = if (type == "Income") "Source / Item" else "Items",
                placeholder = if (type == "Income") "Search source or items..." else "Enter the items name",
                showSuggestions = isCategoryFocused && filteredItems.isNotEmpty(),
                onSuggestionsDismiss = { isCategoryFocused = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isCategoryFocused = it.isFocused },
                suggestions = {
                    filteredItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    category = item.name
                                    if (amount.isBlank() || amount == "0") {
                                        amount = item.price.toString()
                                    }
                                    focusManager.clearFocus()
                                }
                                .padding(horizontal = spacing.lg, vertical = spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(colors.primary.copy(alpha = 0.1f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Category,
                                    null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(spacing.lg)
                                )
                            }
                            Spacer(Modifier.width(spacing.md))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.name,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                if (item.category.isNotBlank()) {
                                    Text(
                                        item.category,
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Text(
                                item.price.formatToBDT(),
                                color = colors.success,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            )

            AppTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (Optional)",
                placeholder = "Add details...",
                modifier = Modifier.fillMaxWidth(),
                singleLine = false
            )

            if (showTypeSelection) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf("Income", "Expense").forEach { t ->
                        val isSelected = type == t
                        AppButton(
                            onClick = { type = t },
                            modifier = Modifier.weight(1f),
                            containerColor = if (isSelected) {
                                if (t == "Income") colors.success else colors.warning
                            } else colors.surfaceVariant.copy(alpha = 0.3f),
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
                enabled = (amount.toDoubleOrNull()
                    ?: 0.0) > 0 && selectedWallet != null && category.isNotBlank(),
                containerColor = if (type == "Income") colors.success else colors.primary,
                contentColor = Color.White
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewTransactionDetailModal() {

    TransactionDetailModal(
        transaction = Transaction(
            id = 1L,
            walletId = 1L,
            amount = 1250.0,
            type = "Expense",
            category = "Food",
            note = "Dinner with friends",
            date = System.currentTimeMillis()
        ), onDismiss = {})

}

@Preview(showBackground = true)
@Composable
fun PreviewAddExpenseModal() {

    AddExpenseModal(
        wallets = previewWallets,
        items = previewItems,
        onDismiss = {},
        onConfirm = { _, _, _, _ -> })

}

@Preview(showBackground = true)
@Composable
fun PreviewAddIncomeModal() {

    AddIncomeModal(
        wallets = previewWallets,
        items = previewItems,
        onDismiss = {},
        onConfirm = { _, _, _, _ -> })

}

private val previewItems = listOf(
    com.nazrul.nextrack.core.domain.model.Item(name = "Salary", price = 50000.0, category = "Job"),
    com.nazrul.nextrack.core.domain.model.Item(name = "Rice", price = 65.0, category = "Grocery")
)

private val previewWallets = listOf(
    Wallet(
        id = 1L,
        name = "Main Wallet",
        balance = 25000.0,
        type = "Cash",
        accountNumber = "1234567890",
        initialBalance = 20000.0,
        isDefault = true,
        isRemovable = false,
        createdAt = System.currentTimeMillis()
    ),
    Wallet(
        id = 2L,
        name = "Bkash",
        balance = 12000.0,
        type = "Mobile Banking",
        accountNumber = "017XXXXXXXX",
        initialBalance = 10000.0,
        isDefault = false,
        isRemovable = true,
        createdAt = System.currentTimeMillis()
    )
)
private val previewEntities = listOf(
    NetworkEntity(
        id = 1L,
        name = "Salary",
        nickname = "Office",
        phone = "01700000000",
        whatsapp = "01700000000",
        email = "salary@example.com",
        photoUrl = "",
        relationshipType = "Income",
        companyName = "NexTrack Ltd",
        jobTitle = "Developer",
        businessType = "",
        serviceNeeded = "",
        address = "Dhaka",
        facebookPage = "",
        website = "",
        currentProject = "",
        projectType = "",
        eventDate = 0L,
        equipmentInstalled = "",
        budget = 0.0,
        paymentStatus = "Paid",
        creditLimit = 0.0,
        defaultPaymentMethod = "Bank",
        totalBusinessValue = 0.0,
        lastInteraction = System.currentTimeMillis(),
        trustLevel = 5,
        interactionCount = 10,
        trustScore = 95.0f,
        responseRate = 100.0f,
        paymentSpeedScore = 100.0f,
        lastContactDate = System.currentTimeMillis(),
        relationshipStrength = 90f,
        notes = "Monthly salary",
        tags = listOf("income"),
        createdAt = System.currentTimeMillis()
    ),
    NetworkEntity(
        id = 2L,
        name = "Food",
        nickname = "Restaurant",
        phone = "",
        whatsapp = "",
        email = "",
        photoUrl = "",
        relationshipType = "Expense",
        companyName = "",
        jobTitle = "",
        businessType = "",
        serviceNeeded = "",
        address = "",
        facebookPage = "",
        website = "",
        currentProject = "",
        projectType = "",
        eventDate = 0L,
        equipmentInstalled = "",
        budget = 0.0,
        paymentStatus = "",
        creditLimit = 0.0,
        defaultPaymentMethod = "",
        totalBusinessValue = 0.0,
        lastInteraction = System.currentTimeMillis(),
        trustLevel = 3,
        interactionCount = 5,
        trustScore = 70.0.toFloat(),
        responseRate = 80f,
        paymentSpeedScore = 75f,
        lastContactDate = System.currentTimeMillis(),
        relationshipStrength = 60f,
        notes = "Food expense",
        tags = listOf("expense"),
        createdAt = System.currentTimeMillis()
    ),
    NetworkEntity(
        id = 3L,
        name = "Electric Bill",
        nickname = "Utility",
        phone = "",
        whatsapp = "",
        email = "",
        photoUrl = "",
        relationshipType = "Expense",
        companyName = "DESCO",
        jobTitle = "",
        businessType = "Utility",
        serviceNeeded = "",
        address = "",
        facebookPage = "",
        website = "",
        currentProject = "",
        projectType = "",
        eventDate = 0L,
        equipmentInstalled = "",
        budget = 0.0,
        paymentStatus = "Pending",
        creditLimit = 0.0,
        defaultPaymentMethod = "Bkash",
        totalBusinessValue = 0.0,
        lastInteraction = System.currentTimeMillis(),
        trustLevel = 4,
        interactionCount = 3,
        trustScore = 80f,
        responseRate = 90f,
        paymentSpeedScore = 85.0.toFloat(),
        lastContactDate = System.currentTimeMillis(),
        relationshipStrength = 70f,
        notes = "Monthly electricity bill",
        tags = listOf("bill"),
        createdAt = System.currentTimeMillis()
    )
)