package com.nazrul.nextrack.features.wallet

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.components.BalanceHeroCard
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.components.SectionHeader
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.wallet.components.PremiumWalletCard
import com.nazrul.nextrack.features.wallet.components.WalletTransactionItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    onNavigateToAddWallet: () -> Unit = {},
    onNavigateToWalletDetail: (Long) -> Unit = {},
    onNavigateToAllActivity: () -> Unit = {},
    viewModel: WalletViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    var isBalanceVisible by remember { mutableStateOf(true) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }

    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    Scaffold(
        containerColor = colors.background
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
                .background(colors.background)
        ) {
            // Ambient glow — isolated to prevent full-tree recomposition
            AmbientGlow(color = colors.primary)

            if (uiState.isLoading) {
                Box(Modifier.fillMaxSize()) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = colors.primary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = spacing.massive),
                    verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
                ) {
                    item {
                        // Top Analytics Card
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.xxl)
                                .padding(top = spacing.screenPadding),
                            shape = RoundedCornerShape(NexTheme.radius.xl),
                            color = colors.background.copy(alpha = 0.42f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
                        ) {
                            Box(modifier = Modifier.background(Brush.radialGradient(
                                colors = listOf(colors.primary.copy(alpha = 0.15f), Color.Transparent), radius = 800f
                            ))) {
                                BalanceHeroCard(
                                    balance = uiState.totalBalance.formatToBDT(),
                                    trend = "Net Portfolio Balance",
                                    greeting = "Total Balance",
                                    isVisible = isBalanceVisible,
                                    onToggleVisibility = { isBalanceVisible = !isBalanceVisible },
                                    contentPadding = PaddingValues(spacing.xxl)
                                )
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
                            SectionHeader(title = "Your Wallets")

                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = spacing.screenPadding),
                                horizontalArrangement = Arrangement.spacedBy(spacing.md)
                            ) {
                                items(uiState.wallets, key = { it.id }) { wallet ->
                                    PremiumWalletCard(
                                        wallet = wallet,
                                        modifier = Modifier
                                            .width(280.dp)
                                            .clickable { onNavigateToWalletDetail(wallet.id) }
                                    )
                                }

                                item {
                                    AddWalletCard(
                                        modifier = Modifier
                                            .width(180.dp)
                                            .height(170.dp)
                                            .clickable { onNavigateToAddWallet() }
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.recentTransactions.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "Recent Activities",
                                action = "See All",
                                onAction = onNavigateToAllActivity
                            )
                        }

                        items(uiState.recentTransactions) { transaction ->
                            WalletTransactionItem(
                                transaction = transaction,
                                onClick = { selectedTransaction = transaction }
                            )
                        }
                    } else if (uiState.wallets.isEmpty()) {
                        item {
                            EmptyWalletsState(onAddClick = onNavigateToAddWallet)
                        }
                    }
                }
            }
        }
    }

    selectedTransaction?.let { transaction ->
        TransactionDetailModal(
            transaction = transaction,
            onDismiss = { selectedTransaction = null }
        )
    }
}

@Composable
fun AddWalletCard(modifier: Modifier = Modifier) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = colors.surface.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(spacing.md))
            Text(
                text = "New Wallet",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun EmptyWalletsState(onAddClick: () -> Unit) {
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(spacing.huge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.lg)
    ) {
        Text(
            text = "No wallets yet",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textSecondary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Create a wallet to start tracking your finances",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(spacing.sm))
        Button(
            onClick = onAddClick,
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
            shape = RoundedCornerShape(NexTheme.radius.full)
        ) {
            Text("Create First Wallet", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AmbientGlow(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "ambient")
    val ambientAlpha by infiniteTransition.animateFloat(
        initialValue = 0.04f, targetValue = 0.08f, animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing), repeatMode = RepeatMode.Reverse
        ), label = "ambient_alpha"
    )
    Box(
        modifier = Modifier.fillMaxSize().alpha(ambientAlpha).graphicsLayer {
            translationX = -300f; translationY = -200f
        }
    ) {
        Spacer(modifier = Modifier.size(600.dp).graphicsLayer { alpha = 0.4f }.drawWithContent {
            drawContent()
            drawRect(brush = Brush.radialGradient(listOf(color, Color.Transparent)))
        })
    }
}
