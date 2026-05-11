package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.detectWalletBrand
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun WalletBalancesSection(wallets: List<Wallet>, onViewAll: () -> Unit, modifier: Modifier = Modifier) {
    val spacing = NexTheme.spacing
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.sm + 2.dp)) {
        SectionHeader("Accounts", action = "View all", onAction = onViewAll)
        Column(modifier = Modifier.padding(horizontal = spacing.screenPadding), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            wallets.take(3).forEach { WalletItemCard(it) }
        }
    }
}

@Composable
private fun WalletItemCard(wallet: Wallet) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val brandColor = remember(wallet.name) { 
        detectWalletBrand(wallet.name)?.color ?: colors.primary 
    }
    Surface(color = colors.surface, shape = RoundedCornerShape(NexTheme.radius.md)) {
        Row(modifier = Modifier.fillMaxWidth().padding(spacing.md + 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).background(brandColor.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.AccountBalanceWallet, null, tint = brandColor, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(spacing.md + 2.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(wallet.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                Text(wallet.type, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            }
            Text(wallet.balance.formatToBDT(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        }
    }
}
