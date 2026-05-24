package com.nazrul.nextrack.features.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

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
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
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
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, when (workLog.status) {
                        "Completed" -> colors.success
                        "In Progress" -> colors.warning
                        else -> colors.primary
                    }.copy(alpha = 0.3f))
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
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(client.name.take(1).uppercase(), color = colors.primary, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Client", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Text(client.name, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                    }
                }
            }

            HorizontalDivider(color = colors.divider)

            Row(Modifier.fillMaxWidth()) {
                DetailItem(label = "Date", value = dateFormat.format(Date(workLog.date)), modifier = Modifier.weight(1f))
                if (workLog.startTime != null) {
                    DetailItem(label = "Time", value = timeFormat.format(Date(workLog.startTime!!)), modifier = Modifier.weight(1f))
                }
            }
            if (workLog.location.isNotBlank()) DetailItem(label = "Location", value = workLog.location)
            if (workLog.description.isNotBlank()) DetailItem(label = "Description", value = workLog.description)
            Row(Modifier.fillMaxWidth()) {
                DetailItem(label = "Budget", value = "৳${workLog.income.toInt()}", modifier = Modifier.weight(1f))
                DetailItem(label = "Progress", value = "${workLog.progress}%", modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))
            AppButton(text = "Close", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(24.dp))
        }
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

    LaunchedEffect(Unit) { delay(300); focusRequester.requestFocus() }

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
                label = "Amount (৳)", placeholder = "0.00",
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            AppTextField(value = category, onValueChange = { category = it }, label = "Expense Category", placeholder = "Materials, Fuel, etc.", modifier = Modifier.fillMaxWidth())

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Paid From", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(wallets) { wallet ->
                        WalletSmallCard(wallet = wallet, isSelected = selectedWallet?.id == wallet.id, onClick = { selectedWallet = wallet })
                    }
                }
            }

            AppTextField(value = note, onValueChange = { note = it }, label = "Note (Optional)", placeholder = "Add details...", modifier = Modifier.fillMaxWidth())

            AppButton(
                text = "Record Expense",
                onClick = { val amt = amount.toDoubleOrNull() ?: 0.0; selectedWallet?.let { onConfirm(amt, category, it.id, note) } },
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
    var showAmountError by remember { mutableStateOf(false) }
    val colors = NexTheme.colors
    val hasValidAmount by remember { derivedStateOf { (finalCost.toDoubleOrNull() ?: 0.0) > 0 } }

    AppBottomSheet(onDismissRequest = {
        if (hasValidAmount) onDismiss() // Only allow dismiss if amount entered
    }) {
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
            Text(
                if (markAsDue) "Enter the amount the customer still owes you." else "Enter the amount the customer paid you for this project.",
                style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary
            )

            Column {
                AppTextField(
                    value = finalCost,
                    onValueChange = {
                        if (it.all { ch -> ch.isDigit() || ch == '.' }) finalCost = it
                        if (it.isNotBlank()) showAmountError = false
                    },
                    label = if (markAsDue) "Due Amount (৳) *" else "Payment Received (৳) *",
                    placeholder = "0.00", modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                if (showAmountError) {
                    Text(
                        "Amount is required to finish the project",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.error,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }
            }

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

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = markAsDue, onCheckedChange = { markAsDue = it })
                Spacer(Modifier.width(8.dp))
                Text("Mark remaining as Due", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            }

            AppButton(
                text = "Finish Project",
                onClick = {
                    if (!hasValidAmount) {
                        showAmountError = true
                    } else {
                        selectedWallet?.let { onConfirm(total, it.id, markAsDue, total) }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = selectedWallet != null
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
