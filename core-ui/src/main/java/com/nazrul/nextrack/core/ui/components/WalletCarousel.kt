package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun WalletCarousel(
    wallets: List<WalletItem>,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(wallets) { wallet ->
            WalletCard(
                name = wallet.name,
                type = wallet.type,
                balance = wallet.balance
            )
        }
    }
}

data class WalletItem(
    val id: Long,
    val name: String,
    val type: String,
    val balance: String
)
