package com.nazrul.nextrack.features.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.analytics.AnalyticsEngine
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import javax.inject.Inject

enum class TimeRange {
    WEEK, MONTH, QUARTER, YEAR, ALL
}

data class AnalyticsUiState(
    val isLoading: Boolean = false,
    val selectedRange: TimeRange = TimeRange.MONTH,
    val financialStats: FinancialStats = FinancialStats(),
    val incomeTrends: List<IncomePoint> = emptyList(),
    val categoryDistribution: List<CategoryAnalytics> = emptyList(),
    val topClients: List<ClientInsight> = emptyList(),
    val smartInsights: List<String> = emptyList(),
    val wallets: List<Wallet> = emptyList(),
    val isBalanceVisible: Boolean = true
)

private data class AnalyticsData(
    val stats: FinancialStats,
    val trend: List<IncomePoint>,
    val categories: List<CategoryAnalytics>,
    val clients: List<ClientInsight>,
    val insights: List<String>
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsEngine: AnalyticsEngine,
    private val walletRepository: WalletRepository
) : ViewModel() {

    private val _selectedRange = MutableStateFlow(TimeRange.MONTH)
    private val _isBalanceVisible = MutableStateFlow(true)
    
    val uiState: StateFlow<AnalyticsUiState> = combine(
        _selectedRange,
        _isBalanceVisible
    ) { range, isVisible -> 
        range to isVisible
    }.flatMapLatest { (range, isVisible) ->
        val (start, end) = getRangeTimestamps(range)
        combine(
            combine(
                analyticsEngine.getFinancialStats(start, end),
                analyticsEngine.getIncomeTrend(start, end),
                analyticsEngine.getCategoryDistribution(start, end),
                analyticsEngine.getTopClients(),
                analyticsEngine.getSmartInsights()
            ) { stats, trend, categories, clients, insights ->
                AnalyticsData(stats, trend, categories, clients, insights)
            },
            walletRepository.getAllWallets()
        ) { data, wallets ->
            AnalyticsUiState(
                selectedRange = range,
                financialStats = data.stats,
                incomeTrends = data.trend,
                categoryDistribution = data.categories,
                topClients = data.clients,
                smartInsights = data.insights,
                wallets = wallets,
                isBalanceVisible = isVisible,
                isLoading = false
            )
        }.onStart { 
            emit(AnalyticsUiState(isLoading = true, selectedRange = range, isBalanceVisible = isVisible)) 
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnalyticsUiState(isLoading = true)
    )

    fun onTimeRangeSelected(range: TimeRange) {
        _selectedRange.value = range
    }

    fun toggleBalanceVisibility() {
        _isBalanceVisible.value = !_isBalanceVisible.value
    }

    private fun getRangeTimestamps(range: TimeRange): Pair<Long, Long> {
        val cal = java.util.Calendar.getInstance()
        val end = cal.timeInMillis
        when (range) {
            TimeRange.WEEK -> cal.add(java.util.Calendar.DAY_OF_YEAR, -7)
            TimeRange.MONTH -> cal.add(java.util.Calendar.MONTH, -1)
            TimeRange.QUARTER -> cal.add(java.util.Calendar.MONTH, -3)
            TimeRange.YEAR -> cal.add(java.util.Calendar.YEAR, -1)
            TimeRange.ALL -> return Pair(0L, end)
        }
        return Pair(cal.timeInMillis, end)
    }
}
