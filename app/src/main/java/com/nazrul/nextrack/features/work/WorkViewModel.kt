package com.nazrul.nextrack.features.work

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.nazrul.nextrack.core.automation.AutomationManager
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.work.UpdateWorkLogUseCase
import com.nazrul.nextrack.features.work.data.WorkFilter
import com.nazrul.nextrack.features.work.data.WorkSortType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import kotlinx.coroutines.launch

data class WorkStats(
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val pendingCount: Int = 0,
    val totalRevenue: Double = 0.0,
    val totalProfit: Double = 0.0,
    val totalProjects: Int = 0
)

data class CategoryEarning(
    val category: String,
    val totalIncome: Double,
    val totalExpense: Double,
    val projectCount: Int
) {
    val netProfit: Double get() = totalIncome - totalExpense
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class WorkViewModel @Inject constructor(
    private val workLogRepository: WorkLogRepository,
    private val updateWorkLogUseCase: UpdateWorkLogUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val automationManager: AutomationManager,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    companion object {
        private const val STATUS_ALL = "All"
        private const val STATUS_PENDING = "Pending"
        private const val STATUS_CONFIRMED = "Confirmed"
        private const val STATUS_IN_PROGRESS = "In Progress"
        private const val STATUS_COMPLETED = "Completed"
        private const val STATUS_CANCELLED = "Cancelled"

        private const val STOP_TIMEOUT_MILLIS = 5000L
        private const val SEARCH_MIN_LENGTH = 2
    }

    private val _filter = MutableStateFlow(WorkFilter())
    val filter: StateFlow<WorkFilter> = _filter.asStateFlow()

    private val _refreshTrigger = MutableStateFlow(0)

    private val _clients = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val clients: StateFlow<List<NetworkEntity>> = _clients.asStateFlow()

    val isLoading = MutableStateFlow(false)

    // ─── Paged Data ─────────────────────────────────────────────────────────────

    val pagedWorkLogs: Flow<PagingData<WorkLog>> = combine(
        _filter.debounce(150),
        _refreshTrigger
    ) { f, _ -> f }
        .flatMapLatest { f ->
            val searchQuery = f.search
            if (!searchQuery.isNullOrBlank() && searchQuery.length >= SEARCH_MIN_LENGTH) {
                Pager(PagingConfig(pageSize = 50, prefetchDistance = 10)) {
                    workLogRepository.searchWorkLogsFts(searchQuery)
                }.flow
            } else {
                Pager(PagingConfig(pageSize = 50, prefetchDistance = 10)) {
                    workLogRepository.getWorkLogsFilteredPaged(
                        status = f.status,
                        category = f.category,
                        clientId = f.clientId,
                        fromDate = f.fromDate,
                        toDate = f.toDate,
                        minIncome = f.minIncome,
                        maxIncome = f.maxIncome,
                        search = searchQuery?.takeIf { it.isNotBlank() },
                        sortBy = f.sortBy.value
                    )
                }.flow
            }
        }.cachedIn(viewModelScope)

    // ─── DB-Level Stats ─────────────────────────────────────────────────────────

    val statusCounts: StateFlow<Map<String, Int>> = workLogRepository.getStatusCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    // Date references for smart chips
    private val todayStart: Long
        get() = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private val todayEnd: Long
        get() = todayStart + TimeUnit.DAYS.toMillis(1)

    private val monthStart: Long
        get() = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private val monthEnd: Long
        get() = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

    val thisMonthProjects: StateFlow<List<WorkLog>> = workLogRepository.getWorkLogsByDateRange(monthStart, monthEnd)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val overdueCount: StateFlow<Int> = workLogRepository.getOverdueCount(todayStart)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    val todayCount: StateFlow<Int> = workLogRepository.getTodayCount(todayStart, todayEnd)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    val unpaidTotal: StateFlow<Double> = workLogRepository.getUnpaidTotal()
        .map { it ?: 0.0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0.0)

    val emergencyCount: StateFlow<Int> = workLogRepository.getEmergencyCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    val upcomingWork: StateFlow<List<WorkLog>> = workLogRepository.getUpcomingWorkLogs(todayStart)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val stats: StateFlow<WorkStats> = combine(
        workLogRepository.getStatusCounts(),
        workLogRepository.getTotalProfit(),
        workLogRepository.getTotalCount()
    ) { counts, profit, total ->
        WorkStats(
            activeCount = counts.getOrDefault(STATUS_IN_PROGRESS, 0),
            completedCount = counts.getOrDefault(STATUS_COMPLETED, 0),
            pendingCount = (counts.getOrDefault(STATUS_PENDING, 0) + counts.getOrDefault(STATUS_CONFIRMED, 0)),
            totalProfit = profit ?: 0.0,
            totalProjects = total
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), WorkStats())

    // TODO: Move grouping logic to DB query.
    // Computed on Default dispatcher to prevent Main thread blocking with large datasets.
    val categoryEarnings: StateFlow<List<CategoryEarning>> = workLogRepository.getAllWorkLogs()
        .map { logs ->
            logs.filter { it.status != STATUS_CANCELLED }
                .groupBy { it.category }
                .map { (cat, items) ->
                    CategoryEarning(
                        category = cat,
                        totalIncome = items.sumOf { it.paidAmount },
                        totalExpense = items.sumOf { it.expense },
                        projectCount = items.size
                    )
                }
                .sortedByDescending { it.netProfit }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val selectedStatus: StateFlow<String> = _filter
        .map { it.status ?: STATUS_ALL }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), STATUS_ALL)

    @Deprecated("Retained for backward compatibility. Use pagedWorkLogs instead.")
    val filteredWorkLogs: StateFlow<List<WorkLog>> = flowOf(emptyList<WorkLog>())
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch { syncOrchestrator.syncWork() }
        loadClients()
    }

    private fun loadClients() {
        viewModelScope.launch {
            try {
                getNetworkEntitiesUseCase().collect { _clients.value = it }
            } catch (e: Exception) {
                // Log exception in production (e.g., Timber, Crashlytics)
                e.printStackTrace()
            }
        }
    }

    // ─── Filter Actions ─────────────────────────────────────────────────────────

    fun applyFilter(newFilter: WorkFilter) {
        _filter.value = newFilter
    }

    fun setStatusFilter(status: String) {
        _filter.update { it.copy(status = if (status == STATUS_ALL) null else status) }
    }

    fun setSearch(query: String) {
        _filter.update { it.copy(search = query) }
    }

    fun setSort(sort: WorkSortType) {
        _filter.update { it.copy(sortBy = sort) }
    }

    fun setDateRange(from: Long?, to: Long?) {
        _filter.update { it.copy(fromDate = from, toDate = to) }
    }

    fun setCategory(category: String?) {
        _filter.update { it.copy(category = category) }
    }

    fun setClient(clientId: Long?) {
        _filter.update { it.copy(clientId = clientId) }
    }

    fun setIncomeRange(min: Double?, max: Double?) {
        _filter.update { it.copy(minIncome = min, maxIncome = max) }
    }

    fun clearFilters() {
        _filter.value = WorkFilter()
    }

    // ─── Data Mutations ─────────────────────────────────────────────────────────

    fun updateStatus(workLog: WorkLog, newStatus: String) {
        viewModelScope.launch {
            try {
                val updatedLog = workLog.copy(
                    status = newStatus,
                    progress = if (newStatus == STATUS_COMPLETED) 100 else workLog.progress
                )

                updateWorkLogUseCase(updatedLog)

                if (newStatus == STATUS_COMPLETED) {
                    automationManager.onWorkCompleted(updatedLog)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // Consider adding UI feedback here, e.g. ToastChannel.error("Failed to update status")
            }
        }
    }

    fun deleteWorkLog(workLog: WorkLog) {
        viewModelScope.launch {
            try {
                workLogRepository.deleteWorkLog(workLog)
                _refreshTrigger.value++
                com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Project deleted")
            } catch (e: Exception) {
                e.printStackTrace()
                // Consider adding UI feedback here
            }
        }
    }
}
