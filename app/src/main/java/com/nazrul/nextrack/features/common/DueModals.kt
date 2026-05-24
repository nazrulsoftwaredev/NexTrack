package com.nazrul.nextrack.features.common

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.model.Item
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.textField.InputSearchTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueItemDetailModal(
    item: DueItem, onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault()) }
    val colors = NexTheme.colors

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(item.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Text(if (item.isPaid) "Paid" else "Pending", style = MaterialTheme.typography.labelLarge, color = if (item.isPaid) colors.success else colors.warning, fontWeight = FontWeight.Bold)
                }
                Text(item.totalPrice.formatToBDT(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = if (item.isPaid) colors.success else colors.textPrimary)
            }
            HorizontalDivider(color = colors.divider)
            Row(Modifier.fillMaxWidth()) {
                DetailItem(label = "Quantity", value = "${item.quantity}", modifier = Modifier.weight(1f))
                DetailItem(label = "Unit Price", value = item.unitPrice.formatToBDT(), modifier = Modifier.weight(1f))
            }
            DetailItem(label = "Date & Time", value = dateFormat.format(Date(item.addedAt)))
            DetailItem(label = "Item ID", value = "#ITEM-${item.id}")
            Spacer(modifier = Modifier.height(12.dp))
            AppButton(text = "Close", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentModal(
    due: Due, wallets: List<Wallet>, onDismiss: () -> Unit,
    onConfirm: (walletId: Long, amount: Double) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf(wallets.firstOrNull()) }
    val focusRequester = remember { FocusRequester() }
    val remainingAmount = due.totalAmount - due.paidAmount
    val colors = NexTheme.colors

    LaunchedEffect(Unit) { delay(300); focusRequester.requestFocus() }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = if (due.type == DueType.Receivable) "Record Payment" else "Make Payment",
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary
            )
            Text("Remaining: ${remainingAmount.formatToBDT()}", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickAmountButton(label = "25%", onClick = { amount = (remainingAmount * 0.25).toString() }, modifier = Modifier.weight(1f))
                QuickAmountButton(label = "50%", onClick = { amount = (remainingAmount * 0.50).toString() }, modifier = Modifier.weight(1f))
                QuickAmountButton(label = "Full", onClick = { amount = remainingAmount.toString() }, modifier = Modifier.weight(1f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Wallet", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(wallets) { wallet ->
                        WalletSmallCard(wallet = wallet, isSelected = selectedWallet?.id == wallet.id, onClick = { selectedWallet = wallet })
                    }
                }
            }

            AppTextField(
                value = amount,
                onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) amount = it },
                label = "Payment Amount", placeholder = remainingAmount.toString(),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            AppButton(
                text = "Confirm Payment",
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val finalAmt = if (amt > remainingAmount) remainingAmount else amt
                    selectedWallet?.let { onConfirm(it.id, finalAmt) }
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
fun AddReceivableModal(
    networkEntities: List<NetworkEntity>,
    onDismiss: () -> Unit,
    activeProjects: List<WorkLog> = emptyList(),
    onConfirm: (networkEntityId: Long, amount: Double, dueDate: Long, notes: String, workLogId: Long?) -> Unit
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        AddDueContent(
            title = "Who owes you?",
            networkEntities = networkEntities,
            activeProjects = activeProjects,
            onDismiss = onDismiss,
            onConfirm = { id, amt, date, notes, workLogId -> onConfirm(id, amt, date, notes, workLogId) }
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
        if (step == 3 && selectedSubType == PayableSubType.Individual) { delay(300); focusRequester.requestFocus() }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDate)
        DatePickerDialog(onDismissRequest = { showDatePicker = false }, confirmButton = {
            TextButton(onClick = { datePickerState.selectedDateMillis?.let { dueDate = it }; showDatePicker = false }) { Text("OK") }
        }, dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp).verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when {
                    step == 1 -> "What type of payable?"
                    step == 2 && selectedSubType == PayableSubType.Store -> "Which store/company?"
                    step == 2 -> "Who do you owe?"
                    step == 3 -> "How much?"
                    step == 4 -> "What is this for?"
                    else -> "When is the deadline?"
                },
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary) }
        }

        when (step) {
            1 -> {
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
            2 -> PersonSelectionStep(networkEntities = networkEntities, selectedEntity = selectedEntity, onEntitySelected = { selectedEntity = it })
            3 -> {
                AppTextField(
                    value = amount, onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) amount = it },
                    label = "Amount (৳)", placeholder = "0.00",
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
            4 -> AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes", placeholder = "e.g. Internet Bill for Jan", modifier = Modifier.fillMaxWidth())
            5 -> DateSelectionStep(dueDate = dueDate, onShowDatePicker = { showDatePicker = true })
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 1) {
                AppButton(text = "Back", onClick = { step-- }, modifier = Modifier.weight(1f), containerColor = colors.surfaceVariant.copy(alpha = 0.3f), contentColor = colors.textPrimary)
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
                enabled = when (step) { 1 -> selectedSubType != null; 2 -> selectedEntity != null; 3 -> amount.isNotBlank(); else -> true }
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
    activeProjects: List<WorkLog> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (networkEntityId: Long, amount: Double, dueDate: Long, notes: String, workLogId: Long?) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var selectedEntity by remember { mutableStateOf<NetworkEntity?>(null) }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedProject by remember { mutableStateOf<WorkLog?>(null) }

    val focusRequester = remember { FocusRequester() }
    val dateFormat = remember { SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault()) }
    val colors = NexTheme.colors

    LaunchedEffect(step) { if (step == 2) { delay(300); focusRequester.requestFocus() } }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDate)
        DatePickerDialog(onDismissRequest = { showDatePicker = false }, confirmButton = {
            TextButton(onClick = { datePickerState.selectedDateMillis?.let { dueDate = it }; showDatePicker = false }) { Text("OK") }
        }, dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp).verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when (step) { 1 -> title; 2 -> "How much?"; 3 -> "What is this for?"; else -> "When is the deadline?" },
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary) }
        }

        when (step) {
            1 -> PersonSelectionStep(networkEntities = networkEntities, selectedEntity = selectedEntity, onEntitySelected = { selectedEntity = it })
            2 -> {
                AppTextField(
                    value = amount, onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) amount = it },
                    label = "Amount (৳)", placeholder = "0.00",
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
            3 -> {
                AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes", placeholder = "e.g. Internet Bill for Jan", modifier = Modifier.fillMaxWidth())
                val clientProjects = remember(selectedEntity, activeProjects) {
                    selectedEntity?.let { entity -> activeProjects.filter { it.networkEntityId == entity.id } } ?: emptyList()
                }
                if (clientProjects.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Link to Project (optional)", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        clientProjects.forEach { project ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selectedProject?.id == project.id) colors.primary.copy(alpha = 0.1f) else colors.card,
                                border = BorderStroke(1.dp, if (selectedProject?.id == project.id) colors.primary.copy(alpha = 0.3f) else colors.borderSubtle),
                                modifier = Modifier.fillMaxWidth().clickable { selectedProject = if (selectedProject?.id == project.id) null else project }
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Work, null, tint = if (selectedProject?.id == project.id) colors.primary else colors.textMuted, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(project.title, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    if (selectedProject?.id == project.id) Icon(Icons.Default.CheckCircle, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            4 -> DateSelectionStep(dueDate = dueDate, onShowDatePicker = { showDatePicker = true })
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 1) {
                AppButton(text = "Back", onClick = { step-- }, modifier = Modifier.weight(1f), containerColor = colors.surfaceVariant.copy(alpha = 0.3f), contentColor = colors.textPrimary)
            }
            AppButton(
                text = if (step < 4) "Continue" else "Save Due",
                onClick = {
                    if (step < 4) step++
                    else { val amt = amount.toDoubleOrNull() ?: 0.0; selectedEntity?.let { onConfirm(it.id, amt, dueDate, notes, selectedProject?.id) } }
                },
                modifier = Modifier.weight(1f),
                enabled = when (step) { 1 -> selectedEntity != null; 2 -> amount.isNotBlank(); else -> true }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PersonSelectionStep(
    networkEntities: List<NetworkEntity>,
    selectedEntity: NetworkEntity?,
    onEntitySelected: (NetworkEntity?) -> Unit
) {
    val colors = NexTheme.colors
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
                    value = clientQuery, onValueChange = { clientQuery = it; showClientSuggestions = true },
                    placeholder = "Type to search...", modifier = Modifier.fillMaxWidth()
                )
                AnimatedVisibility(visible = showClientSuggestions && filteredEntities.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    SuggestionContainer {
                        LazyColumn {
                            items(filteredEntities) { entity ->
                                SuggestionRow(title = entity.name, subtitle = "Contact", icon = Icons.Default.Person, color = colors.primary, onClick = { onEntitySelected(entity); showClientSuggestions = false; clientQuery = "" })
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp), color = colors.primary.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth().clickable { onEntitySelected(null) }
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, null, tint = colors.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(selectedEntity.name, color = colors.textPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.Close, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DateSelectionStep(dueDate: Long, onShowDatePicker: () -> Unit) {
    val colors = NexTheme.colors
    val dateFormat = remember { SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault()) }
    Surface(
        onClick = onShowDatePicker, shape = RoundedCornerShape(12.dp), color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle), modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.primary)
            Column {
                Text("Expected Date", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Text(dateFormat.format(Date(dueDate)), style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, fontWeight = FontWeight.Bold)
            }
        }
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
        AddDueItemContent(items = items, onDismiss = onDismiss, onConfirm = onConfirm, onCreateItem = onCreateItem)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDueItemContent(
    items: List<Item> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (items: List<DueItemSelection>, date: Long) -> Unit,
    onCreateItem: (name: String, price: Double, category: String) -> Unit
) {
    var selectedDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCreateItemDialog by remember { mutableStateOf(false) }
    val selectedItems = remember { mutableStateListOf<DueItemSelection>() }
    var searchQuery by remember { mutableStateOf("") }
    var currentItem by remember { mutableStateOf<Item?>(null) }
    var currentQuantity by remember { mutableStateOf("1") }
    var isSearchFocused by remember { mutableStateOf(false) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val colors = NexTheme.colors

    val createdItems = remember { mutableStateListOf<Item>() }
    val availableItems = (items + createdItems)
        .distinctBy { item -> item.name.trim().lowercase(Locale.getDefault()) to item.price to item.category.trim().lowercase(Locale.getDefault()) }
        .sortedBy { it.name.lowercase(Locale.getDefault()) }

    val filteredSuggestions = remember(searchQuery, availableItems) {
        if (searchQuery.isBlank()) availableItems.take(5)
        else availableItems.filter { it.name.contains(searchQuery, ignoreCase = true) || it.category.contains(searchQuery, ignoreCase = true) }.take(10)
    }
    val groupedSuggestions = remember(filteredSuggestions) { filteredSuggestions.groupBy { it.category.ifBlank { "General" } } }
    val totalAmount = selectedItems.sumOf { it.item.price * it.quantity }
    val dateFormat = remember { SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault()) }

    if (showCreateItemDialog) {
        CreateItemDialog(
            onDismiss = { showCreateItemDialog = false },
            onSave = { name, price, category ->
                val newItem = Item(id = System.nanoTime(), name = name.trim(), price = price, category = category.trim())
                createdItems.add(newItem); currentItem = newItem; searchQuery = newItem.name
                onCreateItem(newItem.name, newItem.price, newItem.category); showCreateItemDialog = false
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
        DatePickerDialog(onDismissRequest = { showDatePicker = false }, confirmButton = {
            TextButton(onClick = { datePickerState.selectedDateMillis?.let { selectedDate = it }; showDatePicker = false }) { Text("OK") }
        }, dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Add Due Items", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary) }
        }

        // Added Items List
        if (selectedItems.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().background(colors.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(20.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Added Items", style = MaterialTheme.typography.labelMedium, color = colors.primary, fontWeight = FontWeight.Black)
                    Text("${selectedItems.size} items", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
                selectedItems.forEachIndexed { index, selection ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(32.dp).background(colors.success.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                            Text(selection.item.name.take(1).uppercase(), color = colors.success, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(selection.item.name, color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text("${selection.quantity.toInt()} x ${selection.item.price.formatToBDT()}", color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                        Text((selection.quantity * selection.item.price).formatToBDT(), color = colors.success, fontWeight = FontWeight.Black, style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { selectedItems.removeAt(index) }, modifier = Modifier.size(32.dp).padding(start = 4.dp)) {
                            Icon(Icons.Default.RemoveCircleOutline, null, tint = colors.error.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = colors.divider)
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Total Amount", color = colors.textSecondary, style = MaterialTheme.typography.labelLarge)
                    Text(totalAmount.formatToBDT(), color = colors.success, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                }
            }
        }

        // Add Another Item Section
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Add Another Item", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary, modifier = Modifier.padding(start = 4.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Column {
                    InputSearchTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it; if (currentItem?.name != it) currentItem = null },
                        placeholder = "Type item name...",
                        modifier = Modifier.fillMaxWidth().onFocusChanged { isSearchFocused = it.isFocused },
                        brandColor = colors.primary
                    )
                    AnimatedVisibility(
                        visible = isSearchFocused && groupedSuggestions.isNotEmpty() && currentItem == null,
                        enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically(), modifier = Modifier.zIndex(10f)
                    ) {
                        SuggestionContainer {
                            LazyColumn {
                                groupedSuggestions.forEach { (category, suggestions) ->
                                    item { Text(category, style = MaterialTheme.typography.labelSmall, color = colors.primary, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp), fontWeight = FontWeight.Bold) }
                                    items(suggestions) { item ->
                                        SuggestionRow(title = item.name, subtitle = item.price.formatToBDT(), icon = Icons.Rounded.Category, color = colors.textSecondary, onClick = { currentItem = item; searchQuery = item.name; focusManager.clearFocus() })
                                    }
                                }
                                item {
                                    TextButton(onClick = { showCreateItemDialog = true }, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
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

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                AppTextField(
                    value = currentQuantity, onValueChange = { if (it.isEmpty() || it.all { ch -> ch.isDigit() || ch == '.' }) currentQuantity = it },
                    label = "Quantity", placeholder = "1", modifier = Modifier.weight(0.35f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                AppButton(
                    text = "Add to List",
                    onClick = {
                        currentItem?.let { item ->
                            val qty = currentQuantity.toDoubleOrNull() ?: 1.0
                            selectedItems.add(DueItemSelection(item, qty)); currentItem = null; searchQuery = ""; currentQuantity = "1"
                        }
                    },
                    modifier = Modifier.weight(0.65f).height(56.dp),
                    enabled = currentItem != null && currentQuantity.isNotEmpty(),
                    containerColor = colors.primary.copy(alpha = 0.15f), contentColor = colors.primary
                )
            }
        }

        // Date Selection
        Surface(onClick = { showDatePicker = true }, shape = RoundedCornerShape(16.dp), color = colors.card, border = BorderStroke(1.dp, colors.borderSubtle), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.primary)
                Column {
                    Text("Expected Deadline", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Text(dateFormat.format(Date(selectedDate)), style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }

        AppButton(
            text = "Save All Items",
            onClick = { if (selectedItems.isNotEmpty()) onConfirm(selectedItems.toList(), selectedDate) },
            modifier = Modifier.fillMaxWidth().height(60.dp),
            enabled = selectedItems.isNotEmpty()
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}
