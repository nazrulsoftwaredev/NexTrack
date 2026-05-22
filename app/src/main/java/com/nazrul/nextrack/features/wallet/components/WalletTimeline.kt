package com.nazrul.nextrack.features.wallet.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import com.nazrul.nextrack.core.ui.theme.NexTheme
import androidx.paging.compose.LazyPagingItems
import com.nazrul.nextrack.features.wallet.data.TimelineUtils
import com.nazrul.nextrack.features.wallet.detail.TransactionUiModel

import androidx.paging.LoadState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WalletTimeline(
    transactions: LazyPagingItems<TransactionUiModel>,
    onTransactionClick: (com.nazrul.nextrack.core.domain.model.Transaction) -> Unit,
    onTransactionLongPress: (com.nazrul.nextrack.core.domain.model.Transaction) -> Unit = {},
    modifier: Modifier = Modifier,
    collapsedHeaders: Set<String> = emptySet(),
    onHeaderClick: (String) -> Unit = {},
    headerContent: @Composable () -> Unit = {}
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            headerContent()
        }

        items(
            count = transactions.itemCount,
            key = { index -> 
                when (val item = transactions.peek(index)) {
                    is TransactionUiModel.TransactionItem -> "${item.transaction.id}_${index}"
                    is TransactionUiModel.Header -> "header_${item.title}"
                    null -> "loading_$index"
                }
            },
            contentType = { index ->
                when (transactions.peek(index)) {
                    is TransactionUiModel.TransactionItem -> "transaction"
                    is TransactionUiModel.Header -> "header"
                    else -> "loading"
                }
            }
        ) { index ->
            when (val item = transactions[index]) {
                is TransactionUiModel.TransactionItem -> {
                    val title = TimelineUtils.getGroupTitle(item.transaction.date)
                    if (!collapsedHeaders.contains(title)) {
                        WalletTransactionItem(
                            transaction = item.transaction,
                            onClick = { onTransactionClick(item.transaction) },
                            onLongPress = { onTransactionLongPress(item.transaction) },
                            modifier = Modifier
                        )
                    }
                }
                is TransactionUiModel.Header -> {
                    WalletTimelineHeader(
                        title = item.title,
                        count = item.count,
                        totalAmount = item.totalAmount,
                        isCollapsed = collapsedHeaders.contains(item.title),
                        onClick = { onHeaderClick(item.title) }
                    )
                }
                null -> {
                    // Loading item
                }
            }
        }

        // Loading footer
        when (val loadState = transactions.loadState.append) {
            is LoadState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = colors.primary.copy(alpha = 0.5f)
                        )
                    }
                }
            }
            is LoadState.Error -> {
                item {
                    Text(
                        text = "Error loading more transactions",
                        modifier = Modifier.padding(spacing.md),
                        color = colors.error
                    )
                }
            }
            else -> {}
        }
    }
}
