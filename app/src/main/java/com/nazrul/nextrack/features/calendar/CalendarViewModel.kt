package com.nazrul.nextrack.features.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.work.AddWorkLogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import kotlinx.coroutines.launch

data class SummaryStats(
    val totalEarnings: Double = 0.0,
    val completedTasks: Int = 0,
    val pendingPaymentTasks: Int = 0,
    val inProgressTasks: Int = 0,
    val confirmedTasks: Int = 0,
    val pendingTasks: Int = 0,
    val cancelledTasks: Int = 0,
    val otherTasks: Int = 0,
    val totalTasks: Int = 0,
    val focusScore: Int = 0
)

data class CalendarUiState(
    val workLogsByDate: Map<String, List<WorkLog>> = emptyMap(),
    val selectedDate: Calendar = Calendar.getInstance(),
    val networkEntities: List<NetworkEntity> = emptyList(),
    val isMonthExpanded: Boolean = true,
    val isLoading: Boolean = false,
    val dailyStats: SummaryStats = SummaryStats(),
    val monthlyStats: SummaryStats = SummaryStats(),
    val productivityScore: Int = 0,
    val streakCount: Int = 0
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val workLogRepository: WorkLogRepository,
    private val addWorkLogUseCase: AddWorkLogUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private val _visibleMonth = MutableStateFlow(Calendar.getInstance())

    init {
        viewModelScope.launch { syncOrchestrator.syncCalendar() }
        loadNetworkEntities()
        observeWorkLogs()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeWorkLogs() {
        viewModelScope.launch {
            _visibleMonth.flatMapLatest { month ->
                val (start, end) = getMonthRange(month)
                workLogRepository.getWorkLogsByDateRange(start, end)
            }.collect { logs ->
                val grouped = logs.groupBy { log ->
                    val cal = Calendar.getInstance().apply { timeInMillis = log.date }
                    "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}-${cal.get(Calendar.DAY_OF_MONTH)}"
                }
                _uiState.value = _uiState.value.copy(workLogsByDate = grouped, isLoading = false)
                updateStats(_uiState.value.selectedDate)
            }
        }
    }

    private fun loadNetworkEntities() {
        viewModelScope.launch {
            getNetworkEntitiesUseCase().collect { entities ->
                _uiState.value = _uiState.value.copy(networkEntities = entities)
            }
        }
    }

    fun onDateSelected(date: Calendar) {
        _uiState.value = _uiState.value.copy(selectedDate = date)
        updateVisibleMonth(date)
        updateStats(date)
    }

    private fun updateVisibleMonth(date: Calendar) {
        val current = _visibleMonth.value
        if (current.get(Calendar.YEAR) != date.get(Calendar.YEAR) || current.get(Calendar.MONTH) != date.get(Calendar.MONTH)) {
            _visibleMonth.value = (date.clone() as Calendar)
        }
    }

    private fun updateStats(date: Calendar) {
        val selectedKey = "${date.get(Calendar.YEAR)}-${date.get(Calendar.MONTH)}-${date.get(Calendar.DAY_OF_MONTH)}"
        val dailyLogs = _uiState.value.workLogsByDate[selectedKey] ?: emptyList()

        val dailyStats = SummaryStats(
            totalEarnings = dailyLogs.filter { it.status == "Completed" }.sumOf { it.income },
            completedTasks = dailyLogs.count { it.status == "Completed" && it.remainingPayment <= 0 },
            pendingPaymentTasks = dailyLogs.count { it.status == "Completed" && it.remainingPayment > 0 },
            inProgressTasks = dailyLogs.count { it.status == "In Progress" || it.status == "Ongoing" },
            confirmedTasks = dailyLogs.count { it.status == "Confirmed" },
            pendingTasks = dailyLogs.count { it.status == "Pending" || it.status == "Scheduled" },
            cancelledTasks = dailyLogs.count { it.status == "Cancelled" },
            otherTasks = dailyLogs.count { 
                it.status != "Completed" && 
                it.status != "In Progress" && 
                it.status != "Ongoing" && 
                it.status != "Confirmed" && 
                it.status != "Pending" && 
                it.status != "Scheduled" && 
                it.status != "Cancelled"
            },
            totalTasks = dailyLogs.size,
            focusScore = if (dailyLogs.isNotEmpty()) (dailyLogs.count { it.status == "Completed" } * 100 / dailyLogs.size) else 0
        )

        val allLogs = _uiState.value.workLogsByDate.values.flatten()
        val monthlyStats = SummaryStats(
            totalEarnings = allLogs.filter { it.status == "Completed" }.sumOf { it.income },
            completedTasks = allLogs.count { it.status == "Completed" && it.remainingPayment <= 0 },
            pendingPaymentTasks = allLogs.count { it.status == "Completed" && it.remainingPayment > 0 },
            inProgressTasks = allLogs.count { it.status == "In Progress" || it.status == "Ongoing" },
            confirmedTasks = allLogs.count { it.status == "Confirmed" },
            pendingTasks = allLogs.count { it.status == "Pending" || it.status == "Scheduled" },
            cancelledTasks = allLogs.count { it.status == "Cancelled" },
            otherTasks = allLogs.count { 
                allLogs.isNotEmpty() &&
                it.status != "Completed" && 
                it.status != "In Progress" && 
                it.status != "Ongoing" && 
                it.status != "Confirmed" && 
                it.status != "Pending" && 
                it.status != "Scheduled" && 
                it.status != "Cancelled"
            },
            totalTasks = allLogs.size,
            focusScore = if (allLogs.isNotEmpty()) (allLogs.count { it.status == "Completed" } * 100 / allLogs.size) else 0
        )

        _uiState.value = _uiState.value.copy(dailyStats = dailyStats, monthlyStats = monthlyStats)
    }

    fun toggleMonthExpansion() {
        _uiState.value = _uiState.value.copy(isMonthExpanded = !_uiState.value.isMonthExpanded)
    }

    fun navigateWeek(delta: Int) {
        val newDate = (_uiState.value.selectedDate.clone() as Calendar).apply { add(Calendar.WEEK_OF_YEAR, delta) }
        onDateSelected(newDate)
    }

    fun navigateMonth(delta: Int) {
        val newDate = (_uiState.value.selectedDate.clone() as Calendar).apply { add(Calendar.MONTH, delta) }
        onDateSelected(newDate)
    }

    fun goToToday() {
        onDateSelected(Calendar.getInstance())
    }

    fun addWorkLog(networkEntityId: Long, title: String, category: String, description: String, status: String, date: Long, location: String) {
        viewModelScope.launch {
            addWorkLogUseCase(WorkLog(networkEntityId = networkEntityId, title = title, category = category, description = description, date = date, status = status, location = location))
        }
    }

    private fun getMonthRange(month: Calendar): Pair<Long, Long> {
        val start = (month.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = (month.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        return start to end
    }
}
