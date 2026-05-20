package com.nazrul.nextrack.features.wallet.detail

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.collectAsLazyPagingItems
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.WalletAnalytics
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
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
    var deletingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var showContent by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(80); showContent = true }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    if (wallet?.isRemovable == true) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, null, tint = colors.error.copy(alpha = 0.7f))
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = colors.background
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            // Ambient glow
            Box(
                Modifier.fillMaxWidth().height(350.dp).background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1E3A8A).copy(alpha = 0.06f), Color.Transparent)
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
                Column(Modifier.padding(horizontal = spacing.screenPadding)) {
                    // ─── Hero Section ─────────────────────────────────────
                    StaggeredEntrance(visible = showContent, index = 0) {
                        WalletHero(wallet?.name ?: "", wallet?.balance ?: 0.0, wallet?.type ?: "")
                    }

                    Spacer(Modifier.height(spacing.lg))

                    // ─── Quick Stats Row ──────────────────────────────────
                    StaggeredEntrance(visible = showContent, index = 1) {
                        QuickStatsRow(analytics)
                    }

                    Spacer(Modifier.height(spacing.lg))

                    // ─── Insights Card ────────────────────────────────────
                    StaggeredEntrance(visible = showContent, index = 2) {
                        InsightsCard(analytics)
                    }

                    Spacer(Modifier.height(spacing.lg))

                    // ─── Filter Row ───────────────────────────────────────
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Transactions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            com.nazrul.nextrack.core.ui.components.AppFilterButton(
                                onClick = { showFilterSheet = true },
                                isActive = filter.viewType != TransactionViewType.ALL || filter.startDate != null || filter.sortType != WalletSortType.NEWEST || filter.query.isNotBlank()
                            )
                        }
                    }

                    // Active filter pills
                    val hasFilters = filter.viewType != TransactionViewType.ALL || filter.startDate != null || filter.sortType != WalletSortType.NEWEST || filter.query.isNotBlank()
                    if (hasFilters) {
                        Spacer(Modifier.height(8.dp))
                        com.nazrul.nextrack.core.ui.components.AppFilterPills(
                            pills = buildList {
                                if (filter.viewType != TransactionViewType.ALL) add(com.nazrul.nextrack.core.ui.components.FilterPill(filter.viewType.name.lowercase().replaceFirstChar { it.uppercase() }) { viewModel.updateViewType(TransactionViewType.ALL) })
                                if (filter.startDate != null) add(com.nazrul.nextrack.core.ui.components.FilterPill("Date filtered") { viewModel.updateStartDate(null); viewModel.updateEndDate(null) })
                                if (filter.sortType != WalletSortType.NEWEST) add(com.nazrul.nextrack.core.ui.components.FilterPill("Sort: ${filter.sortType.name.lowercase().replace("_", " ")}") { viewModel.updateSortType(WalletSortType.NEWEST) })
                                if (filter.query.isNotBlank()) add(com.nazrul.nextrack.core.ui.components.FilterPill("\"${filter.query}\"") { viewModel.updateSearch("") })
                            },
                            onClearAll = { viewModel.clearFilters() }
                        )
                    }

                    Spacer(Modifier.height(spacing.md))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.04f))
                }
            }
        }

        // ─── Modals ──────────────────────────────────────────────────────
        if (showFilterSheet) {
            WalletFilterSheet(
                currentFilter = filter,
                onApply = { viewModel.applyFilter(it) },
                onDismiss = { showFilterSheet = false }
            )
        }

        selectedTransaction?.let {
            TransactionDetailModal(transaction = it, onDismiss = { selectedTransaction = null })
        }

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
                message = "This will delete the wallet and all associated transactions.",
                onConfirm = { wallet?.let { viewModel.deleteWallet(it) }; showDeleteDialog = false; onBackClick() },
                onDismiss = { showDeleteDialog = false }
            )
        }
    }
}

// ─── Hero Section ────────────────────────────────────────────────────────────────

@Composable
private fun WalletHero(name: String, balance: Double, type: String) {
    val locale = Locale.getDefault()
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Wallet icon
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(NexTheme.colors.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    type.contains("bank", true) -> Icons.Default.AccountBalance
                    type.contains("mobile", true) || type.contains("bkash", true) || type.contains("nagad", true) -> Icons.Default.PhoneAndroid
                    else -> Icons.Default.AccountBalanceWallet
                },
                contentDescription = null,
                tint = NexTheme.colors.primary,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(name, style = MaterialTheme.typography.titleMedium, color = NexTheme.colors.textSecondary)

        Spacer(Modifier.height(4.dp))

        Text(
            text = "৳${String.format(locale, "%,.2f", balance)}",
            style = MaterialTheme.typography.displaySmall.copy(letterSpacing = (-1).sp),
            fontWeight = FontWeight.Bold,
            color = NexTheme.colors.textPrimary
        )

        Spacer(Modifier.height(4.dp))

        Surface(
            shape = RoundedCornerShape(6.dp),
            color = NexTheme.colors.primary.copy(alpha = 0.08f)
        ) {
            Text(
                type.uppercase(),
                Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                color = NexTheme.colors.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ─── Quick Stats Row ─────────────────────────────────────────────────────────────

@Composable
private fun QuickStatsRow(analytics: WalletAnalytics) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatChip(
            label = "Income",
            value = analytics.totalIncome.formatToBDT(),
            icon = Icons.AutoMirrored.Rounded.CallReceived,
            color = Success400,
            modifier = Modifier.weight(1f)
        )
        StatChip(
            label = "Expense",
            value = analytics.totalExpense.formatToBDT(),
            icon = Icons.AutoMirrored.Rounded.CallMade,
            color = Error400,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatChip(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = NexTheme.colors.surface.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.textMuted)
                Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NexTheme.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ─── Insights Card ───────────────────────────────────────────────────────────────

@Composable
private fun InsightsCard(analytics: WalletAnalytics) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = NexTheme.colors.surface.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            InsightItem("Net Flow", analytics.netFlow.formatToBDT(), if (analytics.netFlow >= 0) Success400 else Error400)
            InsightItem("Avg/Day", analytics.avgDailySpending.formatToBDT(), Warning400)
            InsightItem("Txns", "${analytics.transactionCount}", Primary400)
        }
    }
}

@Composable
private fun InsightItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.textMuted)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color)
    }
}
