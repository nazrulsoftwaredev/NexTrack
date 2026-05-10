package com.nazrul.nextrack.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppDropdown
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.transfer.*
import kotlinx.coroutines.launch
import java.util.*

@Composable
fun QuickTransferSheet(
    onDismiss: () -> Unit,
    viewModel: TransferViewModel = hiltViewModel()
) {
    val wallets by viewModel.wallets.collectAsState()
    val scope = rememberCoroutineScope()

    var fromWallet by remember { mutableStateOf<Wallet?>(null) }
    var toWallet by remember { mutableStateOf<Wallet?>(null) }
    var amount by remember { mutableStateOf("") }
    var fee by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var transferMethod by remember { mutableStateOf<TransferMethod?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is TransferUiEvent.Success -> onDismiss()
                else -> {}
            }
        }
    }

    val isBkashToBank = TransferFeeCalculator.isBkashToBank(fromWallet, toWallet)
    val amountValue = amount.toDoubleOrNull() ?: 0.0
    val calculatedFee = if (isBkashToBank) {
        TransferFeeCalculator.calculateFee(amountValue, transferMethod)
    } else {
        null
    }
    val isFeeLocked = calculatedFee != null

    LaunchedEffect(isBkashToBank) {
        if (!isBkashToBank) {
            transferMethod = null
            fee = ""
        }
    }

    LaunchedEffect(calculatedFee, isBkashToBank) {
        if (isBkashToBank) {
            fee = if (calculatedFee != null) {
                String.format(Locale.US, "%.2f", calculatedFee)
            } else {
                ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            "Quick Transfer",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        // From Wallet
        AppDropdown(
            label = "From Wallet",
            options = wallets,
            selectedOption = fromWallet,
            onOptionSelected = { fromWallet = it },
            optionToString = { "${it.name} (${it.balance.formatToBDT()})" },
            placeholder = "Select source wallet",
            modifier = Modifier.fillMaxWidth()
        )

        // To Wallet
        AppDropdown(
            label = "To Wallet",
            options = wallets.filter { it.id != fromWallet?.id },
            selectedOption = toWallet,
            onOptionSelected = { toWallet = it },
            optionToString = { "${it.name} (${it.balance.formatToBDT()})" },
            placeholder = "Select destination wallet",
            modifier = Modifier.fillMaxWidth()
        )

        if (isBkashToBank) {
            AppDropdown(
                label = "Transfer Method",
                options = TransferMethod.entries,
                selectedOption = transferMethod,
                onOptionSelected = { transferMethod = it },
                optionToString = { it.label },
                placeholder = "Select method",
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Amount
        AppTextField(
            value = amount,
            onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) amount = it },
            label = "Transfer Amount",
            placeholder = "0.00",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        // Fee
        AppTextField(
            value = fee,
            onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) fee = it },
            label = if (isFeeLocked) "Transfer Fee (Auto)" else "Transfer Fee (Optional)",
            placeholder = "0.00",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            enabled = !isFeeLocked
        )

        // Note
        AppTextField(
            value = note,
            onValueChange = { note = it },
            label = "Note",
            placeholder = "What is this for?",
            modifier = Modifier.fillMaxWidth()
        )

        AppButton(
            text = "Confirm Transfer",
            onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                val f = fee.toDoubleOrNull() ?: 0.0
                if (fromWallet != null && toWallet != null && amt > 0) {
                    viewModel.transfer(fromWallet!!.id, toWallet!!.id, amt, f, note)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = fromWallet != null && toWallet != null && amount.isNotEmpty() && (!isBkashToBank || transferMethod != null)
        )
        
        Spacer(modifier = Modifier.height(16.dp))
    }
}
