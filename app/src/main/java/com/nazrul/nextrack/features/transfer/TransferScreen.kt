package com.nazrul.nextrack.features.transfer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppDropdown
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferScreen(
    onBack: () -> Unit,
    viewModel: TransferViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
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
                is TransferUiEvent.Success -> onBack()
                is TransferUiEvent.Error -> snackbarHostState.showSnackbar(event.message)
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

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Transfer Funds",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (wallets.size < 2) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(
                    if (wallets.isEmpty()) "Create a wallet first" else "Need at least 2 wallets to transfer",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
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

            Spacer(Modifier.weight(1f))

            AppButton(
                text = "Confirm Transfer",
                onClick = {
                    val from = fromWallet
                    val to = toWallet
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val f = fee.toDoubleOrNull() ?: 0.0

                    if (from == null) {
                        com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please select a source wallet")
                    } else if (to == null) {
                        com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please select a destination wallet")
                    } else if (from.id == to.id) {
                        com.nazrul.nextrack.core.ui.components.ToastChannel.error("Source and destination wallets must be different")
                    } else if (isBkashToBank && transferMethod == null) {
                        com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please select a transfer method")
                    } else if (amount.isBlank() || amt <= 0.0) {
                        com.nazrul.nextrack.core.ui.components.ToastChannel.error("Transfer amount must be greater than zero")
                    } else if (fee.isNotEmpty() && fee.toDoubleOrNull() == null) {
                        com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please enter a valid numeric fee")
                    } else if (f < 0.0) {
                        com.nazrul.nextrack.core.ui.components.ToastChannel.error("Fee cannot be negative")
                    } else if (from.balance < (amt + f)) {
                        com.nazrul.nextrack.core.ui.components.ToastChannel.error("Insufficient balance in source wallet")
                    } else {
                        viewModel.transfer(from.id, to.id, amt, f, note.trim())
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = true
            )
        }
    }
}
