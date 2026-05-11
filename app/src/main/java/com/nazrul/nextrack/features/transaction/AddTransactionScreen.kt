package com.nazrul.nextrack.features.transaction

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppDropdown
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.Neutral900
import com.nazrul.nextrack.core.ui.theme.Success
import com.nazrul.nextrack.core.ui.theme.Warning
import com.nazrul.nextrack.features.dashboard.formatToBDT

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    type: String,
    onBack: () -> Unit,
    viewModel: TransactionViewModel = hiltViewModel()
) {
    val wallets by viewModel.wallets.collectAsState()
    
    var amount by remember { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf<Wallet?>(null) }
    var category by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(wallets) {
        if (selectedWallet == null) {
            selectedWallet = wallets.firstOrNull()
        }
    }

    Scaffold(
        containerColor = Neutral900,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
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

            AppTextField(
                value = category,
                onValueChange = { category = it },
                label = if (type == "Income") "Source" else "Category",
                placeholder = if (type == "Income") "e.g. Salary, Project X" else "e.g. Food, Rent",
                modifier = Modifier.fillMaxWidth()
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
                    selectedWallet?.let {
                        viewModel.addTransaction(it.id, amt, type, category, note)
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = amount.isNotEmpty() && selectedWallet != null && category.isNotEmpty(),
                containerColor = if (type == "Income") Success else Color.White,
                contentColor = if (type == "Income") Color.Black else Color.Black
            )
        }
    }
}
