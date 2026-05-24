package com.nazrul.nextrack.features.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.analytics.AnalyticsEngine
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import com.nazrul.nextrack.features.analytics.state.AnalyticsUiState
import com.nazrul.nextrack.features.analytics.state.TimeRange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsEngine: AnalyticsEngine,
    private val walletRepository: WalletRepository,
    private val networkRepository: com.nazrul.nextrack.core.domain.repository.NetworkRepository,
    private val syncOrchestrator: SyncOrchestrator
) : ViewModel() {

    private val _selectedRange = MutableStateFlow(TimeRange.MONTH)
    private val _isBalanceVisible = MutableStateFlow(true)
    private val _showExpenseTrend = MutableStateFlow(false)
    private val _selectedTrendIndex = MutableStateFlow(-1)

    init {
        viewModelScope.launch { syncOrchestrator.syncAnalytics() }
    }

    val uiState: StateFlow<AnalyticsUiState> = _selectedRange
        .flatMapLatest { range ->
            val (start, end) = getRangeTimestamps(range)
            combine(
                analyticsEngine.getFinancialStats(start, end),
                analyticsEngine.getIncomeTrend(start, end),
                analyticsEngine.getTrendData(start, end),
                analyticsEngine.getCategoryDistribution(start, end),
                analyticsEngine.getTopClients()
            ) { stats, _, trendData, categories, clients ->
                AnalyticsUiState(
                    selectedRange = range,
                    financialStats = stats,
                    trendData = trendData,
                    categoryDistribution = categories,
                    topClients = clients
                )
            }
        }
        .combine(walletRepository.getAllWallets()) { state, wallets -> state.copy(wallets = wallets) }
        .combine(networkRepository.getTotalReceivable()) { state, rec -> state.copy(totalReceivable = rec) }
        .combine(networkRepository.getTotalPayable()) { state, pay -> state.copy(totalPayable = pay) }
        .combine(_isBalanceVisible) { state, vis -> state.copy(isBalanceVisible = vis) }
        .combine(_showExpenseTrend) { state, show -> state.copy(showExpenseTrend = show) }
        .combine(_selectedTrendIndex) { state, idx -> state.copy(selectedTrendIndex = idx) }
        .catch { e -> emit(AnalyticsUiState(error = e.message ?: "Unknown error")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsUiState(isLoading = true))

    fun onTimeRangeSelected(range: TimeRange) {
        _selectedRange.value = range
        _selectedTrendIndex.value = -1
    }

    fun toggleBalanceVisibility() { _isBalanceVisible.value = !_isBalanceVisible.value }

    fun toggleExpenseTrend() {
        _showExpenseTrend.value = !_showExpenseTrend.value
        _selectedTrendIndex.value = -1
    }

    fun onTrendPointSelected(index: Int) {
        _selectedTrendIndex.value = if (_selectedTrendIndex.value == index) -1 else index
    }

    private fun getRangeTimestamps(range: TimeRange): Pair<Long, Long> {
        val cal = java.util.Calendar.getInstance()
        val end = cal.timeInMillis
        when (range) {
            TimeRange.WEEK -> cal.add(java.util.Calendar.DAY_OF_YEAR, -7)
            TimeRange.MONTH -> cal.add(java.util.Calendar.MONTH, -1)
            TimeRange.QUARTER -> cal.add(java.util.Calendar.MONTH, -3)
            TimeRange.YEAR -> cal.add(java.util.Calendar.YEAR, -1)
        }
        return Pair(cal.timeInMillis, end)
    }
}
