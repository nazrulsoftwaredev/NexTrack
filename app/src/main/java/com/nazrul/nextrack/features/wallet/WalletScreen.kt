package com.nazrul.nextrack.features.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppFAB
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog
import com.nazrul.nextrack.core.ui.components.LongPressAction
import com.nazrul.nextrack.core.ui.components.LongPressActionSheet
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.components.heavy
import com.nazrul.nextrack.core.ui.components.longPressable
import com.nazrul.nextrack.core.ui.components.rememberHaptic
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.dashboard.components.SectionHeader
import com.nazrul.nextrack.features.wallet.components.EditWalletModal
import com.nazrul.nextrack.features.wallet.components.WalletsRecentActivityList
import com.nazrul.nextrack.features.wallet.components.WalletCard
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    onNavigateToAddWallet: () -> Unit = {},
    onNavigateToWalletDetail: (Long) -> Unit = {},
    onNavigateToAllActivity: () -> Unit = {},
    viewModel: WalletViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var longPressedWallet by remember { mutableStateOf<Wallet?>(null) }
    var editingWallet by remember { mutableStateOf<Wallet?>(null) }
    var deletingWallet by remember { mutableStateOf<Wallet?>(null) }
    val haptic = rememberHaptic()

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    NexTheme.radius

    // Staggered entrance animation state
    var showContent by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading && !showContent) {
            delay(50)
            showContent = true
        }
    }

    NexTrackScaffold(
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = 80.dp)) {
                AppFAB(
                    onClick = { onNavigateToAddWallet() },
                    icon = Icons.Rounded.Add,
                    label = "Add Wallet"
                )
            }
        }) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
                .background(colors.background)
        ) {
            if (uiState.isLoading) {
                Box(Modifier.fillMaxSize()) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = colors.primary,
                        strokeWidth = 3.dp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = spacing.massive),
                    verticalArrangement = Arrangement.spacedBy(spacing.lg)
                ) {
                    item(key = "wallets_section") {
                        StaggeredEntrance(visible = showContent, index = 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {

                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = spacing.screenPadding),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.md)
                                ) {
                                    items(uiState.wallets, key = { it.id }) { wallet ->
                                        WalletCard(
                                            wallet = wallet,
                                            modifier = Modifier
                                                .width(280.dp)
                                                .longPressable(
                                                    onClick = { onNavigateToWalletDetail(wallet.id) },
                                                    onLongPress = {
                                                        haptic.heavy(); longPressedWallet = wallet
                                                    }))
                                    }

                                    item {
                                        AddWalletCard(
                                            modifier = Modifier
                                                .width(180.dp)
                                                .height(170.dp)
                                                .clickable { onNavigateToAddWallet() })
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(spacing.sectionGap)) }

                    if (uiState.recentTransactions.isNotEmpty()) {
                        item(key = "recent_activity") {
                            StaggeredEntrance(visible = showContent, index = 2) {
                                Column(modifier = Modifier.padding(horizontal = spacing.screenPadding)) {
                                    SectionHeader(
                                        title = "Recent Activity",
                                        modifier = Modifier.padding(horizontal = spacing.xs),
                                        action = "See All",
                                        onAction = onNavigateToAllActivity
                                    )
                                    Spacer(Modifier.height(spacing.md))
                                    WalletsRecentActivityList(
                                        transactions = uiState.recentTransactions,
                                        onTransactionClick = { selectedTransaction = it },
                                    )
                                }
                            }
                        }
                    } else if (uiState.wallets.isEmpty()) {
                        item {
                            StaggeredEntrance(visible = showContent, index = 2) {
                                EmptyWalletsState(onAddClick = onNavigateToAddWallet)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedTransaction?.let { transaction ->
        TransactionDetailModal(
            transaction = transaction, onDismiss = { selectedTransaction = null })
    }

    // Long press action sheet
    longPressedWallet?.let { wallet ->
        LongPressActionSheet(
            title = wallet.name,
            subtitle = "${wallet.type} • ${wallet.balance.formatToBDT()}",
            actions = buildList {
                add(LongPressAction("Edit", Icons.Default.Edit) {
                    editingWallet = wallet; longPressedWallet = null
                })
                add(LongPressAction("View Details", Icons.Default.Info) {
                    onNavigateToWalletDetail(
                        wallet.id
                    ); longPressedWallet = null
                })
                if (wallet.isRemovable) {
                    add(
                        LongPressAction(
                            "Delete",
                            Icons.Default.Delete,
                            destructive = true
                        ) { deletingWallet = wallet; longPressedWallet = null })
                }
            },
            onDismiss = { longPressedWallet = null })
    }

    // Edit wallet modal
    editingWallet?.let { wallet ->
        EditWalletModal(
            wallet = wallet,
            onDismiss = { editingWallet = null },
            onDelete = { deletingWallet = wallet; editingWallet = null },
            onSave = { updated -> viewModel.updateWallet(updated); editingWallet = null })
    }

    // Delete confirmation
    deletingWallet?.let { wallet ->
        DeleteConfirmDialog(
            title = "Delete ${wallet.name}?",
            message = "This will delete the wallet and all its transactions. This cannot be undone.",
            onConfirm = { viewModel.deleteWallet(wallet); deletingWallet = null },
            onDismiss = { deletingWallet = null })
    }
}

@Composable
fun AddWalletCard(modifier: Modifier = Modifier) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(radius.xl),
        color = colors.surface.copy(alpha = 0.2f),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.borderSubtle.copy(alpha = 0.5f))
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
                    modifier = Modifier.size(spacing.xxl)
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
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    NexTheme.radius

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
        AppButton(
            text = "Create First Wallet", onClick = onAddClick, modifier = Modifier
        )
    }
}
