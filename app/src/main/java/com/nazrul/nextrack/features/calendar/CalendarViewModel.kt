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

data class CalendarUiState(
    val workLogsByDate: Map<String, List<WorkLog>> = emptyMap(),
    val selectedDate: Calendar = Calendar.getInstance(),
    val networkEntities: List<NetworkEntity> = emptyList(),
    val isLoading: Boolean = false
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
    }

    fun navigateMonth(delta: Int) {
        val newDate = (_uiState.value.selectedDate.clone() as Calendar).apply {
            add(Calendar.MONTH, delta)
        }
        _uiState.value = _uiState.value.copy(selectedDate = newDate)
    }

    fun goToToday() {
        _uiState.value = _uiState.value.copy(selectedDate = Calendar.getInstance())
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
