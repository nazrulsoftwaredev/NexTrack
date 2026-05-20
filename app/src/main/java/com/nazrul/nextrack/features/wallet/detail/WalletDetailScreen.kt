package com.nazrul.nextrack.features.wallet.detail

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.collectAsLazyPagingItems
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.wallet.components.*
import com.nazrul.nextrack.features.wallet.data.*
import kotlinx.coroutines.delay
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDetailScreen(
    onBackClick: () -> Unit,
    viewModel: WalletDetailViewModel = hiltViewModel()
) {
    val wallet by viewModel.wallet.collectAsState()
    val transactions = viewModel.transactions.collectAsLazyPagingItems()
    val filter by viewModel.filter.collectAsState()
    val analytics by viewModel.analytics.collectAsState()
    val collapsedHeaders by viewModel.collapsedHeaders.collectAsState()
    
    var showDeleteDialog by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var longPressedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var deletingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val locale = Locale.getDefault()

    var showContent by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(100); showContent = true }

    Scaffold(
        topBar = {
            AppTopBar(
                title = wallet?.name ?: "Wallet Details",
                subtitle = wallet?.let { 
                    val formattedBalance = String.format(locale, "%,.0f", it.balance)
                    "৳$formattedBalance available"
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                },
                actions = {
                    var showMenu by remember { mutableStateOf(false) }
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More", tint = colors.textPrimary)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(colors.surface)
                    ) {
                        if (wallet?.isRemovable == true) {
                            DropdownMenuItem(
                                text = { Text("Delete Wallet", color = colors.error) },
                                onClick = { 
                                    showMenu = false
                                    showDeleteDialog = true 
                                },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = colors.error) }
                            )
                        }
                    }
                }
            )
        },
        containerColor = colors.background
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            // Radial glow background matching other detail pages
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1E3A8A).copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            radius = 500f
                        )
                    )
            )
            WalletTimeline(
                transactions = transactions,
                onTransactionClick = { selectedTransaction = it },
                onTransactionLongPress = { longPressedTransaction = it },
                modifier = Modifier.fillMaxSize(),
                collapsedHeaders = collapsedHeaders,
                onHeaderClick = viewModel::toggleHeaderCollapse
            ) {
                Column {
                    Spacer(Modifier.height(spacing.md))
                    
                    StaggeredEntrance(visible = showContent, index = 0) {
                        FloatingAnalyticsCard(
                            analytics = analytics,
                            modifier = Modifier.padding(bottom = spacing.lg)
                        )
                    }

                    StaggeredEntrance(visible = showContent, index = 1) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            com.nazrul.nextrack.core.ui.components.AppFilterPills(
                                pills = buildList {
                                    if (filter.viewType != TransactionViewType.ALL) add(com.nazrul.nextrack.core.ui.components.FilterPill("Type: ${filter.viewType.name.lowercase().replaceFirstChar { it.uppercase() }}") { viewModel.updateViewType(TransactionViewType.ALL) })
                                    if (filter.startDate != null) add(com.nazrul.nextrack.core.ui.components.FilterPill("Date filtered") { viewModel.updateStartDate(null); viewModel.updateEndDate(null) })
                                    if (filter.sortType != WalletSortType.NEWEST) add(com.nazrul.nextrack.core.ui.components.FilterPill("Sort: ${filter.sortType.name.lowercase().replace("_", " ")}") { viewModel.updateSortType(WalletSortType.NEWEST) })
                                    if (filter.query.isNotBlank()) add(com.nazrul.nextrack.core.ui.components.FilterPill("\"${filter.query}\"") { viewModel.updateSearch("") })
                                },
                                onClearAll = { viewModel.clearFilters() },
                                modifier = Modifier.weight(1f)
                            )
                            com.nazrul.nextrack.core.ui.components.AppFilterButton(
                                onClick = { showFilterSheet = true },
                                isActive = filter.viewType != TransactionViewType.ALL || filter.startDate != null || filter.sortType != WalletSortType.NEWEST || filter.query.isNotBlank()
                            )
                        }
                    }
                    
                    HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                }
            }
        }

        if (showFilterSheet) {
            WalletFilterSheet(
                currentFilter = filter,
                onApply = { viewModel.applyFilter(it) },
                onDismiss = { showFilterSheet = false }
            )
        }

        selectedTransaction?.let { transaction ->
            TransactionDetailModal(
                transaction = transaction,
                onDismiss = { selectedTransaction = null }
            )
        }

        // Transaction long press action sheet
        longPressedTransaction?.let { txn ->
            val isSms = txn.transactionId != null
            com.nazrul.nextrack.core.ui.components.LongPressActionSheet(
                title = txn.category,
                subtitle = if (isSms) "Auto-imported • Read only" else txn.type,
                actions = buildList {
                    add(com.nazrul.nextrack.core.ui.components.LongPressAction("View Details", Icons.Default.Info) { selectedTransaction = txn; longPressedTransaction = null })
                    if (!isSms) {
                        add(com.nazrul.nextrack.core.ui.components.LongPressAction("Delete", Icons.Default.Delete, destructive = true) { deletingTransaction = txn; longPressedTransaction = null })
                    }
                },
                onDismiss = { longPressedTransaction = null }
            )
        }

        // Transaction delete confirmation
        deletingTransaction?.let { txn ->
            com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog(
                title = "Delete Transaction?",
                message = "This will permanently remove this ${txn.type.lowercase()} of ৳${txn.amount}.",
                onConfirm = { viewModel.deleteTransaction(txn); deletingTransaction = null },
                onDismiss = { deletingTransaction = null }
            )
        }

        if (showDeleteDialog) {
            com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog(
                title = "Delete Wallet?",
                message = "This will delete the wallet and all associated transactions. This cannot be undone.",
                onConfirm = {
                    wallet?.let { viewModel.deleteWallet(it) }
                    showDeleteDialog = false
                    onBackClick()
                },
                onDismiss = { showDeleteDialog = false }
            )
        }
    }
}
