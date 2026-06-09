package com.nazrul.nextrack.features.wallet.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.components.items.AppTransactionItem
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun WalletsRecentActivityList(
    transactions: List<Transaction>,
    onTransactionClick: (Transaction) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = NexTheme.spacing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        transactions.forEach { transaction ->
            AppTransactionItem(
                category = transaction.category,
                amount = transaction.amount.formatToBDT().removePrefix("৳").removePrefix("+")
                    .removePrefix("-"),
                timestamp = transaction.date,
                type = transaction.type,
                note = transaction.note.ifBlank { null },
                onClick = { onTransactionClick(transaction) }
            )
        }
    }
}
