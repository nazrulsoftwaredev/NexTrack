package com.nazrul.nextrack.features.transaction

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.nazrul.nextrack.core.ui.components.AppCard
import com.nazrul.nextrack.core.ui.components.AppListItem
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.Success
import com.nazrul.nextrack.core.ui.theme.Error

@Composable
fun TransactionScreen(
    viewModel: TransactionViewModel = hiltViewModel()
) {
    val transactions = viewModel.transactions.collectAsLazyPagingItems()
    val isLoading = transactions.loadState.refresh is LoadState.Loading

    if (isLoading && transactions.itemCount == 0) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            repeat(6) {
                SkeletonLoader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .padding(vertical = 4.dp)
                )
            }
        }
    } else {
        if (transactions.itemCount == 0) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No transactions found.", style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    count = transactions.itemCount,
                    key = transactions.itemKey { it.id }
                ) { index ->
                    val transaction = transactions[index] ?: return@items
                    val color = if (transaction.type == "Income") Success else Error
                    val prefix = if (transaction.type == "Income") "+" else "-"
                    
                    AppCard {
                        AppListItem(
                            headline = transaction.category,
                            supportingText = buildString {
                                if (transaction.note.isNotBlank()) {
                                    append(transaction.note)
                                }
                                if (!transaction.transactionId.isNullOrBlank()) {
                                    if (isNotEmpty()) append("\n")
                                    append("Txn ID: ${transaction.transactionId}")
                                }
                            },
                            leadingContent = {
                                Icon(
                                    Icons.Default.AttachMoney,
                                    contentDescription = null,
                                    tint = color
                                )
                            },
                            trailingContent = {
                                Text(
                                    text = "$prefix৳${transaction.amount}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = color
                                )
                            }
                        )
                    }
                }

                if (transactions.loadState.append is LoadState.Loading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }
}
