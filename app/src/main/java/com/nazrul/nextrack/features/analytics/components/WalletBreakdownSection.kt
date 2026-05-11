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
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun WalletBreakdownSection(wallets: List<Wallet>) {
    val total = wallets.sumOf { it.balance }.coerceAtLeast(1.0)
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Neutral750)) {
            wallets.forEach { w ->
                val weight = (w.balance / total).toFloat()
                if (weight > 0) Box(Modifier.fillMaxHeight().weight(weight).background(getWalletColor(w.type)))
            }
        }
        wallets.forEach { w ->
            val pct = (w.balance / total * 100).toInt()
            val color = getWalletColor(w.type)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(8.dp).background(color, CircleShape))
                    Text(w.name, style = MaterialTheme.typography.bodyMedium, color = Neutral200)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(w.balance.formatToBDT(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Neutral100)
                    Text("$pct%", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                }
            }
        }
    }
}

private fun getWalletColor(type: String): Color = when (type.uppercase()) {
    "CASH" -> Success400; "MFS" -> Error400; "BANK" -> Primary400; "SAVINGS" -> Warning400; else -> Accent400
}
