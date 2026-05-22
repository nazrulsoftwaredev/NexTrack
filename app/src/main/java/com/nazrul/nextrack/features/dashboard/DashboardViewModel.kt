package com.nazrul.nextrack.features.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.usecase.goal.GetGoalsUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getWalletsUseCase: GetWalletsUseCase,
    private val getGoalsUseCase: GetGoalsUseCase,
    private val dueRepository: DueRepository,
    private val transactionRepository: TransactionRepository,
    private val workLogRepository: WorkLogRepository,
    private val timelineRepository: com.nazrul.nextrack.core.domain.repository.TimelineRepository
) : ViewModel() {

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val startOfMonth = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    private val endOfMonth = Calendar.getInstance().apply {
        timeInMillis = startOfMonth; add(Calendar.MONTH, 1)
    }.timeInMillis
    private val startOfToday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    private val endOfWeek = Calendar.getInstance().apply {
        timeInMillis = startOfToday; add(Calendar.DAY_OF_YEAR, 7)
    }.timeInMillis

    val uiState: StateFlow<DashboardUiState> = combine(
        getWalletsUseCase(),
        transactionRepository.getRecentTransactions(5),
        workLogRepository.getWorkLogsByDateRange(startOfToday, endOfWeek),
        getGoalsUseCase().map { goals -> goals.filter { !it.isCompleted }.take(3) },
        dueRepository.getPendingReceivableTotal(),
        dueRepository.getPendingPayableTotal(),
        transactionRepository.getDashboardSummary(startOfMonth, endOfMonth),
        timelineRepository.getAllTimelineEntries().map { it.take(5) }
    ) { array ->
        @Suppress("UNCHECKED_CAST")
        val wallets = array[0] as List<Wallet>
        @Suppress("UNCHECKED_CAST")
        val recentTransactions = array[1] as List<Transaction>
        @Suppress("UNCHECKED_CAST")
        val weeklyWorkLogs = array[2] as List<WorkLog>
        @Suppress("UNCHECKED_CAST")
        val activeGoals = array[3] as List<Goal>
        val pendingReceivables = array[4] as Double
        val pendingPayables = array[5] as Double
        val monthlySummary = array[6] as DashboardSummary
        @Suppress("UNCHECKED_CAST")
        val recentTimeline = array[7] as List<TimelineEntry>

        DashboardUiState(
            totalBalance = wallets.filter { it.type == "Physical" || it.type == "Mobile Banking" }.sumOf { it.balance },
            pendingReceivables = pendingReceivables,
            pendingPayables = pendingPayables,
            monthlyIncome = monthlySummary.income,
            monthlyExpense = monthlySummary.expense,
            todayWorkCount = weeklyWorkLogs.count { it.status == "Scheduled" || it.status == "Ongoing" },
            recentTransactions = recentTransactions,
            recentTimeline = recentTimeline,
            upcomingWork = weeklyWorkLogs.filter { it.status == "Scheduled" }.take(3),
            weeklyWorkLogs = weeklyWorkLogs,
            wallets = wallets,
            activeGoals = activeGoals,
            networkEntities = emptyList(),
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DashboardUiState())

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            delay(300)
            _isRefreshing.value = false
        }
    }
}
