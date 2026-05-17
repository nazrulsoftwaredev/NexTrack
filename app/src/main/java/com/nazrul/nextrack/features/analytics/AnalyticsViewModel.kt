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
    val selectedYear: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
    val financialStats: FinancialStats = FinancialStats(),
    val incomeTrends: List<IncomePoint> = emptyList(),
    val trendData: List<TrendPoint> = emptyList(),
    val categoryDistribution: List<CategoryAnalytics> = emptyList(),
    val topClients: List<ClientInsight> = emptyList(),
    val wallets: List<Wallet> = emptyList(),
    val isBalanceVisible: Boolean = true,
    val showExpenseTrend: Boolean = false,
    val selectedTrendIndex: Int = -1
)

private data class AnalyticsData(
    val stats: FinancialStats,
    val trend: List<IncomePoint>,
    val trendData: List<TrendPoint>,
    val categories: List<CategoryAnalytics>,
    val clients: List<ClientInsight>
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsEngine: AnalyticsEngine,
    private val walletRepository: WalletRepository
) : ViewModel() {

    private val _selectedRange = MutableStateFlow(TimeRange.MONTH)
    private val _isBalanceVisible = MutableStateFlow(true)
    private val _showExpenseTrend = MutableStateFlow(false)
    private val _selectedTrendIndex = MutableStateFlow(-1)
    private val _selectedYear = MutableStateFlow(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR))

    val uiState: StateFlow<AnalyticsUiState> = combine(
        _selectedRange.flatMapLatest { range ->
            val (start, end) = getRangeTimestamps(range)
            combine(
                analyticsEngine.getFinancialStats(start, end),
                analyticsEngine.getIncomeTrend(start, end),
                analyticsEngine.getTrendData(start, end),
                analyticsEngine.getCategoryDistribution(start, end),
                analyticsEngine.getTopClients()
            ) { stats, trend, trendData, categories, clients ->
                AnalyticsData(stats, trend, trendData, categories, clients)
            }.combine(walletRepository.getAllWallets()) { data, wallets ->
                data to wallets
            }
        },
        _selectedRange,
        _isBalanceVisible,
        _showExpenseTrend,
        _selectedTrendIndex,
        _selectedYear
    ) { args ->
        val dataWithWallets = args[0] as Pair<*, *>
        val range = args[1] as TimeRange
        val isVisible = args[2] as Boolean
        val showExpense = args[3] as Boolean
        val trendIdx = args[4] as Int
        val year = args[5] as Int
        val (data, wallets) = dataWithWallets as Pair<AnalyticsData, List<Wallet>>
        AnalyticsUiState(
            selectedRange = range,
            selectedYear = year,
            financialStats = data.stats,
            incomeTrends = data.trend,
            trendData = data.trendData,
            categoryDistribution = data.categories,
            topClients = data.clients,
            wallets = wallets,
            isBalanceVisible = isVisible,
            showExpenseTrend = showExpense,
            selectedTrendIndex = trendIdx,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnalyticsUiState(isLoading = true)
    )

    fun onTimeRangeSelected(range: TimeRange) {
        _selectedRange.value = range
        _selectedTrendIndex.value = -1
    }

    fun toggleBalanceVisibility() {
        _isBalanceVisible.value = !_isBalanceVisible.value
    }

    fun toggleExpenseTrend() {
        _showExpenseTrend.value = !_showExpenseTrend.value
        _selectedTrendIndex.value = -1
    }

    fun onTrendPointSelected(index: Int) {
        _selectedTrendIndex.value = if (_selectedTrendIndex.value == index) -1 else index
    }

    fun onYearSelected(year: Int) {
        _selectedYear.value = year
        _selectedRange.value = TimeRange.YEAR
        _selectedTrendIndex.value = -1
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
