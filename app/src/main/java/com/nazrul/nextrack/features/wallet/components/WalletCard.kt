package com.nazrul.nextrack.features.wallet.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.detectWalletBrand
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.util.Locale

@Composable
fun WalletCard(
    wallet: Wallet,
    modifier: Modifier = Modifier,
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    
    val brand = remember(wallet.name) { detectWalletBrand(wallet.name) }
    val brandColor = brand?.color ?: colors.primary
    
    val cardBackground = brandColor.copy(0.2f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(NexTheme.radius.xl))
            .background(cardBackground)
            .border(
                1.dp,
                colors.borderSubtle.copy(alpha = 0.5f),
                RoundedCornerShape(NexTheme.radius.xl)
            )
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
                        .background(brandColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(brandColor)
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
                    text = wallet.balance.formatToBDT(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
