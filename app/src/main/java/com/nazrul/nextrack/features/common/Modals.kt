package com.nazrul.nextrack.features.common

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.model.Item
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.textField.InputSearchTextField
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppDropdown
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*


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

            AppButton(
                text = "Close", onClick = onDismiss, modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueItemDetailModal(
    item: DueItem, onDismiss: () -> Unit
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
                        text = item.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (item.isPaid) "Paid" else "Pending",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (item.isPaid) colors.success else colors.warning,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = item.totalPrice.formatToBDT(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = if (item.isPaid) colors.success else colors.textPrimary
                )
            }

            HorizontalDivider(color = colors.divider)

            Row(Modifier.fillMaxWidth()) {
                DetailItem(
                    label = "Quantity", value = "${item.quantity}", modifier = Modifier.weight(1f)
                )
                DetailItem(
                    label = "Unit Price",
                    value = item.unitPrice.formatToBDT(),
                    modifier = Modifier.weight(1f)
                )
            }

            DetailItem(label = "Date & Time", value = dateFormat.format(Date(item.addedAt)))

            DetailItem(label = "Item ID", value = "#ITEM-${item.id}")

            Spacer(modifier = Modifier.height(12.dp))

            AppButton(
                text = "Close", onClick = onDismiss, modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DetailItem(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = NexTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkDetailModal(
    workLog: WorkLog, client: NetworkEntity?, onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val colors = NexTheme.colors

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = workLog.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = workLog.category,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = when (workLog.status) {
                        "Completed" -> colors.success.copy(alpha = 0.1f)
                        "In Progress" -> colors.warning.copy(alpha = 0.1f)
                        else -> colors.primary.copy(alpha = 0.1f)
                    }, shape = RoundedCornerShape(8.dp), border = BorderStroke(
                        1.dp, when (workLog.status) {
                            "Completed" -> colors.success
                            "In Progress" -> colors.warning
                            else -> colors.primary
                        }.copy(alpha = 0.3f)
                    )
                ) {
                    Text(
                        text = workLog.status,
                        color = when (workLog.status) {
                            "Completed" -> colors.success
                            "In Progress" -> colors.warning
                            else -> colors.primary
                        },
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (client != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            client.name.take(1).uppercase(),
                            color = colors.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Client",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Text(
                            client.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.divider)

            Row(Modifier.fillMaxWidth()) {
                DetailItem(
                    label = "Date",
                    value = dateFormat.format(Date(workLog.date)),
                    modifier = Modifier.weight(1f)
                )
                if (workLog.startTime != null) {
                    DetailItem(
                        label = "Time",
                        value = timeFormat.format(Date(workLog.startTime!!)),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (workLog.location.isNotBlank()) {
                DetailItem(label = "Location", value = workLog.location)
            }

            if (workLog.description.isNotBlank()) {
                DetailItem(label = "Description", value = workLog.description)
            }

            Row(Modifier.fillMaxWidth()) {
                DetailItem(
                    label = "Budget",
                    value = "৳${workLog.income.toInt()}",
                    modifier = Modifier.weight(1f)
                )
                DetailItem(
                    label = "Progress",
                    value = "${workLog.progress}%",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            AppButton(
                text = "Close", onClick = onDismiss, modifier = Modifier.fillMaxWidth()
            )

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
private fun AddTransactionModal(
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

    // Auto-focus amount field
    LaunchedEffect(Unit) {
        delay(300) // Wait for bottom sheet animation
        focusRequester.requestFocus()
    }

    // For Source Autocomplete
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
                .navigationBarsPadding() // Important for keyboard
                .imePadding(), // Pushes content above keyboard
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = if (type == "Income") "Quick Income" else "Quick Expense",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            // Wallet Selection as Cards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select Wallet",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(wallets) { wallet ->
                        val isSelected = selectedWallet?.id == wallet.id
                        WalletSmallCard(
                            wallet = wallet,
                            isSelected = isSelected,
                            onClick = { selectedWallet = wallet })
                    }
                }
            }

            // Amount with NumPad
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

            // Category/Source with Autocomplete
            Box {
                AppTextField(
                    value = category,
                    onValueChange = {
                        category = it
                        showSuggestions = it.isNotEmpty()
                    },
                    label = if (type == "Income") "Source" else "Category",
                    placeholder = if (type == "Income") "e.g. Salary, Friend Name" else "e.g. Food, Rent",
                    modifier = Modifier.fillMaxWidth()
                )

                if (showSuggestions && filteredEntities.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 60.dp) // Position below text field
                            .zIndex(1f), // Ensure it's on top
                        color = colors.card,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        tonalElevation = 8.dp
                    ) {
                        Column {
                            filteredEntities.take(3).forEach { entity ->
                                Text(
                                    text = entity.name,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            category = entity.name
                                            showSuggestions = false
                                        }
                                        .padding(16.dp),
                                    color = colors.textPrimary)
                                if (entity != filteredEntities.last()) {
                                    HorizontalDivider(color = colors.divider)
                                }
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

            // Type Toggle (if selection is allowed)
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
                        ) {
                            Text(t)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AppButton(
                text = "Confirm ${if (type == "Income") "Income" else "Expense"}",
                onClick = {
                    val amountDouble = amount.toDoubleOrNull() ?: 0.0
                    selectedWallet?.let {
                        onConfirm(it.id, amountDouble, type, category, note)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0 && selectedWallet != null && category.isNotBlank()
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun WalletSmallCard(
    wallet: Wallet, isSelected: Boolean, onClick: () -> Unit
) {
    val colors = NexTheme.colors
    Box(
        modifier = Modifier
            .width(130.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) colors.primary.copy(alpha = 0.15f) else colors.card)
            .border(
                width = 2.dp,
                color = if (isSelected) colors.primary else colors.borderSubtle,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = Icons.Default.AccountBalanceWallet,
                contentDescription = null,
                tint = if (isSelected) colors.primary else colors.textMuted,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = wallet.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (isSelected) colors.primary else colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = "৳${wallet.balance}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                fontSize = 10.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWalletModal(
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: String, accountNumber: String?, initialBalance: Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Physical") }
    var accountNumber by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("") }

    val walletTypes = listOf("Physical", "MFS", "Bank")
    val focusRequester = remember { FocusRequester() }
    val colors = NexTheme.colors

    LaunchedEffect(Unit) {
        delay(300)
        focusRequester.requestFocus()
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
                text = "Add New Wallet",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "Wallet Name",
                placeholder = "e.g. Personal Cash",
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            AppDropdown(
                label = "Wallet Type",
                options = walletTypes,
                selectedOption = type,
                onOptionSelected = { type = it },
                modifier = Modifier.fillMaxWidth()
            )

            if (type == "MFS" || type == "Bank") {
                AppTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it },
                    label = "Account Number",
                    placeholder = if (type == "MFS") "e.g. 017xxxxxxxx" else "e.g. 1234567890",
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            AppTextField(
                value = balance,
                onValueChange = {
                    if (it.all { char -> char.isDigit() || char == '.' }) balance = it
                },
                label = "Initial Balance",
                placeholder = "0.00",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Spacer(modifier = Modifier.height(8.dp))

            AppButton(
                text = "Create Wallet",
                onClick = {
                    val bal = balance.toDoubleOrNull() ?: 0.0
                    onConfirm(name, type, if (type == "Physical") null else accountNumber, bal)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && type.isNotBlank()
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReceivableModal(
    networkEntities: List<NetworkEntity>,
    onDismiss: () -> Unit,
    onConfirm: (networkEntityId: Long, amount: Double, dueDate: Long, notes: String) -> Unit
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        AddDueContent(
            title = "Who owes you?",
            networkEntities = networkEntities,
            onDismiss = onDismiss,
            onConfirm = { id, amt, date, notes -> onConfirm(id, amt, date, notes) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPayableModal(
    networkEntities: List<NetworkEntity>,
    onDismiss: () -> Unit,
    onConfirm: (networkEntityId: Long, amount: Double, dueDate: Long, notes: String, subType: PayableSubType) -> Unit
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        AddPayableContent(
            networkEntities = networkEntities,
            onDismiss = onDismiss,
            onConfirm = onConfirm
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPayableContent(
    networkEntities: List<NetworkEntity>,
    onDismiss: () -> Unit,
    onConfirm: (networkEntityId: Long, amount: Double, dueDate: Long, notes: String, subType: PayableSubType) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var selectedSubType by remember { mutableStateOf<PayableSubType?>(null) }
    var selectedEntity by remember { mutableStateOf<NetworkEntity?>(null) }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val dateFormat = remember { SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault()) }
    val colors = NexTheme.colors

    val totalSteps = if (selectedSubType == PayableSubType.Store) 2 else 5
    val isLastStep = step >= totalSteps

    LaunchedEffect(step) {
        if (step == 3 && selectedSubType == PayableSubType.Individual) {
            delay(300)
            focusRequester.requestFocus()
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDate)
        DatePickerDialog(onDismissRequest = { showDatePicker = false }, confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let { dueDate = it }
                showDatePicker = false
            }) { Text("OK") }
        }, dismissButton = {
            TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
        }) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    step == 1 -> "What type of payable?"
                    step == 2 && selectedSubType == PayableSubType.Store -> "Which store/company?"
                    step == 2 -> "Who do you owe?"
                    step == 3 -> "How much?"
                    step == 4 -> "What is this for?"
                    else -> "When is the deadline?"
                },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary)
            }
        }

        when (step) {
            1 -> {
                // Sub-type selection
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        onClick = { selectedSubType = PayableSubType.Individual },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selectedSubType == PayableSubType.Individual) colors.primary.copy(alpha = 0.1f) else colors.card,
                        border = BorderStroke(1.dp, if (selectedSubType == PayableSubType.Individual) colors.primary.copy(alpha = 0.3f) else colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.Person, null, tint = if (selectedSubType == PayableSubType.Individual) colors.primary else colors.textSecondary)
                            Column(Modifier.weight(1f)) {
                                Text("Individual", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text("Borrowed money from a person", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            if (selectedSubType == PayableSubType.Individual) Icon(Icons.Default.CheckCircle, null, tint = colors.primary)
                        }
                    }

                    Surface(
                        onClick = { selectedSubType = PayableSubType.Store },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selectedSubType == PayableSubType.Store) colors.primary.copy(alpha = 0.1f) else colors.card,
                        border = BorderStroke(1.dp, if (selectedSubType == PayableSubType.Store) colors.primary.copy(alpha = 0.3f) else colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.Store, null, tint = if (selectedSubType == PayableSubType.Store) colors.primary else colors.textSecondary)
                            Column(Modifier.weight(1f)) {
                                Text("Store / Company", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text("Credit purchases — track items", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            if (selectedSubType == PayableSubType.Store) Icon(Icons.Default.CheckCircle, null, tint = colors.primary)
                        }
                    }
                }
            }

            2 -> {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    var clientQuery by remember { mutableStateOf("") }
                    var showClientSuggestions by remember { mutableStateOf(false) }
                    val filteredEntities = remember(clientQuery, networkEntities) {
                        if (clientQuery.isBlank()) networkEntities.take(5)
                        else networkEntities.filter { it.name.contains(clientQuery, ignoreCase = true) }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Select Person", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)

                        if (selectedEntity == null) {
                            InputSearchTextField(
                                value = clientQuery,
                                onValueChange = { clientQuery = it; showClientSuggestions = true },
                                placeholder = "Type to search...",
                                modifier = Modifier.fillMaxWidth()
                            )
                            AnimatedVisibility(
                                visible = showClientSuggestions && filteredEntities.isNotEmpty(),
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                SuggestionContainer {
                                    LazyColumn {
                                        items(filteredEntities) { entity ->
                                            SuggestionRow(
                                                title = entity.name, subtitle = "Contact",
                                                icon = Icons.Default.Person, color = colors.primary,
                                                onClick = { selectedEntity = entity; showClientSuggestions = false; clientQuery = "" }
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.primary.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth().clickable { selectedEntity = null }
                            ) {
                                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Person, null, tint = colors.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Text(selectedEntity!!.name, color = colors.textPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Icon(Icons.Default.Close, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                AppTextField(
                    value = amount,
                    onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) amount = it },
                    label = "Amount (৳)",
                    placeholder = "0.00",
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }

            4 -> {
                AppTextField(
                    value = notes, onValueChange = { notes = it },
                    label = "Notes", placeholder = "e.g. Internet Bill for Jan",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            5 -> {
                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.CalendarToday, null, tint = colors.primary)
                        Column {
                            Text("Expected Date", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(dateFormat.format(Date(dueDate)), style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 1) {
                AppButton(
                    text = "Back", onClick = { step-- },
                    modifier = Modifier.weight(1f),
                    containerColor = colors.surfaceVariant.copy(alpha = 0.3f),
                    contentColor = colors.textPrimary
                )
            }
            AppButton(
                text = if (isLastStep) (if (selectedSubType == PayableSubType.Store) "Create Store Due" else "Save Due") else "Continue",
                onClick = {
                    if (!isLastStep) step++
                    else {
                        val amt = if (selectedSubType == PayableSubType.Store) 0.0 else (amount.toDoubleOrNull() ?: 0.0)
                        val finalDate = if (selectedSubType == PayableSubType.Store) System.currentTimeMillis() else dueDate
                        selectedEntity?.let { selectedSubType?.let { st -> onConfirm(it.id, amt, finalDate, notes, st) } }
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = when (step) {
                    1 -> selectedSubType != null
                    2 -> selectedEntity != null
                    3 -> amount.isNotBlank()
                    else -> true
                }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDueContent(
    title: String,
    networkEntities: List<NetworkEntity>,
    onDismiss: () -> Unit,
    onConfirm: (networkEntityId: Long, amount: Double, dueDate: Long, notes: String) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var selectedEntity by remember { mutableStateOf<NetworkEntity?>(null) }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val dateFormat = remember { SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault()) }
    val colors = NexTheme.colors

    LaunchedEffect(step) {
        if (step == 2) {
            delay(300)
            focusRequester.requestFocus()
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDate)
        DatePickerDialog(onDismissRequest = { showDatePicker = false }, confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let { dueDate = it }
                showDatePicker = false
            }) { Text("OK") }
        }, dismissButton = {
            TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
        }) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (step) {
                    1 -> title
                    2 -> "How much?"
                    3 -> "What is this for?"
                    else -> "When is the deadline?"
                },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary)
            }
        }

        when (step) {
            1 -> {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    var clientQuery by remember { mutableStateOf("") }
                    var showClientSuggestions by remember { mutableStateOf(false) }
                    val filteredEntities = remember(clientQuery, networkEntities) {
                        if (clientQuery.isBlank()) networkEntities.take(5)
                        else networkEntities.filter { it.name.contains(clientQuery, ignoreCase = true) }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Select Person",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )

                        if (selectedEntity == null) {
                            InputSearchTextField(
                                value = clientQuery,
                                onValueChange = { clientQuery = it; showClientSuggestions = true },
                                placeholder = "Type to search...",
                                modifier = Modifier.fillMaxWidth()
                            )

                            AnimatedVisibility(
                                visible = showClientSuggestions && filteredEntities.isNotEmpty(),
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                SuggestionContainer {
                                    LazyColumn {
                                        items(filteredEntities) { entity ->
                                            SuggestionRow(
                                                title = entity.name,
                                                subtitle = "Contact",
                                                icon = Icons.Default.Person,
                                                color = colors.primary,
                                                onClick = {
                                                    selectedEntity = entity
                                                    showClientSuggestions = false
                                                    clientQuery = ""
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.primary.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth().clickable { selectedEntity = null }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Person, null, tint = colors.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        selectedEntity!!.name,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Default.Close,
                                        null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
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
            }

            3 -> {
                AppTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes",
                    placeholder = "e.g. Internet Bill for Jan",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            4 -> {
                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.primary)
                        Column {
                            Text(
                                text = "Expected Date",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = dateFormat.format(Date(dueDate)),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 1) {
                AppButton(
                    text = "Back",
                    onClick = { step-- },
                    modifier = Modifier.weight(1f),
                    containerColor = colors.surfaceVariant.copy(alpha = 0.3f),
                    contentColor = colors.textPrimary
                )
            }

            AppButton(
                text = if (step < 4) "Continue" else "Save Due", onClick = {
                    if (step < 4) step++
                    else {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        selectedEntity?.let {
                            onConfirm(it.id, amt, dueDate, notes)
                        }
                    }
                }, modifier = Modifier.weight(1f), enabled = when (step) {
                    1 -> selectedEntity != null
                    2 -> amount.isNotBlank()
                    else -> true
                }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDueItemModal(
    items: List<Item> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (items: List<DueItemSelection>, date: Long) -> Unit,
    onCreateItem: (name: String, price: Double, category: String) -> Unit
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        AddDueItemContent(
            items = items,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
            onCreateItem = onCreateItem
        )
    }
}

data class DueItemSelection(
    val item: Item,
    val quantity: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDueItemContent(
    items: List<Item> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (items: List<DueItemSelection>, date: Long) -> Unit,
    onCreateItem: (name: String, price: Double, category: String) -> Unit
) {
    var selectedDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCreateItemDialog by remember { mutableStateOf(false) }

    // State for the items being added to the due
    val selectedItems = remember { mutableStateListOf<DueItemSelection>() }
    
    // State for the current item being searched/added
    var searchQuery by remember { mutableStateOf("") }
    var currentItem by remember { mutableStateOf<Item?>(null) }
    var currentQuantity by remember { mutableStateOf("1") }
    var isSearchFocused by remember { mutableStateOf(false) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val colors = NexTheme.colors

    val createdItems = remember { mutableStateListOf<Item>() }
    val availableItems = (items + createdItems)
        .distinctBy { item ->
            item.name.trim().lowercase(Locale.getDefault()) to
                item.price to
                item.category.trim().lowercase(Locale.getDefault())
        }
        .sortedBy { it.name.lowercase(Locale.getDefault()) }

    val filteredSuggestions = remember(searchQuery, availableItems) {
        if (searchQuery.isBlank()) availableItems.take(5)
        else availableItems.filter { 
            it.name.contains(searchQuery, ignoreCase = true) || 
            it.category.contains(searchQuery, ignoreCase = true) 
        }.take(10)
    }

    val groupedSuggestions = remember(filteredSuggestions) {
        filteredSuggestions.groupBy { it.category.ifBlank { "General" } }
    }

    val totalAmount = selectedItems.sumOf { it.item.price * it.quantity }
    val dateFormat = remember { SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault()) }

    if (showCreateItemDialog) {
        CreateItemDialog(
            onDismiss = { showCreateItemDialog = false },
            onSave = { name, price, category ->
                val newItem = Item(
                    id = System.nanoTime(),
                    name = name.trim(),
                    price = price,
                    category = category.trim()
                )
                createdItems.add(newItem)
                currentItem = newItem
                searchQuery = newItem.name
                onCreateItem(newItem.name, newItem.price, newItem.category)
                showCreateItemDialog = false
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
        DatePickerDialog(onDismissRequest = { showDatePicker = false }, confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let { selectedDate = it }
                showDatePicker = false
            }) { Text("OK") }
        }, dismissButton = {
            TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
        }) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Add Due Items",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary)
            }
        }

        // 1. Added Items List (Top)
        if (selectedItems.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Added Items",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "${selectedItems.size} items",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
                
                selectedItems.forEachIndexed { index, selection ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(colors.success.copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                selection.item.name.take(1).uppercase(),
                                color = colors.success,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selection.item.name,
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selection.quantity.toInt()} x ${selection.item.price.formatToBDT()}",
                                color = colors.textSecondary,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(
                            text = (selection.quantity * selection.item.price).formatToBDT(),
                            color = colors.success,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        IconButton(
                            onClick = { selectedItems.removeAt(index) },
                            modifier = Modifier.size(32.dp).padding(start = 4.dp)
                        ) {
                            Icon(Icons.Default.RemoveCircleOutline, null, tint = colors.error.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                        }
                    }
                }
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = colors.divider)
                
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Total Amount", color = colors.textSecondary, style = MaterialTheme.typography.labelLarge)
                    Text(totalAmount.formatToBDT(), color = colors.success, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                }
            }
        }

        // 2. Add Another Item Section
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Add Another Item",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 4.dp)
            )

            // Search Box
            Box(modifier = Modifier.fillMaxWidth()) {
                Column {
                    InputSearchTextField(
                        value = searchQuery,
                        onValueChange = { 
                            searchQuery = it
                            if (currentItem?.name != it) currentItem = null
                        },
                        placeholder = "Type item name...",
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isSearchFocused = it.isFocused },
                        brandColor = colors.primary
                    )

                    AnimatedVisibility(
                        visible = isSearchFocused && groupedSuggestions.isNotEmpty() && currentItem == null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                        modifier = Modifier.zIndex(10f)
                    ) {
                        SuggestionContainer {
                            LazyColumn {
                                groupedSuggestions.forEach { (category, suggestions) ->
                                    item {
                                        Text(
                                            category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.primary,
                                            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    items(suggestions) { item ->
                                        SuggestionRow(
                                            title = item.name,
                                            subtitle = item.price.formatToBDT(),
                                            icon = Icons.Rounded.Category,
                                            color = colors.textSecondary,
                                            onClick = {
                                                currentItem = item
                                                searchQuery = item.name
                                                focusManager.clearFocus()
                                            }
                                        )
                                    }
                                }
                                item {
                                    TextButton(
                                        onClick = { showCreateItemDialog = true },
                                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                                    ) {
                                        Icon(Icons.Default.AddCircle, null, modifier = Modifier.size(18.dp), tint = colors.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Create New Preset", color = colors.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quantity and Add Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                AppTextField(
                    value = currentQuantity,
                    onValueChange = { if (it.isEmpty() || it.all { ch -> ch.isDigit() || ch == '.' }) currentQuantity = it },
                    label = "Quantity",
                    placeholder = "1",
                    modifier = Modifier.weight(0.35f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                AppButton(
                    text = "Add to List",
                    onClick = {
                        currentItem?.let { item ->
                            val qty = currentQuantity.toDoubleOrNull() ?: 1.0
                            selectedItems.add(DueItemSelection(item, qty))
                            // Reset input
                            currentItem = null
                            searchQuery = ""
                            currentQuantity = "1"
                        }
                    },
                    modifier = Modifier.weight(0.65f).height(56.dp),
                    enabled = currentItem != null && currentQuantity.isNotEmpty(),
                    containerColor = colors.primary.copy(alpha = 0.15f),
                    contentColor = colors.primary
                )
            }
        }

        // 3. Date Selection
        Surface(
            onClick = { showDatePicker = true },
            shape = RoundedCornerShape(16.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.primary)
                Column {
                    Text(
                        text = "Expected Deadline",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = dateFormat.format(Date(selectedDate)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 4. Final Action Button
        AppButton(
            text = "Save All Items",
            onClick = {
                if (selectedItems.isNotEmpty()) {
                    onConfirm(selectedItems.toList(), selectedDate)
                }
            },
            modifier = Modifier.fillMaxWidth().height(60.dp),
            enabled = selectedItems.isNotEmpty()
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateItemDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, price: Double, category: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    val canSave = name.isNotBlank() && price.toDoubleOrNull() != null
    val colors = NexTheme.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Text("Create New Item", color = colors.textPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Item name",
                    placeholder = "Rice, Oil, Cigarettes...",
                    modifier = Modifier.fillMaxWidth()
                )

                AppTextField(
                    value = price,
                    onValueChange = {
                        if (it.isEmpty() || it.all { ch -> ch.isDigit() || ch == '.' }) price = it
                    },
                    label = "Unit price (৳)",
                    placeholder = "0.00",
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                AppTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = "Category (optional)",
                    placeholder = "Groceries, Bills...",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { price.toDoubleOrNull()?.let { onSave(name.trim(), it, category.trim()) } },
                enabled = canSave
            ) { Text("Save", color = colors.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentModal(
    due: Due,
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onConfirm: (walletId: Long, amount: Double) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf(wallets.firstOrNull()) }
    val focusRequester = remember { FocusRequester() }
    val remainingAmount = due.totalAmount - due.paidAmount
    val colors = NexTheme.colors

    LaunchedEffect(Unit) {
        delay(300)
        focusRequester.requestFocus()
    }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = if (due.type == DueType.Receivable) "Record Payment" else "Make Payment",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            Text(
                text = "Remaining: ${remainingAmount.formatToBDT()}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            // Quick Amount Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickAmountButton(
                    label = "25%",
                    onClick = { amount = (remainingAmount * 0.25).toString() },
                    modifier = Modifier.weight(1f)
                )
                QuickAmountButton(
                    label = "50%",
                    onClick = { amount = (remainingAmount * 0.50).toString() },
                    modifier = Modifier.weight(1f)
                )
                QuickAmountButton(
                    label = "Full",
                    onClick = { amount = remainingAmount.toString() },
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select Wallet",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(wallets) { wallet ->
                        val isSelected = selectedWallet?.id == wallet.id
                        WalletSmallCard(
                            wallet = wallet,
                            isSelected = isSelected,
                            onClick = { selectedWallet = wallet })
                    }
                }
            }

            AppTextField(
                value = amount,
                onValueChange = {
                    if (it.all { char -> char.isDigit() || char == '.' }) amount = it
                },
                label = "Payment Amount",
                placeholder = remainingAmount.toString(),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            AppButton(
                text = "Confirm Payment",
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    // Overpayment protection
                    val finalAmt = if (amt > remainingAmount) remainingAmount else amt
                    selectedWallet?.let {
                        onConfirm(it.id, finalAmt)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0 && selectedWallet != null
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuickAmountButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(8.dp),
        color = colors.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SuggestionContainer(content: @Composable () -> Unit) {
    val colors = NexTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .zIndex(10f),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle),
        tonalElevation = 8.dp,
    ) {
        Box(modifier = Modifier.heightIn(max = 200.dp)) {
            content()
        }
    }
}

@Composable
private fun SuggestionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }
        Icon(
            Icons.Default.NorthWest,
            null,
            tint = colors.textMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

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

    LaunchedEffect(Unit) {
        delay(300)
        focusRequester.requestFocus()
    }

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
            Text("Record Project Expense", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)

            AppTextField(
                value = amount,
                onValueChange = { if (it.all { ch -> ch.isDigit() || ch == '.' }) amount = it },
                label = "Amount (৳)",
                placeholder = "0.00",
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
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
                Text("Paid From", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(wallets) { wallet ->
                        WalletSmallCard(wallet = wallet, isSelected = selectedWallet?.id == wallet.id, onClick = { selectedWallet = wallet })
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
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    selectedWallet?.let { onConfirm(amt, category, it.id, note) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0 && selectedWallet != null
            )
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloseProjectModal(
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onConfirm: (finalCost: Double, walletId: Long, markAsDue: Boolean, dueAmount: Double) -> Unit
) {
    var finalCost by remember { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf(wallets.firstOrNull()) }
    var markAsDue by remember { mutableStateOf(false) }
    val colors = NexTheme.colors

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
            Text("Finish & Close Project", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            Text(if (markAsDue) "Enter the amount the customer still owes you." else "Enter the amount the customer paid you for this project.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

            AppTextField(
                value = finalCost,
                onValueChange = { if (it.all { ch -> ch.isDigit() || ch == '.' }) finalCost = it },
                label = if (markAsDue) "Due Amount (৳)" else "Payment Received (৳)",
                placeholder = "0.00",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Receive Into", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(wallets) { wallet ->
                        WalletSmallCard(wallet = wallet, isSelected = selectedWallet?.id == wallet.id, onClick = { selectedWallet = wallet })
                    }
                }
            }

            val total = finalCost.toDoubleOrNull() ?: 0.0
            
            Surface(
                color = (if (markAsDue) colors.warning else colors.success).copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, (if (markAsDue) colors.warning else colors.success).copy(alpha = 0.2f))
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (markAsDue) "Due Amount" else "Payment Amount", color = colors.textPrimary)
                    Text(total.formatToBDT(), color = if (markAsDue) colors.warning else colors.success, fontWeight = FontWeight.Bold)
                }
            }

            // Mark as Due option
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = markAsDue, onCheckedChange = { markAsDue = it })
                Spacer(Modifier.width(8.dp))
                Text("Mark remaining as Due", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            }

            AppButton(
                text = "Finish Project",
                onClick = {
                    val f = finalCost.toDoubleOrNull() ?: 0.0
                    selectedWallet?.let { onConfirm(f, it.id, markAsDue, f) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = selectedWallet != null
            )
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
