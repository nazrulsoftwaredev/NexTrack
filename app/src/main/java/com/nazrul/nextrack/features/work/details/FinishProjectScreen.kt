package com.nazrul.nextrack.features.work.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.common.WalletSmallCard
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinishProjectScreen(
    onBack: () -> Unit,
    viewModel: ProjectDetailsViewModel = hiltViewModel()
) {
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val project by viewModel.project.collectAsStateWithLifecycle()
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var finalCost by remember { mutableStateOf("") }
    var selectedWallet by remember(wallets) { mutableStateOf(wallets.firstOrNull()) }
    var markAsDue by remember { mutableStateOf(false) }
    var showAmountError by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val hasValidAmount by remember { derivedStateOf { (finalCost.toDoubleOrNull() ?: 0.0) > 0 } }

    LaunchedEffect(Unit) { delay(300); focusRequester.requestFocus() }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Finish Project",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = spacing.lg)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            Spacer(Modifier.height(spacing.md))

            // Project name
            project?.let { p ->
                Text(
                    p.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }

            Text(
                if (markAsDue) "Enter the amount the customer still owes you."
                else "Enter the amount the customer paid you for this project.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            // Amount field
            Column {
                AppTextField(
                    value = finalCost,
                    onValueChange = {
                        if (it.all { ch -> ch.isDigit() || ch == '.' }) finalCost = it
                        if (it.isNotBlank()) showAmountError = false
                    },
                    label = if (markAsDue) "Due Amount (৳) *" else "Payment Received (৳) *",
                    placeholder = "0.00",
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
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

            // Wallet selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Receive Into", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(wallets) { wallet ->
                        WalletSmallCard(
                            wallet = wallet,
                            isSelected = selectedWallet?.id == wallet.id,
                            onClick = { selectedWallet = wallet }
                        )
                    }
                }
            }

            // Summary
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

            // Mark as due checkbox
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = markAsDue, onCheckedChange = { markAsDue = it })
                Spacer(Modifier.width(8.dp))
                Text("Mark remaining as Due", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            }

            // Finish button
            AppButton(
                text = "Finish Project",
                onClick = {
                    if (!hasValidAmount) {
                        showAmountError = true
                    } else {
                        selectedWallet?.let {
                            viewModel.finishProject(total, it.id, markAsDue)
                            onBack()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = selectedWallet != null
            )

            Spacer(Modifier.height(spacing.xxl))
        }
    }
}
