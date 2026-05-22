package com.nazrul.nextrack.features.wallet.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.wallet.components.*
import com.nazrul.nextrack.features.wallet.data.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDetailScreen(
    onBackClick: () -> Unit,
    onViewAllTransactions: (Long) -> Unit,
    viewModel: WalletDetailViewModel = hiltViewModel()
) {
    val wallet by viewModel.wallet.collectAsStateWithLifecycle()
    val recentTransactions by viewModel.recentTransactions.collectAsStateWithLifecycle()
    val analytics by viewModel.analytics.collectAsStateWithLifecycle()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditModal by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var longPressedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var deletingTransaction by remember { mutableStateOf<Transaction?>(null) }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Wallet Details",
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    if (wallet?.isRemovable == true) {
                        IconButton(onClick = { showEditModal = true }) {
                            Icon(Icons.Default.Edit, null, tint = colors.textPrimary)
                        }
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
                .padding(horizontal = spacing.screenPadding, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            // ─── Wallet Card ───────────────────────────────────────
            wallet?.let { w ->
                WalletCard(wallet = w, modifier = Modifier.fillMaxWidth())
            }

            // ─── Stats Row ─────────────────────────────────────────
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatItem("Income", analytics.totalIncome.formatToBDT(), colors.success)
                StatItem("Expense", analytics.totalExpense.formatToBDT(), colors.error)
                StatItem("Txns", "${analytics.transactionCount}", colors.primary)
            }

            // ─── Recent Transactions ───────────────────────────────
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Recent",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    TextButton(onClick = { wallet?.let { onViewAllTransactions(it.id) } }) {
                        Text("View All", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    }
                }

                if (recentTransactions.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(vertical = spacing.xl), contentAlignment = Alignment.Center) {
                        Text("No transactions yet", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        recentTransactions.forEach { txn ->
                            AppTransactionItem(
                                category = txn.category,
                                amount = txn.amount.formatToBDT(),
                                timestamp = txn.date,
                                type = txn.type,
                                note = txn.note.ifBlank { null },
                                onClick = { selectedTransaction = txn },
                                onLongClick = { longPressedTransaction = txn }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(spacing.lg))
        }

        // ─── Modals ──────────────────────────────────────────────────────
        selectedTransaction?.let {
            TransactionDetailModal(transaction = it, onDismiss = { selectedTransaction = null })
        }

        longPressedTransaction?.let { txn ->
            val isSms = txn.transactionId != null
            LongPressActionSheet(
                title = txn.category,
                subtitle = if (isSms) "Auto-imported • Read only" else txn.type,
                actions = buildList {
                    add(LongPressAction("View Details", Icons.Default.Info) { selectedTransaction = txn; longPressedTransaction = null })
                    if (!isSms) {
                        add(LongPressAction("Delete", Icons.Default.Delete, destructive = true) { deletingTransaction = txn; longPressedTransaction = null })
                    }
                },
                onDismiss = { longPressedTransaction = null }
            )
        }

        deletingTransaction?.let { txn ->
            DeleteConfirmDialog(
                title = "Delete Transaction?",
                message = "This will permanently remove this ${txn.type.lowercase()} of ৳${txn.amount}.",
                onConfirm = { viewModel.deleteTransaction(txn); deletingTransaction = null },
                onDismiss = { deletingTransaction = null }
            )
        }

        if (showDeleteDialog) {
            DeleteConfirmDialog(
                title = "Delete Wallet?",
                message = "This will delete the wallet and all associated transactions.",
                onConfirm = { wallet?.let { viewModel.deleteWallet(it) }; showDeleteDialog = false; onBackClick() },
                onDismiss = { showDeleteDialog = false }
            )
        }

        if (showEditModal) {
            wallet?.let { w ->
                EditWalletModal(
                    wallet = w,
                    onDismiss = { showEditModal = false },
                    onSave = { updated -> viewModel.updateWallet(updated); showEditModal = false },
                    onDelete = { showEditModal = false; showDeleteDialog = true }
                )
            }
        }
    }
}

// ─── Stat Item ───────────────────────────────────────────────────────────────────

@Composable
private fun StatItem(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    val colors = NexTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
    }
}
