package com.nazrul.nextrack.features.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DueItem
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppDropdown
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.theme.Error
import com.nazrul.nextrack.core.ui.theme.Primary
import com.nazrul.nextrack.core.ui.theme.Success
import com.nazrul.nextrack.core.ui.theme.Surface
import com.nazrul.nextrack.core.ui.theme.Warning
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailModal(
    transaction: Transaction, onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault()) }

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
                        color = Color.White
                    )
                    Text(
                        text = transaction.type,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (transaction.type == "Income") Success else Warning,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "${if (transaction.type == "Income") "+" else "-"} ${transaction.amount.formatToBDT()}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = if (transaction.type == "Income") Success else Error
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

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
                        color = Color.White
                    )
                    Text(
                        text = if (item.isPaid) "Paid" else "Pending",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (item.isPaid) Success else Warning,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = item.totalPrice.formatToBDT(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = if (item.isPaid) Success else Color.White
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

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
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.6f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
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
                        color = Color.White
                    )
                    Text(
                        text = workLog.category,
                        style = MaterialTheme.typography.labelLarge,
                        color = Primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = when (workLog.status) {
                        "Completed" -> Success.copy(alpha = 0.1f)
                        "In Progress" -> Warning.copy(alpha = 0.1f)
                        else -> Primary.copy(alpha = 0.1f)
                    }, shape = RoundedCornerShape(8.dp), border = BorderStroke(
                        1.dp, when (workLog.status) {
                            "Completed" -> Success
                            "In Progress" -> Warning
                            else -> Primary
                        }.copy(alpha = 0.3f)
                    )
                ) {
                    Text(
                        text = workLog.status,
                        color = when (workLog.status) {
                            "Completed" -> Success
                            "In Progress" -> Warning
                            else -> Primary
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
                        .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                        .padding(12.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            client.name.take(1).uppercase(),
                            color = Primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Client",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                        Text(
                            client.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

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
                color = Color.White
            )

            // Wallet Selection as Cards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select Wallet",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.6f)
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
                        color = Surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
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
                                    color = Color.White)
                                if (entity != filteredEntities.last()) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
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
                                if (t == "Income") Success else Warning
                            } else Color.White.copy(alpha = 0.1f),
                            contentColor = if (isSelected) Color.Black else Color.White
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
                enabled = amount.isNotBlank() && selectedWallet != null && category.isNotBlank()
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun WalletSmallCard(
    wallet: Wallet, isSelected: Boolean, onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(130.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) Primary.copy(alpha = 0.15f) else Surface)
            .border(
                width = 2.dp,
                color = if (isSelected) Primary else Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = Icons.Default.AccountBalanceWallet,
                contentDescription = null,
                tint = if (isSelected) Primary else Color.White.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = wallet.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (isSelected) Primary else Color.White,
                maxLines = 1
            )
            Text(
                text = "৳${wallet.balance}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.6f),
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
                color = Color.White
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
fun AddDueModal(
    networkEntities: List<NetworkEntity>,
    onDismiss: () -> Unit,
    onConfirm: (networkEntityId: Long, amount: Double, dueDate: Long, type: DueType, notes: String) -> Unit
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        AddDueContent(
            networkEntities = networkEntities, onDismiss = onDismiss, onConfirm = onConfirm
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDueContent(
    networkEntities: List<NetworkEntity>,
    onDismiss: () -> Unit,
    onConfirm: (networkEntityId: Long, amount: Double, dueDate: Long, type: DueType, notes: String) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var selectedType by remember { mutableStateOf(DueType.Receivable) }
    var selectedEntity by remember { mutableStateOf<NetworkEntity?>(null) }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val dateFormat = remember { SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault()) }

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
            .navigationBarsPadding()
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = when (step) {
                1 -> if (selectedType == DueType.Receivable) "Who owes you?" else "Who do you owe?"
                2 -> "How much?"
                3 -> "What is this for?"
                else -> if (selectedType == DueType.Receivable) "When will they pay?" else "When will you pay?"
            },
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        when (step) {
            1 -> {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            DueType.Receivable to "Receivable", DueType.Payable to "Payable"
                        ).forEach { (type, label) ->
                            val isSelected = selectedType == type
                            Surface(
                                onClick = { selectedType = type },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) Primary.copy(alpha = 0.2f) else Color.White.copy(
                                    alpha = 0.05f
                                ),
                                border = if (isSelected) BorderStroke(1.dp, Primary) else null,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(12.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    color = if (isSelected) Primary else Color.White
                                )
                            }
                        }
                    }

                    AppDropdown(
                        label = "Select Person",
                        options = networkEntities,
                        selectedOption = selectedEntity,
                        onOptionSelected = { selectedEntity = it },
                        optionToString = { it.name },
                        modifier = Modifier.fillMaxWidth()
                    )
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
                    color = Color.White.copy(alpha = 0.05f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = Primary)
                        Column {
                            Text(
                                text = if (selectedType == DueType.Receivable) "Expected Payment Date" else "Planned Payment Date",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                            Text(
                                text = dateFormat.format(Date(dueDate)),
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White,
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
                    containerColor = Color.White.copy(alpha = 0.1f)
                )
            }

            AppButton(
                text = if (step < 4) "Continue" else "Save Due", onClick = {
                    if (step < 4) step++
                    else {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        selectedEntity?.let {
                            onConfirm(it.id, amt, dueDate, selectedType, notes)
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
                color = Color.White
            )

            Text(
                text = "Remaining: ${remainingAmount.formatToBDT()}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.6f)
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
                    color = Color.White.copy(alpha = 0.6f)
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
                enabled = amount.isNotBlank() && selectedWallet != null
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuickAmountButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
