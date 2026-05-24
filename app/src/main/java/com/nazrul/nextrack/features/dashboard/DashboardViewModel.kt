package com.nazrul.nextrack.features.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.repository.TimelineRepository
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
    private val timelineRepository: TimelineRepository,
    private val syncOrchestrator: SyncOrchestrator
) : ViewModel() {

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isLoadingTimeoutExceeded = MutableStateFlow(false)

    // Cached epoch timestamps calculated once on initialization
    private val timeWindow = CalendarSegments.create()

    init {
        // Safe fallback mechanism: forces loading state degradation after 4 seconds
        viewModelScope.launch {
            delay(LOADING_TIMEOUT_MS)
            _isLoadingTimeoutExceeded.value = true
        }

        // Initial silent network sync execution
        viewModelScope.launch {
            runCatching { syncOrchestrator.syncDashboard() }
        }
    }

    // Explicit downstream transformation layout maintaining static type safety
    val uiState: StateFlow<DashboardUiState> = combine(
        combine(
            getWalletsUseCase(),
            transactionRepository.getRecentTransactions(MAX_RECENT_TRANSACTIONS),
            workLogRepository.getWorkLogsByDateRange(timeWindow.startOfToday, timeWindow.endOfWeek),
            getGoalsUseCase()
        ) { wallets, transactions, workLogs, goals ->
            IntermediateDataPackA(wallets, transactions, workLogs, goals)
        },
        combine(
            dueRepository.getPendingReceivableTotal(),
            dueRepository.getPendingPayableTotal(),
            transactionRepository.getDashboardSummary(timeWindow.startOfMonth, timeWindow.endOfMonth),
            timelineRepository.getRecentTimelineEntries(MAX_TIMELINE_ENTRIES)
        ) { receivables, payables, summary, timeline ->
            IntermediateDataPackB(receivables, payables, summary, timeline)
        },
        _isLoadingTimeoutExceeded
    ) { packA, packB, timeoutExceeded ->

        val wallets = packA.wallets
        val activeGoals = packA.goals.filter { !it.isCompleted }.take(MAX_ACTIVE_GOALS)
        val weeklyWorkLogs = packA.workLogs

        // Logic constraint: Is data physically ready or did our loading timeout expire?
        val dataIsReady = wallets.isNotEmpty() || timeoutExceeded

        DashboardUiState(
            totalBalance = wallets
                .filter { it.type == WALLET_TYPE_PHYSICAL || it.type == WALLET_TYPE_MOBILE }
                .sumOf { it.balance },
            pendingReceivables = packB.receivables,
            pendingPayables = packB.payables,
            monthlyIncome = packB.summary.income,
            monthlyExpense = packB.summary.expense,
            todayWorkCount = weeklyWorkLogs.count { it.status == STATUS_SCHEDULED || it.status == STATUS_ONGOING },
            recentTransactions = packA.transactions,
            recentTimeline = packB.timeline,
            upcomingWork = weeklyWorkLogs.filter { it.status == STATUS_SCHEDULED }.take(MAX_UPCOMING_WORKS),
            weeklyWorkLogs = weeklyWorkLogs,
            wallets = wallets,
            activeGoals = activeGoals,
            networkEntities = emptyList(),
            isLoading = !dataIsReady
        )
    }
        .debounce(DEBOUNCE_THRESHOLD_MS) // Eliminates intermediate cascade emissions during active db sync ops
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DashboardUiState()
        )

    fun refresh() {
        if (_isRefreshing.value) return // Guard clause preventing concurrent duplicate sync jobs

        viewModelScope.launch {
            _isRefreshing.value = true
            runCatching {
                syncOrchestrator.forceSync(
                    setOf("wallets", "network_entities", "work_logs", "goals", "timeline")
                )
                // Small explicit cushion window guaranteeing visual feedback continuity
                delay(REFRESH_VISUAL_CUSHION_MS)
            }
            _isRefreshing.value = false
        }
    }

    // Local immutable data structures encapsulating pipeline blocks cleanly
    private data class IntermediateDataPackA(
        val wallets: List<Wallet>,
        val transactions: List<Transaction>,
        val workLogs: List<WorkLog>,
        val goals: List<Goal>
    )

    private data class IntermediateDataPackB(
        val receivables: Double,
        val payables: Double,
        val summary: DashboardSummary,
        val timeline: List<TimelineEntry>
    )

    private data class CalendarSegments(
        val startOfMonth: Long,
        val endOfMonth: Long,
        val startOfToday: Long,
        val endOfWeek: Long
    ) {
        companion object {
            fun create(): CalendarSegments {
                val today = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                val startOfTodayTimestamp = today.timeInMillis

                val month = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                val startOfMonthTimestamp = month.timeInMillis

                val endOfMonthTimestamp = Calendar.getInstance().apply {
                    timeInMillis = startOfMonthTimestamp
                    add(Calendar.MONTH, 1)
                }.timeInMillis

                val endOfWeekTimestamp = Calendar.getInstance().apply {
                    timeInMillis = startOfTodayTimestamp
                    add(Calendar.DAY_OF_YEAR, 7)
                }.timeInMillis

                return CalendarSegments(
                    startOfMonth = startOfMonthTimestamp,
                    endOfMonth = endOfMonthTimestamp,
                    startOfToday = startOfTodayTimestamp,
                    endOfWeek = endOfWeekTimestamp
                )
            }
        }
    }

    companion object {
        private const val MAX_RECENT_TRANSACTIONS = 5
        private const val MAX_TIMELINE_ENTRIES = 5
        private const val MAX_ACTIVE_GOALS = 3
        private const val MAX_UPCOMING_WORKS = 3

        private const val WALLET_TYPE_PHYSICAL = "Physical"
        private const val WALLET_TYPE_MOBILE = "Mobile Banking"

        private const val STATUS_SCHEDULED = "Scheduled"
        private const val STATUS_ONGOING = "Ongoing"

        private const val DEBOUNCE_THRESHOLD_MS = 150L
        private const val STOP_TIMEOUT_MS = 5000L
        private const val LOADING_TIMEOUT_MS = 4000L
        private const val REFRESH_VISUAL_CUSHION_MS = 300L
    }
}