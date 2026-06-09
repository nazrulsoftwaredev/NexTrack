package com.nazrul.nextrack.features.transaction

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppDropdown
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.textField.InputSearchTextField
import com.nazrul.nextrack.core.ui.components.textField.SearchSuggestionTextField
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    type: String,
    onBack: () -> Unit,
    viewModel: TransactionViewModel = hiltViewModel()
) {
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val networkEntities by viewModel.networkEntities.collectAsStateWithLifecycle()

    AddTransactionContent(
        type = type,
        onBack = onBack,
        wallets = wallets,
        items = items,
        networkEntities = networkEntities,
        onAddTransaction = { walletId, amount, txnType, category, note ->
            viewModel.addTransaction(walletId, amount, txnType, category, note)
            onBack()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionContent(
    type: String,
    onBack: () -> Unit,
    wallets: List<Wallet>,
    items: List<com.nazrul.nextrack.core.domain.model.Item>,
    networkEntities: List<com.nazrul.nextrack.core.domain.model.NetworkEntity>,
    onAddTransaction: (Long, Double, String, String, String) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var amount by remember { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf<Wallet?>(null) }
    var category by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var isCategoryFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val suggestions = remember(category, items, networkEntities) {
        val filteredItems = if (category.isBlank()) items.take(10)
        else items.filter {
            it.name.contains(category, ignoreCase = true) ||
                    it.category.contains(category, ignoreCase = true)
        }.take(10)

        val filteredNetwork = if (category.isBlank()) networkEntities.take(5)
        else networkEntities.filter {
            it.name.contains(category, ignoreCase = true) ||
                    it.relationshipType.contains(category, ignoreCase = true)
        }.take(10)

        // Combine both for suggestions
        (filteredNetwork.map { it.name to it.relationshipType } +
                filteredItems.map { it.name to it.category }).distinctBy { it.first }
    }

    LaunchedEffect(wallets) {
        if (selectedWallet == null) {
            selectedWallet = wallets.firstOrNull()
        }
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Add $type",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (wallets.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Create a wallet first to add transactions", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
            }
            return@NexTrackScaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(spacing.xl)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.xl)
        ) {
            AppTextField(
                value = amount,
                onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) amount = it },
                label = "Amount (৳)",
                placeholder = "0.00",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            AppDropdown(
                label = "Select Wallet",
                options = wallets,
                selectedOption = selectedWallet,
                onOptionSelected = { selectedWallet = it },
                optionToString = { "${it.name} (${it.balance.formatToBDT()})" },
                placeholder = "Choose source/destination",
                modifier = Modifier.fillMaxWidth()
            )

            // Category Search Input
            SearchSuggestionTextField(
                value = category,
                onValueChange = { category = it },
                label = if (type == "Income") "Source" else "Items",
                placeholder = if (type == "Income") "source of the income" else "Enter the source",
                showSuggestions = isCategoryFocused && suggestions.isNotEmpty(),
                onSuggestionsDismiss = { isCategoryFocused = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isCategoryFocused = it.isFocused },
                suggestions = {
                    suggestions.forEach { suggestion ->
                        val isNetworkEntity = networkEntities.any { it.name == suggestion.first }
                        val item = items.find { it.name == suggestion.first }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    category = suggestion.first
                                    if (item != null && (amount.isBlank() || amount == "0")) {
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
                                    .background(
                                        (if (isNetworkEntity) colors.secondary else colors.primary).copy(
                                            alpha = 0.1f
                                        ), CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isNetworkEntity) Icons.Default.Person else Icons.Rounded.Category,
                                    null,
                                    tint = if (isNetworkEntity) colors.secondary else colors.primary,
                                    modifier = Modifier.size(spacing.lg)
                                )
                            }
                            Spacer(Modifier.width(spacing.md))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    suggestion.first,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                if (suggestion.second.isNotBlank()) {
                                    Text(
                                        suggestion.second,
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            if (item != null) {
                                Text(
                                    item.price.formatToBDT(),
                                    color = colors.success,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            )

            AppTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (Optional)",
                placeholder = "Add some context...",
                singleLine = false,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.weight(1f))

            AppButton(
                text = "Confirm $type",
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val wallet = selectedWallet
                    val categoryTrimmed = category.trim()

                    if (wallet == null) {
                        com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please select a wallet")
                    } else if (amount.isBlank() || amt <= 0) {
                        com.nazrul.nextrack.core.ui.components.ToastChannel.error("Amount must be greater than zero")
                    } else if (categoryTrimmed.isEmpty()) {
                        com.nazrul.nextrack.core.ui.components.ToastChannel.error(if (type == "Income") "Please enter a source" else "Please enter an item/category")
                    } else {
                        onAddTransaction(wallet.id, amt, type, categoryTrimmed, note.trim())
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = true,
                containerColor = if (type == "Income") colors.success else colors.primary,
                contentColor = Color.White
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddTransactionScreenExpensePreview() {
    NexTrackTheme {
        AddTransactionContent(
            type = "Expense",
            onBack = {},
            wallets = listOf(
                Wallet(id = 1, name = "Cash", type = "Physical", balance = 5000.0),
                Wallet(id = 2, name = "bKash", type = "Digital", balance = 12000.0)
            ),
            items = listOf(
                com.nazrul.nextrack.core.domain.model.Item(name = "Rice", price = 65.0, category = "Grocery"),
                com.nazrul.nextrack.core.domain.model.Item(name = "Egg", price = 12.0, category = "Grocery")
            ),
            networkEntities = listOf(
                com.nazrul.nextrack.core.domain.model.NetworkEntity(name = "John Doe", phone = "123", relationshipType = "Friend")
            ),
            onAddTransaction = { _, _, _, _, _ -> }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AddTransactionScreenIncomePreview() {
    NexTrackTheme {
        AddTransactionContent(
            type = "Income",
            onBack = {},
            wallets = listOf(
                Wallet(id = 1, name = "Cash", type = "Physical", balance = 5000.0),
                Wallet(id = 2, name = "bKash", type = "Digital", balance = 12000.0)
            ),
            items = listOf(
                com.nazrul.nextrack.core.domain.model.Item(name = "Salary", price = 50000.0, category = "Job"),
                com.nazrul.nextrack.core.domain.model.Item(name = "Freelancing", price = 1500.0, category = "Project")
            ),
            networkEntities = listOf(
                com.nazrul.nextrack.core.domain.model.NetworkEntity(name = "Client X", phone = "456", relationshipType = "Client")
            ),
            onAddTransaction = { _, _, _, _, _ -> }
        )
    }
}
