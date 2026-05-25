package com.nazrul.nextrack.features.wallet.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.components.items.AppTransactionItem
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun WalletTransactionItem(
    transaction: Transaction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
) {
    val spacing = NexTheme.spacing

    AppTransactionItem(
        category = transaction.category,
        amount = transaction.amount.formatToBDT(),
        timestamp = transaction.date,
        type = transaction.type,
        modifier = modifier
            .padding(horizontal = spacing.screenPadding, vertical = 4.dp),
        note = transaction.note.ifBlank { null },
        balanceAfter = transaction.balanceAfter?.formatToBDT(),
        onClick = onClick,
        onLongClick = onLongPress,
    )
}
