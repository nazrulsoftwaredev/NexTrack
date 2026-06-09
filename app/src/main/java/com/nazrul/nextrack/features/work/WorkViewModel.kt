package com.nazrul.nextrack.features.work

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.nazrul.nextrack.core.automation.AutomationManager
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.work.UpdateWorkLogUseCase
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import com.nazrul.nextrack.features.work.data.WorkFilter
import com.nazrul.nextrack.features.work.data.WorkSortType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class MonthOption(
    val label: String,
    val monthName: String,
    val year: Int,
    val startMillis: Long,
    val endMillis: Long
)

data class WorkStats(
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val pendingCount: Int = 0,
    val totalRevenue: Double = 0.0,
    val totalProfit: Double = 0.0,
    val totalProjects: Int = 0
)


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

        private const val STOP_TIMEOUT_MILLIS = 5000L
        private const val SEARCH_MIN_LENGTH = 2

        fun generateRecentMonths(): List<MonthOption> {
            val months = mutableListOf<MonthOption>()
            // Prepend the "All" projects filter
            months.add(
                MonthOption(
                    label = "All",
                    monthName = "All Projects",
                    year = 0,
                    startMillis = 0L,
                    endMillis = 0L
                )
            )

            val calendar = Calendar.getInstance()
            val monthFormat = SimpleDateFormat("MMM yyyy", Locale.getDefault())
            val nameFormat = SimpleDateFormat("MMMM", Locale.getDefault())
            
            val tempMonths = mutableListOf<MonthOption>()
            for (i in 0 until 6) {
                val startCal = calendar.clone() as Calendar
                startCal.set(Calendar.DAY_OF_MONTH, 1)
                startCal.set(Calendar.HOUR_OF_DAY, 0)
                startCal.set(Calendar.MINUTE, 0)
                startCal.set(Calendar.SECOND, 0)
                startCal.set(Calendar.MILLISECOND, 0)
                val start = startCal.timeInMillis
                
                val endCal = calendar.clone() as Calendar
                endCal.set(Calendar.DAY_OF_MONTH, endCal.getActualMaximum(Calendar.DAY_OF_MONTH))
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                endCal.set(Calendar.MILLISECOND, 999)
                val end = endCal.timeInMillis
                
                val label = monthFormat.format(calendar.time)
                val name = nameFormat.format(calendar.time)
                val year = calendar.get(Calendar.YEAR)
                
                tempMonths.add(MonthOption(label, name, year, start, end))
                
                calendar.add(Calendar.MONTH, -1)
            }
            // Reverse to make it go oldest -> newest (left-to-right swipe)
            months.addAll(tempMonths.reversed())
            return months
        }
    }

    private val _filter = MutableStateFlow(WorkFilter())
    val filter: StateFlow<WorkFilter> = _filter.asStateFlow()


    private val _clients = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val clients: StateFlow<List<NetworkEntity>> = _clients.asStateFlow()

    val isLoading = MutableStateFlow(false)

    // ─── Paged Data ─────────────────────────────────────────────────────────────

    val pagedWorkLogs: Flow<PagingData<WorkLog>> =
        _filter
            .debounce(150)
            .flatMapLatest { f ->

                val searchQuery = f.search

                if (
                    !searchQuery.isNullOrBlank() &&
                    searchQuery.length >= SEARCH_MIN_LENGTH
                ) {

                    workLogRepository.searchWorkLogsFts(searchQuery)

                } else {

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
                }
            }
            .cachedIn(viewModelScope)

    // ─── DB-Level Stats ─────────────────────────────────────────────────────────

    val statusCounts: StateFlow<Map<String, Int>> = workLogRepository.getStatusCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val recentMonths: List<MonthOption> = generateRecentMonths()

    private val _selectedMonth = MutableStateFlow(recentMonths.last())
    val selectedMonth: StateFlow<MonthOption> = _selectedMonth.asStateFlow()

    fun selectMonth(month: MonthOption) {
        _selectedMonth.value = month
    }

    val thisMonthProjects: StateFlow<List<WorkLog>> = _selectedMonth
        .flatMapLatest { month ->
            if (month.label == "All") {
                workLogRepository.getAllWorkLogs()
            } else {
                workLogRepository.getWorkLogsByDateRange(month.startMillis, month.endMillis)
            }
        }
        .stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList()
        )

    val monthProjectCounts: StateFlow<Map<String, Int>> = workLogRepository.getAllWorkLogs()
        .map { list ->
            val counts = mutableMapOf<String, Int>()
            val cal = Calendar.getInstance()
            val monthFormat = SimpleDateFormat("MMM yyyy", Locale.getDefault())
            
            recentMonths.forEach { month ->
                counts[month.label] = 0
            }
            
            val nonDeleted = list.filterNot { it.isDeleted }
            nonDeleted.forEach { project ->
                cal.timeInMillis = project.date
                val label = monthFormat.format(cal.time)
                if (label in counts) {
                    counts[label] = counts.getOrDefault(label, 0) + 1
                }
            }
            counts["All"] = nonDeleted.size
            counts
        }
        .stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap()
        )

    val stats: StateFlow<WorkStats> = thisMonthProjects
        .map { projects ->
            val nonDeleted = projects.filterNot { it.isDeleted }
            val active = nonDeleted.count { it.status == STATUS_IN_PROGRESS }
            val completed = nonDeleted.count { it.status == STATUS_COMPLETED }
            val pending = nonDeleted.count { it.status == STATUS_PENDING || it.status == STATUS_CONFIRMED }
            
            val profit = nonDeleted
                .filter { it.status == STATUS_COMPLETED }
                .sumOf { it.income - it.expense - it.workerCost - it.equipmentCost - it.transportCost }
                
            val revenue = nonDeleted
                .filter { it.status == STATUS_COMPLETED }
                .sumOf { it.income }

            WorkStats(
                activeCount = active,
                completedCount = completed,
                pendingCount = pending,
                totalProfit = profit,
                totalRevenue = revenue,
                totalProjects = nonDeleted.size
            )
        }
        .stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), WorkStats()
        )


    @Deprecated("Retained for backward compatibility. Use pagedWorkLogs instead.")
    val filteredWorkLogs: StateFlow<List<WorkLog>> =
        flowOf(emptyList<WorkLog>()).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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
                val now = System.currentTimeMillis()
                val updatedLog = workLog.copy(
                    status = newStatus,
                    progress = if (newStatus == STATUS_COMPLETED) 100 else workLog.progress,
                    confirmedAt = if (newStatus == "Confirmed") now else workLog.confirmedAt,
                    cancelledAt = if (newStatus == "Cancelled") now else workLog.cancelledAt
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
                com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Project deleted")
            } catch (e: Exception) {
                e.printStackTrace()
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Delete failed: ${e.message}")
            }
        }
    }
}
