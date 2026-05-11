package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
    val accentColor = if (isHealthy) Success400 else Warning400

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Cash Flow", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Neutral100)
                Text(if (isHealthy) "Finances look healthy" else "Spending is increasing", style = MaterialTheme.typography.bodySmall, color = Neutral500)
            }
            Surface(shape = RoundedCornerShape(NexTheme.radius.full), color = accentColor.copy(alpha = 0.1f)) {
                Text("$savingsRate%", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accentColor)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(NexTheme.radius.xl),
            colors = CardDefaults.cardColors(containerColor = Neutral850),
            onClick = onToggle
        ) {
            Box(modifier = Modifier.background(Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.06f), Color.Transparent)))) {
                Column(modifier = Modifier.fillMaxWidth().animateContentSize().padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column {
                            Text("Net Savings", style = MaterialTheme.typography.labelLarge, color = Neutral500)
                            Spacer(Modifier.height(6.dp))
                            Text(netSavings.formatToBDT(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = if (isHealthy) Neutral100 else Warning400)
                        }
                        FilledTonalIconButton(onClick = onToggle, colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Neutral750)) {
                            Icon(if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = Neutral300)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CashFlowMetricCard(Modifier.weight(1f), "Income", income, Success400, Icons.Rounded.TrendingUp)
                        CashFlowMetricCard(Modifier.weight(1f), "Expense", expense, Warning400, Icons.Rounded.TrendingDown)
                    }
                    AnimatedVisibility(isExpanded, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        Column {
                            Spacer(Modifier.height(20.dp))
                            HorizontalDivider(color = Neutral700)
                            Spacer(Modifier.height(20.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                CashFlowInsight("Saved", netSavings.formatToBDT(), accentColor)
                                CashFlowInsight("Rate", "$savingsRate%", accentColor)
                                CashFlowInsight("Spent", "${if (income > 0) ((expense / income) * 100).toInt() else 0}%", Warning400)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CashFlowMetricCard(modifier: Modifier, title: String, amount: Double, color: Color, icon: ImageVector) {
    Surface(modifier = modifier, shape = RoundedCornerShape(NexTheme.radius.md), color = color.copy(alpha = 0.06f)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(modifier = Modifier.size(36.dp).background(color.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = Neutral500)
                Text(amount.formatToBDT(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
            }
        }
    }
}

@Composable
private fun CashFlowInsight(title: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
        Text(title, style = MaterialTheme.typography.labelSmall, color = Neutral500)
    }
}
