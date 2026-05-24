package com.nazrul.nextrack.features.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.usecase.goal.GetGoalsUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getWalletsUseCase: GetWalletsUseCase,
    private val getGoalsUseCase: GetGoalsUseCase,
    private val dueRepository: DueRepository,
    private val transactionRepository: TransactionRepository,
    private val workLogRepository: WorkLogRepository,
    private val timelineRepository: com.nazrul.nextrack.core.domain.repository.TimelineRepository,
    private val syncOrchestrator: SyncOrchestrator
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

    private val _dataReady = MutableStateFlow(false)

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

        // Mark data as ready once wallets arrive
        if (wallets.isNotEmpty() && !_dataReady.value) {
            _dataReady.value = true
        }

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
            isLoading = !_dataReady.value
        )
    }
    .debounce(150) // Wait for all flows to settle before emitting to UI
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    init {
        // Timeout: dismiss loading after 4s even if wallets haven't arrived (e.g. new user with no data)
        viewModelScope.launch {
            delay(4000)
            _dataReady.value = true
        }
        viewModelScope.launch {
            syncOrchestrator.syncDashboard()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            syncOrchestrator.forceSync(setOf("wallets", "network_entities", "work_logs", "goals", "timeline"))
            delay(300)
            _isRefreshing.value = false
        }
    }
}
