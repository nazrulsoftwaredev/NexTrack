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
import com.nazrul.nextrack.core.ui.theme.NexColors
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun WalletBreakdownSection(wallets: List<Wallet>) {
    val total = wallets.sumOf { it.balance }.coerceAtLeast(1.0)
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
    
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xxl)
    ) {
        // Segmented Bar
        Row(
            Modifier
                .fillMaxWidth()
                .height(spacing.sm)
                .clip(CircleShape)
                .background(colors.surface)
        ) {
            wallets.forEach { w ->
                val weight = (w.balance / total).toFloat()
                if (weight > 0.01f) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .weight(weight)
                            .background(getWalletColor(w.type, colors))
                    )
                }
            }
        }

        // Wallet List
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xl)) {
            wallets.filter { it.balance > 0 }.forEach { w ->
                val pct = (w.balance / total * 100).toInt()
                val color = getWalletColor(w.type, colors)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Box(Modifier.size(spacing.xs + 2.dp).background(color, CircleShape))
                            Text(
                                text = w.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(Modifier.height(spacing.xs))
                        Text(
                            text = w.balance.formatToBDT(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
                    
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun getWalletColor(type: String, colors: NexColors): Color = when (type.uppercase()) {
    "CASH" -> colors.success; "MFS" -> colors.error; "BANK" -> colors.primary; "SAVINGS" -> colors.warning; else -> colors.accent
}
