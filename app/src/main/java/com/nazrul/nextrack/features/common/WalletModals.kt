package com.nazrul.nextrack.features.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppDropdown
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay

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
                text = wallet.balance.formatToBDT(),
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
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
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
                onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) balance = it },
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
