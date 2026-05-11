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

data class WeeklyStats(
    val totalEarnings: Double = 0.0,
    val completedTasks: Int = 0,
    val totalTasks: Int = 0,
    val focusScore: Int = 0
)

data class CalendarUiState(
    val workLogsByDate: Map<String, List<WorkLog>> = emptyMap(),
    val selectedDate: Calendar = Calendar.getInstance(),
    val networkEntities: List<NetworkEntity> = emptyList(),
    val isMonthExpanded: Boolean = false,
    val isLoading: Boolean = false,
    val weeklyStats: WeeklyStats = WeeklyStats(),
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
        updateWeeklyStats(date)
    }

    private fun updateWeeklyStats(date: Calendar) {
        val calendar = (date.clone() as Calendar).apply {
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        }
        
        var totalEarnings = 0.0
        var completedTasks = 0
        var totalTasks = 0
        
        for (i in 0..6) {
            val key = "${calendar.get(Calendar.YEAR)}-${calendar.get(Calendar.MONTH)}-${calendar.get(Calendar.DAY_OF_MONTH)}"
            val logs = _uiState.value.workLogsByDate[key] ?: emptyList()
            totalEarnings += logs.filter { it.status == "Completed" }.sumOf { it.income }
            completedTasks += logs.count { it.status == "Completed" }
            totalTasks += logs.size
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        
        val focusScore = if (totalTasks > 0) (completedTasks * 100 / totalTasks) else 0
        
        _uiState.value = _uiState.value.copy(
            weeklyStats = WeeklyStats(
                totalEarnings = totalEarnings,
                completedTasks = completedTasks,
                totalTasks = totalTasks,
                focusScore = focusScore
            )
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
