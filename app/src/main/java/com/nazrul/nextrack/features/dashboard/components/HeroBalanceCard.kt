package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlin.math.roundToInt

@Composable
fun HeroBalanceCard(
    totalBalance: Double,
    netMonthly: Double,
    savingsRate: Float,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    val isPositive = netMonthly >= 0
    val accentColor = if (isPositive) Success400.copy(alpha = 0.85f) else Error400.copy(alpha = 0.85f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = colors.surface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    colors = listOf(
                        colors.primary.copy(alpha = 0.14f),
                        colors.accent.copy(alpha = 0.06f),
                        colors.surface
                    )
                )
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = spacing.cardPadding, vertical = spacing.sectionGap)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total Balance",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary.copy(alpha = 0.95f),
                        fontWeight = FontWeight.Normal
                    )
                    IconButton(
                        onClick = onToggleVisibility,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = colors.textMuted.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.gridGap))

                Text(
                    text = if (isVisible) totalBalance.formatToBDT() else "••••••••",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(spacing.xxxl))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val prefix = if (netMonthly > 0) "+" else ""
                        Text(
                            text = "↑ $prefix${netMonthly.formatToBDT()} this month",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = colors.primary
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.15f))
                    ) {
                        Text(
                            text = "${(savingsRate * 100).roundToInt()}% saved",
                            modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs + 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}
