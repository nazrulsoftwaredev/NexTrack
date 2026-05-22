package com.nazrul.nextrack.features.analytics

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.automirrored.outlined.CallReceived
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.analytics.components.WalletBreakdownSection
import com.nazrul.nextrack.features.dashboard.components.SectionHeader
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    // Staggered entrance animation state
    var showContent by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading && !showContent) {
            delay(50)
            showContent = true
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // Layered radial glow background matching Dashboard

        LazyColumn(
            state = rememberLazyListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.none)
        ) {
            item { Spacer(Modifier.height(spacing.lg)) }

            item(key = "hero_balance") {
                StaggeredEntrance(visible = showContent, index = 0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenPadding),
                        shape = RoundedCornerShape(radius.xl),
                        color = colors.background.copy(alpha = 0.42f),
                    ) {
                        Box(modifier = Modifier.background(Brush.radialGradient(
                            colors = listOf(colors.primary.copy(alpha = 0.15f), Color.Transparent), radius = 800f
                        ))) {
                            BalanceHeroCard(
                                balance = uiState.financialStats.netProfit.formatToBDT(),
                                trend = if (uiState.financialStats.growthRate != 0f) "${uiState.financialStats.growthRate}% from last range" else "Financial Summary",
                                greeting = "Net Profit",
                                isVisible = uiState.isBalanceVisible,
                                onToggleVisibility = viewModel::toggleBalanceVisibility,
                                contentPadding = PaddingValues(spacing.xxl)
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(spacing.sectionGap)) }

            item(key = "time_filter") {
                StaggeredEntrance(visible = showContent, index = 1) {
                    TimeFilterRow(uiState.selectedRange, viewModel::onTimeRangeSelected)
                }
            }

            item { Spacer(Modifier.height(spacing.sectionGap)) }

            item(key = "kpi_grid") {
                StaggeredEntrance(visible = showContent, index = 2) {
                    AnimatedKpiGrid(uiState.financialStats, uiState.totalReceivable, uiState.totalPayable)
                }
            }

            item { Spacer(Modifier.height(spacing.sectionGap)) }

            if (uiState.trendData.isNotEmpty()) {
                item(key = "revenue_trends") {
                    StaggeredEntrance(visible = showContent, index = 3) {
                        AnalyticsSection(title = "Revenue Trends") {
                            // Year selector
                            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
                            Row(
                                Modifier.fillMaxWidth().padding(bottom = spacing.sm),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                (currentYear - 2..currentYear).forEach { year ->
                                    val isSelected = year == uiState.selectedYear
                                    Surface(
                                        onClick = { viewModel.onYearSelected(year) },
                                        shape = RoundedCornerShape(NexTheme.radius.full),
                                        color = if (isSelected) NexTheme.colors.primary.copy(alpha = 0.12f) else Color.Transparent,
                                        border = BorderStroke(1.dp, if (isSelected) NexTheme.colors.primary.copy(alpha = 0.4f) else colors.textPrimary.copy(alpha = 0.06f))
                                    ) {
                                        Text(year.toString(), Modifier.padding(horizontal = spacing.md, vertical = spacing.sm), style = MaterialTheme.typography.labelSmall, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = if (isSelected) NexTheme.colors.primary else NexTheme.colors.textSecondary)
                                    }
                                }
                            }
                            InteractiveTrendChart(
                                trendData = uiState.trendData,
                                showExpense = uiState.showExpenseTrend,
                                selectedIndex = uiState.selectedTrendIndex,
                                onToggleExpense = viewModel::toggleExpenseTrend,
                                onPointSelected = viewModel::onTrendPointSelected
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(spacing.sectionGap)) }
            }

            if (uiState.wallets.isNotEmpty()) {
                item(key = "asset_allocation") {
                    StaggeredEntrance(visible = showContent, index = 4) {
                        AnalyticsSection(title = "Asset Allocation") {
                            WalletBreakdownSection(uiState.wallets)
                        }
                    }
                }
                item { Spacer(Modifier.height(spacing.sectionGap)) }
            }

            if (uiState.categoryDistribution.isNotEmpty()) {
                item(key = "work_classification") {
                    StaggeredEntrance(visible = showContent, index = 5) {
                        AnalyticsSection(title = "Work Classification") {
                            CategoryDistributionSection(uiState.categoryDistribution)
                        }
                    }
                }
                item { Spacer(Modifier.height(spacing.sectionGap)) }
            }

            if (uiState.topClients.isNotEmpty()) {
                item(key = "top_contributors") {
                    StaggeredEntrance(visible = showContent, index = 6) {
                        AnalyticsSection(title = "Top Contributors") {
                            TopClientsSection(uiState.topClients)
                        }
                    }
                }
                item { Spacer(Modifier.height(spacing.sectionGap)) }
            }

            if (!uiState.isLoading && uiState.trendData.isEmpty() && uiState.topClients.isEmpty()) {
                item {
                    StaggeredEntrance(visible = showContent, index = 7) {
                        EmptyAnalyticsState()
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsSection(title: String, content: @Composable () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        SectionHeader(title, modifier = Modifier.padding(horizontal = spacing.xs))
        AppCard(modifier = Modifier.padding(horizontal = spacing.screenPadding)) { content() }
    }
}

@Composable
fun TimeFilterRow(selectedRange: TimeRange, onRangeSelected: (TimeRange) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    LazyRow(
        contentPadding = PaddingValues(horizontal = spacing.screenPadding, vertical = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.chipGap)
    ) {
        items(TimeRange.entries.toTypedArray()) { range ->
            val isSelected = range == selectedRange
            val label = when (range) {
                TimeRange.WEEK -> "7D"; TimeRange.MONTH -> "30D"; TimeRange.QUARTER -> "90D"
                TimeRange.YEAR -> "1Y"; TimeRange.ALL -> "ALL"
            }
            Surface(
                onClick = { onRangeSelected(range) },
                shape = RoundedCornerShape(radius.full),
                color = if (isSelected) colors.primary.copy(alpha = 0.12f) else colors.surface.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, if (isSelected) colors.primary.copy(alpha = 0.4f) else colors.textPrimary.copy(alpha = 0.08f))
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(horizontal = spacing.lg + 2.dp, vertical = spacing.sm + 2.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) colors.primary else colors.textSecondary
                )
            }
        }
    }
}

@Composable
fun AnimatedKpiGrid(stats: FinancialStats, receivable: Double, payable: Double) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    // Animated counters
    val incomeAnim by animateFloatAsState(stats.totalIncome.toFloat(), tween(800), label = "inc")
    val expenseAnim by animateFloatAsState(stats.totalExpense.toFloat(), tween(800), label = "exp")
    val savingsAnim by animateFloatAsState(stats.savingsRate * 100, tween(800), label = "sav")
    val netAnim by animateFloatAsState(stats.netProfit.toFloat(), tween(800), label = "net")
    val receivableAnim by animateFloatAsState(receivable.toFloat(), tween(800), label = "rec")
    val payableAnim by animateFloatAsState(payable.toFloat(), tween(800), label = "pay")

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.gridGap)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.gridGap)) {
            AppStatCard(
                label = "Total Income", value = incomeAnim.toDouble().formatToBDT(),
                icon = Icons.AutoMirrored.Outlined.TrendingUp, valueColor = colors.success,
                modifier = Modifier.weight(1f)
            )
            AppStatCard(
                label = "Total Expense", value = expenseAnim.toDouble().formatToBDT(),
                icon = Icons.AutoMirrored.Outlined.TrendingDown, valueColor = colors.error,
                modifier = Modifier.weight(1f)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.gridGap)) {
            AppStatCard(
                label = "Receivable", value = receivableAnim.toDouble().formatToBDT(),
                icon = Icons.AutoMirrored.Outlined.CallReceived, valueColor = colors.success,
                modifier = Modifier.weight(1f)
            )
            AppStatCard(
                label = "Payable", value = payableAnim.toDouble().formatToBDT(),
                icon = Icons.AutoMirrored.Outlined.CallMade, valueColor = colors.error,
                modifier = Modifier.weight(1f)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.gridGap)) {
            AppStatCard(
                label = "Savings Rate", value = "${savingsAnim.toInt()}%",
                icon = Icons.Outlined.Percent, valueColor = colors.primary,
                modifier = Modifier.weight(1f)
            )
            AppStatCard(
                label = "Net Profit", value = netAnim.toDouble().formatToBDT(),
                icon = Icons.Outlined.AccountBalanceWallet, valueColor = colors.accent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun InteractiveTrendChart(
    trendData: List<TrendPoint>,
    showExpense: Boolean,
    selectedIndex: Int,
    onToggleExpense: () -> Unit,
    onPointSelected: (Int) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        // Toggle row
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { if (showExpense) onToggleExpense() },
                shape = RoundedCornerShape(radius.full),
                color = if (!showExpense) colors.success.copy(alpha = 0.15f) else colors.surface.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, if (!showExpense) colors.success.copy(alpha = 0.4f) else Color.Transparent)
            ) {
                Text("Income", Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                    color = if (!showExpense) colors.success else colors.textSecondary)
            }
            Surface(
                onClick = { if (!showExpense) onToggleExpense() },
                shape = RoundedCornerShape(radius.full),
                color = if (showExpense) colors.error.copy(alpha = 0.15f) else colors.surface.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, if (showExpense) colors.error.copy(alpha = 0.4f) else Color.Transparent)
            ) {
                Text("Expense", Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                    color = if (showExpense) colors.error else colors.textSecondary)
            }
        }

        // Selected point details
        AnimatedVisibility(visible = selectedIndex in trendData.indices) {
            if (selectedIndex in trendData.indices) {
                val point = trendData[selectedIndex]
                Surface(
                    shape = RoundedCornerShape(radius.md),
                    color = colors.surface.copy(alpha = 0.6f),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(point.label, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Text(
                            (if (showExpense) point.expense else point.income).formatToBDT(),
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                            color = if (showExpense) colors.error else colors.success
                        )
                    }
                }
            }
        }

        // Chart
        val lineColor = if (showExpense) colors.error else colors.success
        val data = trendData.map { if (showExpense) it.expense.toFloat() else it.income.toFloat() }
        val maxVal = data.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        
        var animationPlayed by remember { mutableStateOf(false) }
        val animProgress by animateFloatAsState(
            targetValue = if (animationPlayed) 1f else 0f,
            animationSpec = tween(1000, easing = FastOutSlowInEasing),
            label = "chart_anim"
        )
        LaunchedEffect(trendData, showExpense) {
            animationPlayed = true
        }

        Box(modifier = Modifier.fillMaxWidth().height(180.dp).pointerInput(trendData, showExpense) {
            detectTapGestures { offset ->
                if (data.size > 1) {
                    val sp = size.width.toFloat() / (data.size - 1)
                    val idx = ((offset.x / sp) + 0.5f).toInt().coerceIn(0, data.size - 1)
                    onPointSelected(idx)
                }
            }
        }) {
            Canvas(Modifier.fillMaxSize().padding(horizontal = spacing.md, vertical = spacing.sm)) {
                if (data.size > 1) {
                    val w = size.width
                    val h = size.height
                    val sp = w / (data.size - 1)

                    val path = Path().apply {
                        data.forEachIndexed { i, v ->
                            val x = i * sp
                            val y = h - (v / maxVal * h * animProgress)
                            if (i == 0) moveTo(x, y)
                            else {
                                val prevX = (i - 1) * sp
                                val prevY = h - (data[i - 1] / maxVal * h * animProgress)
                                cubicTo((prevX + x) / 2, prevY, (prevX + x) / 2, y, x, y)
                            }
                        }
                    }

                    // Glow
                    drawPath(path, lineColor.copy(alpha = 0.15f), style = Stroke(spacing.sm.toPx(), cap = StrokeCap.Round))
                    // Line
                    drawPath(path, lineColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    // Fill
                    val fill = Path().apply { addPath(path); lineTo(w, h); lineTo(0f, h); close() }
                    drawPath(fill, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.15f), Color.Transparent)))

                    // Selected point dot
                    if (selectedIndex in data.indices) {
                        val sx = selectedIndex * sp
                        val sy = h - (data[selectedIndex] / maxVal * h * animProgress)
                        drawCircle(lineColor, 8.dp.toPx(), Offset(sx, sy))
                        drawCircle(Color.White, 4.dp.toPx(), Offset(sx, sy))
                    }
                }
            }
        }

        // X-axis labels
        if (trendData.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = spacing.md), horizontalArrangement = Arrangement.SpaceBetween) {
                if (trendData.size <= 7) {
                    trendData.forEach { point ->
                        Text(point.label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                } else {
                    // Show only first, middle and last labels for large data sets
                    Text(trendData.first().label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(trendData[trendData.size / 2].label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(trendData.last().label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
            }
        }
    }
}

@Composable
fun CategoryDistributionSection(distribution: List<CategoryAnalytics>) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    // Data visualization colors - kept as chart-specific hardcoded colors
    val pieColors = listOf(
        Color(0xFF6366F1), Color(0xFF22C55E), Color(0xFFF59E0B),
        Color(0xFFEF4444), Color(0xFF8B5CF6), Color(0xFF06B6D4)
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        // Pie chart
        if (distribution.isNotEmpty()) {
            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                val total = distribution.sumOf { it.count }.coerceAtLeast(1)
                var animProgress by remember { mutableFloatStateOf(0f) }
                val animatedProgress by animateFloatAsState(animProgress, tween(1000, easing = FastOutSlowInEasing), label = "pie")
                LaunchedEffect(distribution) { animProgress = 1f }
                Canvas(Modifier.size(140.dp)) {
                    var startAngle = -90f
                    distribution.take(6).forEachIndexed { i, cat ->
                        val sweep = (cat.count.toFloat() / total) * 360f * animatedProgress
                        drawArc(pieColors[i % pieColors.size], startAngle, sweep, useCenter = true, size = size)
                        startAngle += sweep
                    }
                }
            }
            // Legend
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                distribution.take(6).forEachIndexed { i, cat ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Box(Modifier.size(spacing.sm).clip(CircleShape).background(pieColors[i % pieColors.size]))
                        Text(cat.category, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(spacing.sm))
        }
        distribution.take(5).forEach { CategoryProgressRow(it.category, it.count, it.percentage) }
    }
}

@Composable
fun CategoryProgressRow(category: String, count: Int, progress: Float) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    val anim by animateFloatAsState(progress, tween(1000), label = "cat_prog")
    Column(verticalArrangement = Arrangement.spacedBy(spacing.chipGap), modifier = Modifier.padding(vertical = spacing.xs / 2)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(category, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, fontWeight = FontWeight.Medium)
            Text("$count entries", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }
        LinearProgressIndicator(
            progress = { anim }, modifier = Modifier.fillMaxWidth().height(spacing.sm).clip(CircleShape),
            color = colors.primary, trackColor = colors.surface.copy(alpha = 0.5f)
        )
    }
}

@Composable
fun TopClientsSection(clients: List<ClientInsight>) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.none)) {
        clients.take(5).forEachIndexed { i, insight ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.gridGap)
            ) {
                Box(
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text((i + 1).toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.primary)
                }
                Column(Modifier.weight(1f)) {
                    Text(insight.clientName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                    Text("${insight.totalWorkCount} projects", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                }
                Text(insight.totalIncome.formatToBDT(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            }
            if (i < (clients.size.coerceAtMost(5) - 1)) {
                HorizontalDivider(color = colors.divider.copy(alpha = 0.4f), thickness = 0.5.dp)
            }
        }
    }
}

@Composable
fun EmptyAnalyticsState() {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.huge, vertical = spacing.massive),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.lg)
    ) {
        Text("No data available", style = MaterialTheme.typography.titleMedium, color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
        Text("Start logging to generate insights", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
    }
}
