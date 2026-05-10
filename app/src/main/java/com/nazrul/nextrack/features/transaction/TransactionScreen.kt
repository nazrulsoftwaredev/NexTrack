package com.nazrul.nextrack.features.transaction

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.AppCard
import com.nazrul.nextrack.core.ui.components.AppListItem
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.Success
import com.nazrul.nextrack.core.ui.theme.Error

@Composable
fun TransactionScreen(
    viewModel: TransactionViewModel = hiltViewModel()
) {
    val transactions by viewModel.transactions.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    if (isLoading) {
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
        if (transactions.isEmpty()) {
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
                    items = transactions,
                    key = { it.id }
                ) { transaction ->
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
            }
        }
    }
}
