package com.nazrul.nextrack.features.wallet.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.WalletAnalytics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.wallet.components.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.ui.components.items.AppTransactionItem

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

    WalletDetailContent(
        wallet = wallet,
        recentTransactions = recentTransactions,
        analytics = analytics,
        onBackClick = onBackClick,
        onViewAllTransactions = onViewAllTransactions,
        onDeleteTransaction = { viewModel.deleteTransaction(it) },
        onDeleteWallet = { viewModel.deleteWallet(it) { onBackClick() } },
        onUpdateWallet = { viewModel.updateWallet(it) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDetailContent(
    wallet: Wallet?,
    recentTransactions: List<Transaction>,
    analytics: WalletAnalytics,
    onBackClick: () -> Unit,
    onViewAllTransactions: (Long) -> Unit,
    onDeleteTransaction: (Transaction) -> Unit,
    onDeleteWallet: (Wallet) -> Unit,
    onUpdateWallet: (Wallet) -> Unit,
    modifier: Modifier = Modifier
) {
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
                        FilledTonalIconButton(
                            onClick = { showEditModal = true },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colors.primary.copy(alpha = 0.12f),
                                contentColor = colors.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Wallet",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )
        },
        modifier = modifier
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.md)
                ) {
                    WalletCard(wallet = w, modifier = Modifier.fillMaxWidth())
                }
            }

            // ─── Stats Row ─────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                AppMiniStatCard(
                    modifier = Modifier.weight(1f),
                    title = "Income",
                    value = analytics.totalIncome.formatToBDT(),
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    color = colors.success
                )
                AppMiniStatCard(
                    modifier = Modifier.weight(1f),
                    title = "Expense",
                    value = analytics.totalExpense.formatToBDT(),
                    icon = Icons.AutoMirrored.Rounded.TrendingDown,
                    color = colors.error
                )
                AppMiniStatCard(
                    modifier = Modifier.weight(1f),
                    title = "Txns",
                    value = "${analytics.transactionCount}",
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    color = colors.primary
                )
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
                onConfirm = { onDeleteTransaction(txn); deletingTransaction = null },
                onDismiss = { deletingTransaction = null }
            )
        }

        if (showDeleteDialog) {
            DeleteConfirmDialog(
                title = "Delete Wallet?",
                message = "Are you sure you want to delete this wallet? This cannot be undone.",
                onConfirm = { wallet?.let { onDeleteWallet(it) }; showDeleteDialog = false },
                onDismiss = { showDeleteDialog = false }
            )
        }

        if (showEditModal) {
            wallet?.let { w ->
                EditWalletModal(
                    wallet = w,
                    onDismiss = { showEditModal = false },
                    onSave = { updated -> onUpdateWallet(updated); showEditModal = false },
                    onDelete = { showEditModal = false; showDeleteDialog = true }
                )
            }
        }
    }
}

// ─── Stat Item ───────────────────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
fun WalletDetailContentPreview() {
    NexTrackTheme {
        WalletDetailContent(
            wallet = Wallet(
                id = 1L,
                name = "Main Wallet",
                type = "Cash",
                balance = 3000.0,
                initialBalance = 0.0,
                isDefault = true,
                isRemovable = false
            ),
            recentTransactions = listOf(
                Transaction(
                    id = 1L,
                    walletId = 1L,
                    amount = 1000.0,
                    type = "Income",
                    category = "Salary",
                    date = System.currentTimeMillis()
                ),
                Transaction(
                    id = 2L,
                    walletId = 1L,
                    amount = 200.0,
                    type = "Expense",
                    category = "Food",
                    date = System.currentTimeMillis()
                )
            ),
            analytics = WalletAnalytics(
                totalIncome = 5000.0,
                totalExpense = 2000.0,
                netFlow = 3000.0,
                transactionCount = 10
            ),
            onBackClick = {},
            onViewAllTransactions = {},
            onDeleteTransaction = {},
            onDeleteWallet = {},
            onUpdateWallet = {}
        )
    }
}
