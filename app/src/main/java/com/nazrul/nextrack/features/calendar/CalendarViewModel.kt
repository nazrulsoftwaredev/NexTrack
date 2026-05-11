package com.nazrul.nextrack.features.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.work.AddWorkLogUseCase
import com.nazrul.nextrack.core.domain.usecase.work.GetWorkLogsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

data class SummaryStats(
    val totalEarnings: Double = 0.0,
    val completedTasks: Int = 0,
    val totalTasks: Int = 0,
    val focusScore: Int = 0
)

data class CalendarUiState(
    val workLogsByDate: Map<String, List<WorkLog>> = emptyMap(),
    val selectedDate: Calendar = Calendar.getInstance(),
    val networkEntities: List<NetworkEntity> = emptyList(),
    val isMonthExpanded: Boolean = true, // Default to true
    val isLoading: Boolean = false,
    val dailyStats: SummaryStats = SummaryStats(),
    val monthlyStats: SummaryStats = SummaryStats(),
    val productivityScore: Int = 0,
    val streakCount: Int = 0
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val getWorkLogsUseCase: GetWorkLogsUseCase,
    private val addWorkLogUseCase: AddWorkLogUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            getWorkLogsUseCase().collect { logs ->
                val grouped = logs.groupBy { log ->
                    val cal = Calendar.getInstance().apply { timeInMillis = log.date }
                    "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}-${cal.get(Calendar.DAY_OF_MONTH)}"
                }
                _uiState.value = _uiState.value.copy(workLogsByDate = grouped, isLoading = false)
                updateStats(_uiState.value.selectedDate)
            }
        }
        viewModelScope.launch {
            getNetworkEntitiesUseCase().collect { entities ->
                _uiState.value = _uiState.value.copy(networkEntities = entities)
            }
        }
    }

    fun onDateSelected(date: Calendar) {
        _uiState.value = _uiState.value.copy(selectedDate = date)
        updateStats(date)
    }

    private fun updateStats(date: Calendar) {
        val selectedKey = "${date.get(Calendar.YEAR)}-${date.get(Calendar.MONTH)}-${date.get(Calendar.DAY_OF_MONTH)}"
        val dailyLogs = _uiState.value.workLogsByDate[selectedKey] ?: emptyList()
        
        val dailyStats = SummaryStats(
            totalEarnings = dailyLogs.filter { it.status == "Completed" }.sumOf { it.income },
            completedTasks = dailyLogs.count { it.status == "Completed" },
            totalTasks = dailyLogs.size,
            focusScore = if (dailyLogs.isNotEmpty()) (dailyLogs.count { it.status == "Completed" } * 100 / dailyLogs.size) else 0
        )

        val monthCalendar = (date.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        
        var monthlyEarnings = 0.0
        var monthlyCompleted = 0
        var monthlyTotal = 0
        
        val tempCal = monthCalendar.clone() as Calendar
        for (i in 1..daysInMonth) {
            val key = "${tempCal.get(Calendar.YEAR)}-${tempCal.get(Calendar.MONTH)}-${tempCal.get(Calendar.DAY_OF_MONTH)}"
            val logs = _uiState.value.workLogsByDate[key] ?: emptyList()
            monthlyEarnings += logs.filter { it.status == "Completed" }.sumOf { it.income }
            monthlyCompleted += logs.count { it.status == "Completed" }
            monthlyTotal += logs.size
            tempCal.add(Calendar.DAY_OF_YEAR, 1)
        }
        
        val monthlyStats = SummaryStats(
            totalEarnings = monthlyEarnings,
            completedTasks = monthlyCompleted,
            totalTasks = monthlyTotal,
            focusScore = if (monthlyTotal > 0) (monthlyCompleted * 100 / monthlyTotal) else 0
        )
        
        _uiState.value = _uiState.value.copy(
            dailyStats = dailyStats,
            monthlyStats = monthlyStats
        )
    }

    fun toggleMonthExpansion() {
        _uiState.value = _uiState.value.copy(isMonthExpanded = !_uiState.value.isMonthExpanded)
    }

    fun navigateWeek(delta: Int) {
        val newDate = (_uiState.value.selectedDate.clone() as Calendar).apply {
            add(Calendar.WEEK_OF_YEAR, delta)
        }
        onDateSelected(newDate)
    }

    fun navigateMonth(delta: Int) {
        val newDate = (_uiState.value.selectedDate.clone() as Calendar).apply {
            add(Calendar.MONTH, delta)
        }
        onDateSelected(newDate)
    }

    fun goToToday() {
        onDateSelected(Calendar.getInstance())
    }

    fun addWorkLog(
        networkEntityId: Long,
        title: String,
        category: String,
        description: String,
        status: String,
        date: Long,
        location: String
    ) {
        viewModelScope.launch {
            addWorkLogUseCase(
                WorkLog(
                    networkEntityId = networkEntityId,
                    title = title,
                    category = category,
                    description = description,
                    date = date,
                    status = status,
                    location = location
                )
            )
        }
    }
}
