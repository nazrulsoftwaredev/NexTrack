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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.Error
import com.nazrul.nextrack.core.ui.theme.Primary
import com.nazrul.nextrack.core.ui.theme.Success
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.components.SectionHeader
import com.nazrul.nextrack.features.dashboard.components.SectionTitle
import com.nazrul.nextrack.features.dashboard.components.TransactionItem
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.dashboard.utils.DashboardDimens
import kotlin.math.absoluteValue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WalletScreen(
    onNavigateToAddWallet: () -> Unit = {},
    viewModel: WalletViewModel = hiltViewModel()
) {
    val wallets by viewModel.wallets.collectAsState()
    val recentTransactions by viewModel.recentTransactions.collectAsState()
    val walletStats by viewModel.walletStats.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var walletToDelete by remember { mutableStateOf<Wallet?>(null) }

    Scaffold { padding ->
        if (isLoading) {
            WalletSkeleton(padding)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(DashboardDimens.SectionSpacing)
            ) {
                // removed redundant section title; top app bar already shows screen title

                item {
                    WalletPagerSection(
                        wallets = wallets,
                        onWalletSelected = { viewModel.selectWallet(it) },
                        onDeleteRequested = { walletToDelete = it },
                        onAddWallet = onNavigateToAddWallet
                    )
                }

                if (wallets.isNotEmpty()) {
                    item {
                        WalletStatsSection(stats = walletStats)
                    }

                    item {
                        SectionHeader(title = "Recent Transactions", onSeeAllClick = {})
                    }

                    if (recentTransactions.isEmpty()) {
                        item {
                            EmptyTransactionsState()
                        }
                    } else {
                        items(recentTransactions, key = { it.id }) { transaction ->
                            TransactionItem(
                                transaction = transaction,
                                onClick = { selectedTransaction = transaction }
                            )
                        }
                    }
                }
            }
        }
    }

    // Modals & Dialogs
    selectedTransaction?.let { transaction ->
        TransactionDetailModal(
            transaction = transaction,
            onDismiss = { selectedTransaction = null }
        )
    }

    walletToDelete?.let { wallet ->
        DeleteWalletDialog(
            walletName = wallet.name,
            onConfirm = {
                viewModel.deleteWallet(wallet)
                walletToDelete = null
            },
            onDismiss = { walletToDelete = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WalletPagerSection(
    wallets: List<Wallet>,
    onWalletSelected: (Wallet) -> Unit,
    onDeleteRequested: (Wallet) -> Unit,
    onAddWallet: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { wallets.size + 1 })
    
    // Synchronize selection with pager
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage < wallets.size) {
            onWalletSelected(wallets[pagerState.currentPage])
        }
    }

    Column(modifier = Modifier) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 40.dp),
            pageSpacing = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val modifier = Modifier.graphicsLayer {
                val pageOffset = (
                        (pagerState.currentPage - page) + pagerState
                            .currentPageOffsetFraction
                        ).absoluteValue
                
                alpha = lerp(
                    start = 0.7f,
                    stop = 1f,
                    fraction = 1f - pageOffset.coerceIn(0f, 1f)
                )
                
                scaleY = lerp(
                    start = 0.9f,
                    stop = 1f,
                    fraction = 1f - pageOffset.coerceIn(0f, 1f)
                )
                
                scaleX = lerp(
                    start = 0.95f,
                    stop = 1f,
                    fraction = 1f - pageOffset.coerceIn(0f, 1f)
                )
            }

            if (page < wallets.size) {
                val wallet = wallets[page]
                WalletCard(
                    wallet = wallet,
                    modifier = modifier,
                    onDelete = { onDeleteRequested(wallet) }
                )
            } else {
                AddWalletCard(
                    modifier = modifier,
                    onClick = onAddWallet
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Custom Pager Indicator
        Row(
            Modifier
                .height(8.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(wallets.size + 1) { iteration ->
                val isSelected = pagerState.currentPage == iteration
                val width by animateDpAsState(targetValue = if (isSelected) 24.dp else 8.dp, label = "")
                val color = if (isSelected) 
                    MaterialTheme.colorScheme.primary 
                else 
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .clip(CircleShape)
                        .background(color)
                        .size(width = width, height = 8.dp)
                )
            }
        }
    }
}

