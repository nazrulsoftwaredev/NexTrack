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
import androidx.compose.ui.graphics.Color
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
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinishProjectScreen(
    onBack: () -> Unit,
    viewModel: ProjectDetailsViewModel = hiltViewModel()
) {
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val project by viewModel.project.collectAsStateWithLifecycle()

    FinishProjectContent(
        project = project,
        wallets = wallets,
        onBack = onBack,
        onFinish = { finalCost, walletId, markAsDue, otherCost ->
            viewModel.finishProject(finalCost, walletId, markAsDue, otherCost)
            onBack()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinishProjectContent(
    project: WorkLog?,
    wallets: List<Wallet>,
    onBack: () -> Unit,
    onFinish: (Double, Long, Boolean, Double) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var finalCost by remember { mutableStateOf("") }
    var otherCost by remember { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf<Wallet?>(null) }
    var markAsDue by remember { mutableStateOf(false) }
    var showAmountError by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val hasValidAmount by remember { derivedStateOf { finalCost.isBlank() || (finalCost.toDoubleOrNull() ?: 0.0) >= 0.0 } }

    val parsedOtherCost by remember(otherCost) { derivedStateOf { otherCost.toDoubleOrNull() ?: 0.0 } }
    val parsedFinalCost by remember(finalCost) { derivedStateOf { finalCost.toDoubleOrNull() ?: 0.0 } }

    val isWalletRequired by remember {
        derivedStateOf {
            (!markAsDue && parsedFinalCost > 0.0) || parsedOtherCost > 0.0
        }
    }

    LaunchedEffect(Unit) { delay(300); focusRequester.requestFocus() }

    LaunchedEffect(wallets) {
        if (selectedWallet == null) {
            selectedWallet = wallets.firstOrNull()
        }
    }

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
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenPadding, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xl)
        ) {
            project?.let { p ->
                // Section 1: Project Details Info
                ModernSection(title = "PROJECT DETAILS") {
                    Text(
                        text = p.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total Budget", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Text(p.income.formatToBDT(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Already Paid", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Text(p.paidAmount.formatToBDT(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = colors.success)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Current Cost", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Text(p.expense.formatToBDT(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = colors.error)
                        }
                    }
                }

                // Section 2: Final Payment
                ModernSection(title = "FINAL PAYMENT") {
                    Text(
                        text = if (markAsDue) "Specify the outstanding balance the client owes you."
                        else "Specify the final payout received from the client. Leave blank/0 if payment will be received later.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    AppTextField(
                        value = finalCost,
                        onValueChange = {
                            if (it.all { ch -> ch.isDigit() || ch == '.' }) finalCost = it
                            if (it.isNotBlank()) showAmountError = false
                        },
                        label = if (markAsDue) "Due Amount (৳)" else "Payment Received (৳) (Optional)",
                        placeholder = "0.00",
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )

                    Spacer(modifier = Modifier.height(spacing.xs))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = markAsDue,
                            onCheckedChange = { markAsDue = it },
                            colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                        )
                        Spacer(Modifier.width(spacing.xs))
                        Text(
                            text = "Mark remaining amount as Due (Receivable)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                    }
                }

                // Section 3: Other Cost (Project Expenses)
                ModernSection(title = "OTHER COSTS / EXTRA EXPENSES") {
                    Text(
                        text = "Enter any miscellaneous overhead costs, materials, or bonuses incurred upon completing this project.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    AppTextField(
                        value = otherCost,
                        onValueChange = {
                            if (it.all { ch -> ch.isDigit() || ch == '.' }) otherCost = it
                        },
                        label = "Overhead / Other Cost (৳)",
                        placeholder = "0.00",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }

                // Section 4: Wallet
                ModernSection(title = "RECEIVE INTO / ACCOUNT WALLET") {
                    Text(
                        text = "Choose which wallet will credit the final payment and debit any completing overhead expenses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(wallets) { wallet ->
                            WalletSmallCard(
                                wallet = wallet,
                                isSelected = selectedWallet?.id == wallet.id,
                                onClick = { selectedWallet = wallet }
                            )
                        }
                    }
                }

                // Section 5: Dynamic Summary & Profit Matrix
                val estimatedTotalPaid = p.paidAmount + (if (markAsDue) 0.0 else parsedFinalCost)
                val estimatedTotalExpense = p.expense + parsedOtherCost
                val estimatedProfit = estimatedTotalPaid - estimatedTotalExpense
                val isProfitPositive = estimatedProfit >= 0.0

                ModernSection(title = "COMPLETION SUMMARY") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Project Revenue", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            Text(estimatedTotalPaid.formatToBDT(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Project Expenses", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            Text(estimatedTotalExpense.formatToBDT(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.error)
                        }
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = spacing.xs),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Estimated Net Profit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text(
                                text = estimatedProfit.formatToBDT(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = if (isProfitPositive) colors.success else colors.error
                            )
                        }
                    }
                }
            }

            // Finish button
            AppButton(
                text = if (project?.status == "Completed") "Project Already Finished" else "Complete Project & Sync Logs",
                onClick = {
                    if (!hasValidAmount) {
                        showAmountError = true
                    } else {
                        val walletId = selectedWallet?.id ?: -1L
                        onFinish(parsedFinalCost, walletId, markAsDue, parsedOtherCost)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                enabled = (selectedWallet != null || !isWalletRequired) && project?.status != "Completed",
                containerColor = colors.primary,
                contentColor = Color.White
            )

            Spacer(Modifier.height(spacing.massive))
        }
    }
}

@Composable
private fun ModernSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
    val radius = NexTheme.radius

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = spacing.xs)
        )

        Surface(
            shape = RoundedCornerShape(radius.xl),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.borderSubtle.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
                content = content
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun FinishProjectScreenPreview() {
    val sampleProject = WorkLog(
        id = 1,
        networkEntityId = 1,
        title = "E-commerce Website",
        category = "Web Development",
        date = System.currentTimeMillis(),
        income = 50000.0,
        paidAmount = 20000.0,
        expense = 5000.0,
        status = "In Progress"
    )

    val sampleWallets = listOf(
        Wallet(id = 1, name = "Cash", type = "Physical", balance = 10000.0),
        Wallet(id = 2, name = "Bank", type = "Digital", balance = 50000.0)
    )

    NexTrackTheme {
        FinishProjectContent(
            project = sampleProject,
            wallets = sampleWallets,
            onBack = {},
            onFinish = { _, _, _, _ -> }
        )
    }
}
