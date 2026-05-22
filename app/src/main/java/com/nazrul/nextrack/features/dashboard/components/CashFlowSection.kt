package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun CashFlowSection(income: Double, expense: Double, isExpanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val netSavings = income - expense
    val savingsRate = if (income > 0) ((netSavings / income) * 100).toInt() else 0
    val isHealthy = netSavings >= 0
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
    val accentColor = if (isHealthy) colors.success else colors.warning

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.md + 2.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenPadding), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Cash Flow", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text(if (isHealthy) "Finances look healthy" else "Spending is increasing", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
            Surface(shape = RoundedCornerShape(NexTheme.radius.full), color = accentColor.copy(alpha = 0.1f)) {
                Text("$savingsRate%", modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs + 2.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accentColor)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenPadding),
            shape = RoundedCornerShape(NexTheme.radius.xl),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            onClick = onToggle,
            border = BorderStroke(1.dp, colors.borderSubtle)
        ) {
            Box(modifier = Modifier.background(Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.06f), Color.Transparent)))) {
                Column(modifier = Modifier.fillMaxWidth().padding(spacing.screenPadding)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column {
                            Text("Net Savings", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                            Spacer(Modifier.height(spacing.xs + 2.dp))
                            Text(netSavings.formatToBDT(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = if (isHealthy) colors.textPrimary else colors.warning)
                        }
                        FilledTonalIconButton(onClick = onToggle, colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = colors.surfaceVariant)) {
                            Icon(if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = colors.textSecondary)
                        }
                    }
                    Spacer(Modifier.height(spacing.screenPadding))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                        CashFlowMetricCard(Modifier.weight(1f), "Income", income, colors.success, Icons.AutoMirrored.Rounded.TrendingUp)
                        CashFlowMetricCard(Modifier.weight(1f), "Expense", expense, colors.warning, Icons.AutoMirrored.Rounded.TrendingDown)
                    }
                    if (isExpanded) {
                        Spacer(Modifier.height(spacing.screenPadding))
                        HorizontalDivider(color = colors.divider)
                        Spacer(Modifier.height(spacing.screenPadding))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            CashFlowInsight("Saved", netSavings.formatToBDT(), accentColor)
                            CashFlowInsight("Rate", "$savingsRate%", accentColor)
                            CashFlowInsight("Spent", "${if (income > 0) ((expense / income) * 100).toInt() else 0}%", colors.warning)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CashFlowMetricCard(modifier: Modifier, title: String, amount: Double, color: Color, icon: ImageVector) {
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = colors.cardElevated,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(spacing.md + 2.dp), verticalArrangement = Arrangement.spacedBy(spacing.sm + 2.dp)) {
            Box(modifier = Modifier.size(36.dp).background(color.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Text(amount.formatToBDT(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun CashFlowInsight(title: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
        Text(title, style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.textMuted)
    }
}
