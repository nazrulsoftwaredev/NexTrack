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
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()

    var amount by remember { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf<Wallet?>(null) }
    var category by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var isCategoryFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val filteredItems = remember(category, items) {
        if (category.isBlank()) items.take(10)
        else items.filter {
            it.name.contains(category, ignoreCase = true) ||
            it.category.contains(category, ignoreCase = true)
        }.take(10)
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
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Text(
                    text = if (type == "Income") "Source" else "Category & Items",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(start = spacing.xs)
                )

                InputSearchTextField(
                    value = category,
                    onValueChange = { category = it },
                    placeholder = if (type == "Income") "e.g. Salary, Side project" else "Search items or category...",
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isCategoryFocused = it.isFocused }
                )

                AnimatedVisibility(
                    visible = isCategoryFocused && filteredItems.isNotEmpty() && type != "Income",
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        shape = RoundedCornerShape(radius.xl),
                        color = colors.card,
                        tonalElevation = spacing.sm
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = spacing.sm)
                        ) {
                            items(filteredItems, key = { it.id }) { item ->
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
                                        Icon(Icons.Rounded.Category, null, tint = colors.primary, modifier = Modifier.size(spacing.lg))
                                    }
                                    Spacer(Modifier.width(spacing.md))
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name, color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        if (item.category.isNotBlank()) {
                                            Text(item.category, color = colors.textSecondary, fontSize = 11.sp)
                                        }
                                    }
                                    Text("৳${item.price}", color = colors.success, fontWeight = FontWeight.Black, fontSize = 14.sp)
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
                placeholder = "Add some context...",
                singleLine = false,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.weight(1f))

            AppButton(
                text = "Confirm $type",
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    selectedWallet?.let {
                        viewModel.addTransaction(it.id, amt, type, category, note)
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0 && selectedWallet != null && category.isNotEmpty(),
                containerColor = if (type == "Income") colors.success else colors.primary,
                contentColor = Color.White
            )
        }
    }
}
