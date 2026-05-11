package com.nazrul.nextrack.features.wallet

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.components.SectionHeader
import com.nazrul.nextrack.features.dashboard.components.TransactionItem
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlin.math.absoluteValue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WalletScreen(onNavigateToAddWallet: () -> Unit = {}, viewModel: WalletViewModel = hiltViewModel()) {
    val wallets by viewModel.wallets.collectAsState()
    val recentTransactions by viewModel.recentTransactions.collectAsState()
    val walletStats by viewModel.walletStats.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var walletToDelete by remember { mutableStateOf<Wallet?>(null) }

    if (isLoading) {
        WalletSkeleton(PaddingValues())
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                WalletPagerSection(wallets, { viewModel.selectWallet(it) }, { walletToDelete = it }, onNavigateToAddWallet)
            }
            if (wallets.isNotEmpty()) {
                item { WalletStatsSection(walletStats) }
                item { SectionHeader("Recent Transactions") }
                if (recentTransactions.isEmpty()) {
                    item { EmptyTransactionsState() }
                } else {
                    items(recentTransactions, key = { it.id }) { tx ->
                        TransactionItem(tx) { selectedTransaction = tx }
                    }
                }
            }
        }
    }

    selectedTransaction?.let { TransactionDetailModal(it) { selectedTransaction = null } }
    walletToDelete?.let { w -> DeleteWalletDialog(w.name, { viewModel.deleteWallet(w); walletToDelete = null }, { walletToDelete = null }) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WalletPagerSection(wallets: List<Wallet>, onWalletSelected: (Wallet) -> Unit, onDeleteRequested: (Wallet) -> Unit, onAddWallet: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { wallets.size + 1 })
    LaunchedEffect(pagerState.currentPage) { if (pagerState.currentPage < wallets.size) onWalletSelected(wallets[pagerState.currentPage]) }

    Column {
        HorizontalPager(state = pagerState, contentPadding = PaddingValues(horizontal = 40.dp), pageSpacing = 14.dp) { page ->
            val mod = Modifier.graphicsLayer {
                val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                alpha = lerp(0.7f, 1f, 1f - offset.coerceIn(0f, 1f))
                scaleY = lerp(0.92f, 1f, 1f - offset.coerceIn(0f, 1f))
                scaleX = lerp(0.95f, 1f, 1f - offset.coerceIn(0f, 1f))
            }
            if (page < wallets.size) WalletCard(wallets[page], mod) { onDeleteRequested(wallets[page]) }
            else AddWalletCard(mod, onAddWallet)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(wallets.size + 1) { i ->
                val sel = pagerState.currentPage == i
                val w by animateDpAsState(if (sel) 20.dp else 6.dp, label = "ind")
                Box(Modifier.padding(horizontal = 3.dp).clip(CircleShape).background(if (sel) Primary500 else Neutral700).size(w, 5.dp))
            }
        }
    }
}

@Composable
fun AddWalletCard(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth().height(180.dp),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        colors = CardDefaults.cardColors(containerColor = Neutral850),
        border = BorderStroke(1.dp, Primary500.copy(alpha = 0.3f)),
        onClick = onClick
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.AddCircleOutline, null, tint = Primary400, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(8.dp))
                Text("Add Wallet", style = MaterialTheme.typography.titleSmall, color = Primary400, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun WalletCard(wallet: Wallet, modifier: Modifier = Modifier, onDelete: () -> Unit) {
    val gradient = when (wallet.type) {
        "Bank" -> Brush.linearGradient(listOf(Primary600, Primary500))
        "MFS" -> Brush.linearGradient(listOf(Color(0xFFD4145A), Color(0xFFFBB03B)))
        else -> Brush.linearGradient(listOf(Accent500, Color(0xFF80D0C7)))
    }
    Card(modifier = modifier.fillMaxWidth().height(180.dp), shape = RoundedCornerShape(NexTheme.radius.xl), elevation = CardDefaults.cardElevation(4.dp)) {
        Box(Modifier.fillMaxSize().background(gradient).padding(20.dp)) {
            Box(Modifier.size(120.dp).offset(x = 160.dp, y = (-60).dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)))
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column {
                        Text(wallet.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(wallet.type.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f), letterSpacing = 1.sp)
                    }
                    Icon(when (wallet.type) { "Bank" -> Icons.Default.AccountBalance; "MFS" -> Icons.Default.Smartphone; else -> Icons.Default.AccountBalanceWallet }, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.weight(1f))
                if (!wallet.accountNumber.isNullOrBlank()) {
                    Text("•••• ${wallet.accountNumber!!.takeLast(4)}", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f), letterSpacing = 2.sp)
                    Spacer(Modifier.height(10.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column {
                        Text("BALANCE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                        Text(wallet.balance.formatToBDT(), style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.2f))) {
                        Icon(Icons.Outlined.Delete, "Delete", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun WalletStatsSection(stats: WalletStats) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AppStatCard(label = "Income", value = stats.totalIncome.formatToBDT(), modifier = Modifier.weight(1f), icon = Icons.AutoMirrored.Outlined.TrendingUp, valueColor = Success400)
        AppStatCard(label = "Expense", value = stats.totalExpense.formatToBDT(), modifier = Modifier.weight(1f), icon = Icons.AutoMirrored.Outlined.TrendingDown, valueColor = Error400)
    }
}

@Composable
fun EmptyTransactionsState() {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text("No transactions for this wallet", style = MaterialTheme.typography.bodyMedium, color = Neutral500)
    }
}

@Composable
fun WalletSkeleton(padding: PaddingValues) {
    Column(Modifier.padding(padding).padding(top = 16.dp)) {
        SkeletonLoader(Modifier.fillMaxWidth().height(180.dp).padding(horizontal = 40.dp).clip(RoundedCornerShape(NexTheme.radius.xl)))
        Spacer(Modifier.height(24.dp))
        Row(Modifier.padding(horizontal = 20.dp)) {
            SkeletonLoader(Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(NexTheme.radius.md)))
            Spacer(Modifier.width(12.dp))
            SkeletonLoader(Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(NexTheme.radius.md)))
        }
    }
}

@Composable
fun DeleteWalletDialog(walletName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neutral850,
        title = { Text("Delete Wallet", color = Neutral100) },
        text = { Text("Delete '$walletName' and all its transactions? This cannot be undone.", color = Neutral300) },
        confirmButton = { Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = Error500)) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
