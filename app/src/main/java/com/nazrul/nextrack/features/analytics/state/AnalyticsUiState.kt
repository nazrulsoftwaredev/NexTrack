package com.nazrul.nextrack.features.analytics.state

import androidx.compose.runtime.Stable
import com.nazrul.nextrack.core.domain.model.*

enum class TimeRange(val label: String) {
    WEEK("7D"), MONTH("30D"), QUARTER("90D"), YEAR("12M")
}

@Stable
data class AnalyticsUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedRange: TimeRange = TimeRange.MONTH,
    val financialStats: FinancialStats = FinancialStats(),
    val trendData: List<TrendPoint> = emptyList(),
    val categoryDistribution: List<CategoryAnalytics> = emptyList(),
    val topClients: List<ClientInsight> = emptyList(),
    val wallets: List<Wallet> = emptyList(),
    val totalReceivable: Double = 0.0,
    val totalPayable: Double = 0.0,
    val isBalanceVisible: Boolean = true,
    val showExpenseTrend: Boolean = false,
    val selectedTrendIndex: Int = -1
)
