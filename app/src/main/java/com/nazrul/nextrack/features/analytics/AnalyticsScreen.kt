package com.nazrul.nextrack.features.analytics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import com.nazrul.nextrack.core.domain.model.CategoryAnalytics
import com.nazrul.nextrack.core.domain.model.ClientInsight
import com.nazrul.nextrack.core.domain.model.FinancialStats
import com.nazrul.nextrack.core.domain.model.IncomePoint
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*

import com.nazrul.nextrack.features.analytics.components.WalletBreakdownSection

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            AnalyticsHeader()
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                shape = RoundedCornerShape(28.dp),
                color = SurfaceVariant.copy(alpha = 0.3f)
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

        item {
            TimeFilterRow(
                selectedRange = uiState.selectedRange,
                onRangeSelected = viewModel::onTimeRangeSelected
            )
        }

        item {
            OverviewMetrics(uiState.financialStats)
        }

        if (uiState.incomeTrends.isNotEmpty()) {
            item {
                SectionHeader(title = "Income Trend")
                IncomeTrendChart(uiState.incomeTrends)
            }
        }

        if (uiState.wallets.isNotEmpty()) {
            item {
                SectionHeader(title = "Wallet Distribution")
                WalletBreakdownSection(uiState.wallets)
            }
        }

        if (uiState.categoryDistribution.isNotEmpty()) {
            item {
                SectionHeader(title = "Top Categories")
                CategoryDistributionSection(uiState.categoryDistribution)
            }
        }

        if (uiState.topClients.isNotEmpty()) {
            item {
                SectionHeader(title = "Top Clients")
                TopClientsSection(uiState.topClients)
            }
        }

        if (uiState.smartInsights.isNotEmpty()) {
            item {
                SectionHeader(title = "Smart Insights")
            }
            items(uiState.smartInsights) { insight ->
                InsightTimelineItem(message = insight)
            }
        }
        
        if (!uiState.isLoading && uiState.incomeTrends.isEmpty() && uiState.topClients.isEmpty()) {
            item {
                EmptyAnalyticsState()
            }
        }
    }
}

@Composable
fun AnalyticsHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp)
    ) {
        Text(
            "Analytics",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = OnBackground
        )
        Text(
            "Financial intelligence dashboard",
            style = MaterialTheme.typography.bodyMedium,
            color = OnBackground.copy(alpha = 0.5f)
        )
    }
}

@Composable
fun TimeFilterRow(
    selectedRange: TimeRange,
    onRangeSelected: (TimeRange) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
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
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) Primary else SurfaceVariant.copy(alpha = 0.5f),
                contentColor = if (isSelected) OnPrimary else OnSurface.copy(alpha = 0.6f)
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun OverviewMetrics(stats: FinancialStats) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        MetricRow("Total Income", "৳${stats.totalIncome.toInt()}", Success)
        MetricRow("Total Expense", "৳${stats.totalExpense.toInt()}", Error)
        
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = Outline.copy(alpha = 0.3f)
        )
        
        // Profit Calculation Breakdown
        ProfitCalculationCard(stats)
        
        HorizontalDivider(
            modifier = Modifier.padding(top = 8.dp),
            color = Outline.copy(alpha = 0.3f)
        )
        
        MetricRow("Savings Rate", "${(stats.savingsRate * 100).toInt()}%", Primary)
    }
}

@Composable
fun ProfitCalculationCard(stats: FinancialStats) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = Primary.copy(alpha = 0.08f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Calculation breakdown
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "৳${stats.totalIncome.toInt()}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Success
            )
            Text(
                "−",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = OnSurface.copy(alpha = 0.6f)
            )
            Text(
                "৳${stats.totalExpense.toInt()}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Error
            )
            Text(
                "=",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = OnSurface.copy(alpha = 0.6f)
            )
            Text(
                "৳${stats.netProfit.toInt()}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (stats.netProfit >= 0) Success else Error
            )
        }
        
        // Label
        Text(
            "Net Profit = Income − Expense",
            style = MaterialTheme.typography.labelSmall,
            color = OnSurface.copy(alpha = 0.5f),
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
fun MetricRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = OnSurface.copy(alpha = 0.6f)
        )
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
fun CategoryDistributionSection(distribution: List<CategoryAnalytics>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        distribution.take(5).forEach { item ->
            CategoryProgressRow(item.category, item.count, item.percentage)
        }
    }
}

@Composable
fun CategoryProgressRow(category: String, count: Int, progress: Float) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 1000),
        label = "progress"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                category,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = OnSurface
            )
            Text(
                "$count works",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurface.copy(alpha = 0.4f)
            )
        }
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
            color = Primary,
            trackColor = Outline.copy(alpha = 0.2f)
        )
    }
}

@Composable
fun TopClientsSection(clients: List<ClientInsight>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        clients.take(5).forEachIndexed { index, insight ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = (index + 1).toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Primary,
                    modifier = Modifier.width(20.dp)
                )
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        insight.clientName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = OnSurface
                    )
                    Text(
                        "${insight.totalWorkCount} projects",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnSurface.copy(alpha = 0.4f)
                    )
                }

                Text(
                    "৳${insight.totalIncome.toInt()}",
                    fontWeight = FontWeight.Bold,
                    color = OnSurface,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (index < (clients.size.coerceAtMost(5) - 1)) {
                HorizontalDivider(color = Outline.copy(alpha = 0.1f))
            }
        }
    }
}

@Composable
fun IncomeTrendChart(points: List<IncomePoint>) {
    val data = points.map { it.amount.toFloat() }
    val maxVal = data.maxOrNull() ?: 1f
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(180.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val spacing = width / (data.size - 1).coerceAtLeast(1)
            
            val path = Path().apply {
                data.forEachIndexed { index, value ->
                    val x = index * spacing
                    val y = height - (value / maxVal * height)
                    if (index == 0) moveTo(x, y) else lineTo(x, y)
                }
            }

            // Draw line
            drawPath(
                path = path,
                color = Primary,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            )
            
            // Draw gradient
            val fillPath = Path().apply {
                addPath(path)
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Primary.copy(alpha = 0.1f),
                        Color.Transparent
                    )
                )
            )
        }
        
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.TrendingUp,
                contentDescription = null,
                tint = Success,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                "Growth",
                style = MaterialTheme.typography.labelSmall,
                color = Success,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun InsightTimelineItem(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(16.dp)
            )
        }
        
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = OnSurface.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun EmptyAnalyticsState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "No data for this period",
            style = MaterialTheme.typography.titleMedium,
            color = OnSurface.copy(alpha = 0.6f)
        )
        Text(
            "Start logging transactions to see insights",
            style = MaterialTheme.typography.bodySmall,
            color = OnSurface.copy(alpha = 0.4f)
        )
    }
}