@Composable
fun AddWalletCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f)
        ),
        border = BorderStroke(2.dp, Brush.linearGradient(listOf(Primary.copy(alpha = 0.5f), Color.Transparent)))
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.AddCircleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Add New Wallet",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun WalletCard(
    wallet: Wallet,
    modifier: Modifier = Modifier,
    onDelete: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val gradient = when (wallet.type) {
        "Bank" -> Brush.linearGradient(listOf(primaryColor, primaryColor.copy(alpha = 0.7f)))
        "MFS" -> Brush.linearGradient(listOf(Color(0xFFD4145A), Color(0xFFFBB03B)))
        else -> Brush.linearGradient(listOf(Color(0xFF0093E9), Color(0xFF80D0C7)))
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(24.dp)
        ) {
            // Background Pattern (Simple semi-transparent circle)
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .offset(x = 180.dp, y = (-80).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
            )

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = wallet.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = wallet.type.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            letterSpacing = 1.sp
                        )
                    }
                    
                    Icon(
                        imageVector = when (wallet.type) {
                            "Bank" -> Icons.Default.AccountBalance
                            "MFS" -> Icons.Default.Smartphone
                            else -> Icons.Default.AccountBalanceWallet
                        },
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (!wallet.accountNumber.isNullOrBlank()) {
                    Text(
                        text = "**** **** **** " + wallet.accountNumber!!.takeLast(4),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.9f),
                        letterSpacing = 4.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "CURRENT BALANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                        Text(
                            text = wallet.balance.formatToBDT(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                    }
                    
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WalletStatsSection(stats: WalletStats) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DashboardDimens.ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(DashboardDimens.ItemSpacing)
    ) {
        AppStatCard(
            modifier = Modifier.weight(1f),
            label = "Income",
            value = stats.totalIncome.formatToBDT(),
            icon = Icons.AutoMirrored.Outlined.TrendingUp,
            valueColor = Success
        )
        AppStatCard(
            modifier = Modifier.weight(1f),
            label = "Expense",
            value = stats.totalExpense.formatToBDT(),
            icon = Icons.AutoMirrored.Outlined.TrendingDown,
            valueColor = Error
        )
    }
}

@Composable
fun EmptyTransactionsState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "No transactions found for this wallet", 
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun WalletSkeleton(padding: PaddingValues) {
    Column(modifier = Modifier.padding(padding).padding(top = 16.dp)) {
        SkeletonLoader(
            modifier = Modifier
                .width(150.dp)
                .height(28.dp)
                .padding(horizontal = DashboardDimens.ScreenPadding)
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(modifier = Modifier.height(DashboardDimens.SectionSpacing))
        SkeletonLoader(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .padding(horizontal = 40.dp)
                .clip(RoundedCornerShape(28.dp))
        )
        Spacer(modifier = Modifier.height(DashboardDimens.SectionSpacing))
        Row(modifier = Modifier.padding(horizontal = DashboardDimens.ScreenPadding)) {
            SkeletonLoader(modifier = Modifier.weight(1f).height(80.dp).clip(RoundedCornerShape(20.dp)))
            Spacer(modifier = Modifier.width(DashboardDimens.ItemSpacing))
            SkeletonLoader(modifier = Modifier.weight(1f).height(80.dp).clip(RoundedCornerShape(20.dp)))
        }
        Spacer(modifier = Modifier.height(DashboardDimens.SectionSpacing))
        repeat(3) {
            SkeletonLoader(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = DashboardDimens.ScreenPadding)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.height(DashboardDimens.ItemSpacing))
        }
    }
}

@Composable
fun DeleteWalletDialog(walletName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Wallet") },
        text = { Text("Are you sure you want to delete '$walletName'? This will also delete all associated transactions. This action cannot be undone.") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
