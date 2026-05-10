package com.nazrul.nextrack.features.wallet

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppDropdown
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.components.AppTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWalletScreen(
    onBack: () -> Unit,
    viewModel: WalletViewModel = hiltViewModel()
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Physical") }
    var accountNumber by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("") }

    val walletTypes = listOf("Physical", "MFS", "Bank")

    Scaffold(
        topBar = {
            AppTopBar(
                title = "New Wallet",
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
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "Wallet Name",
                placeholder = "e.g. Personal Cash",
                modifier = Modifier.fillMaxWidth()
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
                label = "Initial Balance (৳)",
                placeholder = "0.00",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Spacer(Modifier.weight(1f))

            AppButton(
                text = "Create Wallet",
                onClick = {
                    val bal = balance.toDoubleOrNull() ?: 0.0
                    viewModel.addWallet(name, type, if (type == "Physical") null else accountNumber, bal)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && type.isNotBlank()
            )
        }
    }
}
