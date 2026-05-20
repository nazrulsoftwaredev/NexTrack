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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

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
    private val automationManager: AutomationManager
) : ViewModel() {

    private val _filter = MutableStateFlow(WorkFilter())
    val filter: StateFlow<WorkFilter> = _filter.asStateFlow()

    private val _refreshTrigger = MutableStateFlow(0)

    private val _clients = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val clients: StateFlow<List<NetworkEntity>> = _clients.asStateFlow()

    // Paged work logs — replaces in-memory filtering
    val pagedWorkLogs: Flow<PagingData<WorkLog>> = combine(_filter.debounce(150), _refreshTrigger) { f, _ -> f }
        .flatMapLatest { f ->
            if (!f.search.isNullOrBlank() && f.search.length >= 2) {
                Pager(PagingConfig(pageSize = 50, prefetchDistance = 10)) {
                    workLogRepository.searchWorkLogsFts(f.search)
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
                        search = f.search?.takeIf { it.isNotBlank() },
                        sortBy = f.sortBy.value
                    )
                }.flow
            }
        }.cachedIn(viewModelScope)

    // DB-level stats (no in-memory computation)
    val statusCounts: StateFlow<Map<String, Int>> = workLogRepository.getStatusCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Smart chip data
    private val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    private val todayEnd = todayStart + 86400000L

    val overdueCount: StateFlow<Int> = workLogRepository.getOverdueCount(todayStart)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val todayCount: StateFlow<Int> = workLogRepository.getTodayCount(todayStart, todayEnd)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val unpaidTotal: StateFlow<Double> = workLogRepository.getUnpaidTotal().map { it ?: 0.0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)
    val emergencyCount: StateFlow<Int> = workLogRepository.getEmergencyCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Upcoming work radar
    val upcomingWork: StateFlow<List<com.nazrul.nextrack.core.domain.model.WorkLog>> = workLogRepository.getUpcomingWorkLogs(todayStart)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<WorkStats> = combine(
        workLogRepository.getStatusCounts(),
        workLogRepository.getTotalProfit(),
        workLogRepository.getTotalCount()
    ) { counts, profit, total ->
        WorkStats(
            activeCount = counts.getOrDefault("In Progress", 0),
            completedCount = counts.getOrDefault("Completed", 0),
            pendingCount = (counts.getOrDefault("Pending", 0) + counts.getOrDefault("Confirmed", 0)),
            totalProfit = profit ?: 0.0,
            totalProjects = total
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkStats())

    // Keep categoryEarnings from existing getAllWorkLogs for now (will be moved to DB query later)
    val categoryEarnings: StateFlow<List<CategoryEarning>> = workLogRepository.getAllWorkLogs().map { logs ->
        logs.filter { it.status != "Cancelled" }
            .groupBy { it.category }
            .map { (cat, items) ->
                CategoryEarning(cat, items.sumOf { it.paidAmount }, items.sumOf { it.expense }, items.size)
            }.sortedByDescending { it.netProfit }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedStatus: StateFlow<String> = _filter.map { it.status ?: "All" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "All")

    val isLoading = MutableStateFlow(false)

    // Keep filteredWorkLogs for backward compat with other screens that may reference it
    val filteredWorkLogs: StateFlow<List<WorkLog>> = flowOf(emptyList<WorkLog>())
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            getNetworkEntitiesUseCase().collect { _clients.value = it }
        }
    }

    fun setStatusFilter(status: String) {
        _filter.update { it.copy(status = if (status == "All") null else status) }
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

    fun updateStatus(workLog: WorkLog, newStatus: String) {
        viewModelScope.launch {
            val updatedLog = workLog.copy(status = newStatus, progress = if (newStatus == "Completed") 100 else workLog.progress)
            updateWorkLogUseCase(updatedLog)
            if (newStatus == "Completed") {
                automationManager.onWorkCompleted(updatedLog)
            }
        }
    }

    fun deleteWorkLog(workLog: WorkLog) {
        viewModelScope.launch {
            workLogRepository.deleteWorkLog(workLog)
            _refreshTrigger.value++
            com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Project deleted")
        }
    }
}
