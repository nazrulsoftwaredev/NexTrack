package com.nazrul.nextrack.features.analytics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.analytics.components.WalletBreakdownSection

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                shape = RoundedCornerShape(NexTheme.radius.xl),
                color = Neutral850,
                border = BorderStroke(1.dp, Neutral800)
            ) {
                BalanceHeroCard(
                    balance = "৳${uiState.financialStats.netProfit.toInt()}",
                    trend = if (uiState.financialStats.growthRate != 0f) "${uiState.financialStats.growthRate}% from last range" else "Track your profit",
                    greeting = "Total Profit",
                    isVisible = uiState.isBalanceVisible,
                    onToggleVisibility = viewModel::toggleBalanceVisibility,
                    contentPadding = PaddingValues(20.dp)
                )
            }
        }

        item { TimeFilterRow(uiState.selectedRange, viewModel::onTimeRangeSelected) }

        item { KpiGrid(uiState.financialStats) }

        if (uiState.incomeTrends.isNotEmpty()) {
            item {
                SectionHeader("Income Trend")
                IncomeTrendChart(uiState.incomeTrends)
            }
        }

        if (uiState.smartInsights.isNotEmpty()) {
            item { SectionHeader("Smart Insights") }
            items(uiState.smartInsights) { InsightCard(it) }
        }

        if (uiState.wallets.isNotEmpty()) {
            item {
                SectionHeader("Wallet Distribution")
                WalletBreakdownSection(uiState.wallets)
            }
        }

        if (uiState.categoryDistribution.isNotEmpty()) {
            item {
                SectionHeader("Top Categories")
                CategoryDistributionSection(uiState.categoryDistribution)
            }
        }

        if (uiState.topClients.isNotEmpty()) {
            item {
                SectionHeader("Top Clients")
                TopClientsSection(uiState.topClients)
            }
        }

        if (!uiState.isLoading && uiState.incomeTrends.isEmpty() && uiState.topClients.isEmpty()) {
            item { EmptyAnalyticsState() }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Neutral100,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
    )
}

@Composable
fun TimeFilterRow(selectedRange: TimeRange, onRangeSelected: (TimeRange) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(TimeRange.entries.toTypedArray()) { range ->
            val isSelected = range == selectedRange
            val label = when (range) {
                TimeRange.WEEK -> "7D"
                TimeRange.MONTH -> "30D"
                TimeRange.QUARTER -> "90D"
                TimeRange.YEAR -> "1Y"
                TimeRange.ALL -> "ALL"
            }
            Surface(
                onClick = { onRangeSelected(range) },
                shape = RoundedCornerShape(NexTheme.radius.sm),
                color = if (isSelected) Primary500 else Neutral800,
                border = if (isSelected) null else BorderStroke(1.dp, Neutral750)
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Color.White else Neutral400
                )
            }
        }
    }
}

@Composable
fun KpiGrid(stats: FinancialStats) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiCard(
                label = "Total Income",
                value = "৳${stats.totalIncome.toInt()}",
                color = Success400,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = "Total Expense",
                value = "৳${stats.totalExpense.toInt()}",
                color = Error400,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiCard(
                label = "Savings Rate",
                value = "${(stats.savingsRate * 100).toInt()}%",
                color = Primary400,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = "Net Profit",
                value = "৳${stats.netProfit.toInt()}",
                color = if (stats.netProfit >= 0) Success400 else Error400,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun KpiCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = Neutral850,
        border = BorderStroke(1.dp, Neutral800)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral500)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
fun CategoryDistributionSection(distribution: List<CategoryAnalytics>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        distribution.take(5).forEach { CategoryProgressRow(it.category, it.count, it.percentage) }
    }
}

@Composable
fun CategoryProgressRow(category: String, count: Int, progress: Float) {
    val anim by animateFloatAsState(progress, tween(800), label = "cat_prog")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(category, style = MaterialTheme.typography.bodyMedium, color = Neutral200)
            Text("$count works", style = MaterialTheme.typography.labelSmall, color = Neutral500)
        }
        LinearProgressIndicator(
            progress = { anim },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = Primary500,
            trackColor = Neutral750
        )
    }
}

@Composable
fun TopClientsSection(clients: List<ClientInsight>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        clients.take(5).forEachIndexed { i, insight ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = (i + 1).toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Primary400,
                    modifier = Modifier.width(20.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(insight.clientName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = Neutral100)
                    Text("${insight.totalWorkCount} projects", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                }
                Text("৳${insight.totalIncome.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Neutral100)
            }
            if (i < (clients.size.coerceAtMost(5) - 1)) HorizontalDivider(color = Neutral750)
        }
    }
}

@Composable
fun IncomeTrendChart(points: List<IncomePoint>) {
    val data = points.map { it.amount.toFloat() }
    val maxVal = data.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(180.dp)
            .background(Neutral850, RoundedCornerShape(NexTheme.radius.md))
            .padding(16.dp)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (data.size > 1) {
                val w = size.width
                val h = size.height
                val sp = w / (data.size - 1)
                val path = Path().apply {
                    data.forEachIndexed { i, v ->
                        val x = i * sp
                        val y = h - (v / maxVal * h)
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(path, Primary500, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                val fill = Path().apply {
                    addPath(path)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(fill, Brush.verticalGradient(listOf(Primary500.copy(alpha = 0.2f), Color.Transparent)))
            }
        }
        Row(Modifier.align(Alignment.TopEnd), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.TrendingUp, null, tint = Success400, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Growth", style = MaterialTheme.typography.labelSmall, color = Success400, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun InsightCard(message: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = Neutral850,
        border = BorderStroke(1.dp, Neutral800)
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Primary500.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lightbulb, null, tint = Primary400, modifier = Modifier.size(16.dp))
            }
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                color = Neutral200
            )
        }
    }
}

@Composable
fun EmptyAnalyticsState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("No data for this period", style = MaterialTheme.typography.titleSmall, color = Neutral400)
        Text("Start logging to see insights", style = MaterialTheme.typography.bodySmall, color = Neutral500)
    }
}
