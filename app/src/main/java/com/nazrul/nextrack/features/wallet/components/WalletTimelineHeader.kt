package com.nazrul.nextrack.features.wallet.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nazrul.nextrack.core.ui.theme.*

import com.nazrul.nextrack.features.dashboard.formatToBDT

import androidx.compose.ui.Alignment

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.dp

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
fun WalletTimelineHeader(
    title: String,
    modifier: Modifier = Modifier,
    count: Int = 0,
    totalAmount: Double = 0.0,
    isCollapsed: Boolean = false,
    onClick: () -> Unit = {}
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background.copy(alpha = 0.95f))
            .clickable { onClick() }
            .padding(horizontal = spacing.screenPadding, vertical = spacing.sm)
            .padding(top = spacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.surface.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCollapsed) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(spacing.md))
                Column {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    if (count > 0) {
                        Text(
                            text = "$count Transactions",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            fontSize = 10.sp
                        )
                    }
                }
            }
            
            if (totalAmount != 0.0) {
                val prefix = if (totalAmount > 0) "+" else ""
                Text(
                    text = "$prefix${totalAmount.formatToBDT()}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (totalAmount > 0) colors.success else colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
