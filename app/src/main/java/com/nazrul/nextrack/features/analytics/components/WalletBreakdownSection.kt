package com.nazrul.nextrack.features.analytics.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun WalletBreakdownSection(
    wallets: List<Wallet>
) {
    val total = wallets.sumOf { it.balance }.coerceAtLeast(1.0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Multi-color progress bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            wallets.forEach { wallet ->
                val weight = (wallet.balance / total).toFloat()
                if (weight > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(weight)
                            .background(getWalletColor(wallet.type))
                    )
                }
            }
        }

        // Wallet list
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            wallets.forEach { wallet ->
                val percentage = (wallet.balance / total * 100).toInt()
                val color = getWalletColor(wallet.type)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(color, CircleShape)
                        )
                        Text(
                            text = wallet.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = wallet.balance.formatToBDT(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$percentage%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun getWalletColor(type: String): Color {
    return when (type.uppercase()) {
        "CASH" -> Color(0xFF4CAF50)
        "MFS" -> Color(0xFFE91E63)
        "BANK" -> Color(0xFF2196F3)
        "SAVINGS" -> Color(0xFFFF9800)
        else -> Color(0xFF9C27B0)
    }
}
