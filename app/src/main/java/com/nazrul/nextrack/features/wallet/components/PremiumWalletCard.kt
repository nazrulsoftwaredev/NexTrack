package com.nazrul.nextrack.features.wallet.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.theme.*

@Composable
fun PremiumWalletCard(
    wallet: Wallet,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(NexTheme.radius.xl))
            .background(
                Brush.linearGradient(
                    listOf(
                        colors.surface.copy(alpha = 0.8f),
                        colors.card.copy(alpha = 0.6f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(NexTheme.radius.xl))
            .padding(spacing.xl)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = wallet.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = wallet.type.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        letterSpacing = 1.sp
                    )
                }
                
                // Brand Indicator
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(NexTheme.radius.md))
                        .background(colors.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(colors.primary)
                    )
                }
            }

            Column {
                val accountNumber = wallet.accountNumber
                if (!accountNumber.isNullOrBlank()) {
                    Text(
                        text = accountNumber.chunked(4).joinToString(" "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        letterSpacing = 2.sp
                    )
                }
                Spacer(modifier = Modifier.height(spacing.xs))
                Text(
                    text = "৳${String.format("%,.2f", wallet.balance)}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
