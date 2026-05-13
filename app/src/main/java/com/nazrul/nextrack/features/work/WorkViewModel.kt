package com.nazrul.nextrack.features.work

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.automation.AutomationManager
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.work.AddWorkLogUseCase
import com.nazrul.nextrack.core.domain.usecase.work.UpdateWorkLogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

data class WorkStats(
    val activeCount: Int = 0,
    val todayCount: Int = 0,
    val pendingCount: Int = 0,
    val totalRevenue: Double = 0.0,
    val totalProfit: Double = 0.0
)

@HiltViewModel
class WorkViewModel @Inject constructor(
    private val workLogRepository: WorkLogRepository,
    private val addWorkLogUseCase: AddWorkLogUseCase,
    private val updateWorkLogUseCase: UpdateWorkLogUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val automationManager: AutomationManager
) : ViewModel() {

    private val _workLogs = MutableStateFlow<List<WorkLog>>(emptyList())
    private val _selectedStatus = MutableStateFlow("All")
    val selectedStatus: StateFlow<String> = _selectedStatus.asStateFlow()

    private val _selectedDate = MutableStateFlow(System.currentTimeMillis())
    val selectedDate: StateFlow<Long> = _selectedDate.asStateFlow()

    val todayWorkLogs: StateFlow<List<WorkLog>> = _workLogs.map { logs ->
        logs.filter { isToday(it.date) && it.status != "Completed" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingWorkLogs: StateFlow<List<WorkLog>> = _workLogs.map { logs ->
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59)
        }.timeInMillis
        logs.filter { it.date > today && it.status != "Completed" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeWorkLogs: StateFlow<List<WorkLog>> = _workLogs.map { logs ->
        logs.filter { it.status == "In Progress" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredWorkLogs: StateFlow<List<WorkLog>> = combine(
        _workLogs,
        _selectedStatus,
        _selectedDate
    ) { logs, status, date ->
        logs.filter { log ->
            val statusMatch = if (status == "All") true else log.status == status
            statusMatch
        }.sortedByDescending { it.date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats = _workLogs.map { logs ->
        val active = logs.count { it.status != "Completed" }
        val todayCount = logs.count { isToday(it.date) }
        val pending = logs.count { it.status == "Scheduled" }
        val completed = logs.filter { it.status == "Completed" }
        val revenue = completed.sumOf { it.income }
        val expenses = completed.sumOf { it.expense }
        WorkStats(active, todayCount, pending, revenue, revenue - expenses)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkStats())

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _clients = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val clients: StateFlow<List<NetworkEntity>> = _clients.asStateFlow()

    private val _suggestedClients = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val suggestedClients: StateFlow<List<NetworkEntity>> = _suggestedClients.asStateFlow()

    init {
        loadData()
    }

    private fun isToday(dateMillis: Long): Boolean {
        val calendar = Calendar.getInstance()
        val todayDay = calendar.get(Calendar.DAY_OF_YEAR)
        val todayYear = calendar.get(Calendar.YEAR)
        calendar.timeInMillis = dateMillis
        return todayDay == calendar.get(Calendar.DAY_OF_YEAR) && todayYear == calendar.get(Calendar.YEAR)
    }

    private fun loadData() {
        _isLoading.value = true
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val startOfMonth = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val endOfMonth = cal.timeInMillis

        viewModelScope.launch {
            workLogRepository.getWorkLogsByDateRange(startOfMonth, endOfMonth).collect { logs ->
                _workLogs.value = logs
                updateSuggestions(logs, _clients.value)
                _isLoading.value = false
            }
        }
        viewModelScope.launch {
            getNetworkEntitiesUseCase().collect { entities ->
                _clients.value = entities
                updateSuggestions(_workLogs.value, entities)
            }
        }
    }

    private fun updateSuggestions(logs: List<WorkLog>, entities: List<NetworkEntity>) {
        if (logs.isEmpty() || entities.isEmpty()) {
            _suggestedClients.value = entities.take(3)
            return
        }

        val frequentIds = logs.groupBy { it.networkEntityId }
            .mapValues { it.value.size }
            .entries.sortedByDescending { it.value }
            .map { it.key }

        val suggested = frequentIds.mapNotNull { id ->
            entities.find { it.id == id }
        }.take(3)

        _suggestedClients.value = suggested.ifEmpty { entities.take(3) }
    }

    fun setStatusFilter(status: String) {
        _selectedStatus.value = status
    }

    fun setSelectedDate(date: Long) {
        _selectedDate.value = date
    }

    fun addWorkLog(
        client: NetworkEntity,
        title: String,
        category: String,
        description: String = ""
    ) {
        viewModelScope.launch {
            addWorkLogUseCase(
                WorkLog(
                    networkEntityId = client.id,
                    title = title,
                    category = category,
                    description = description,
                    date = System.currentTimeMillis(),
                    status = "Scheduled"
                )
            )
            com.nazrul.nextrack.core.ui.components.ToastChannel.work("Work added • $title")
        }
    }

    fun updateStatus(workLog: WorkLog, newStatus: String) {
        viewModelScope.launch {
            val updatedLog = workLog.copy(status = newStatus, progress = if (newStatus == "Completed") 100 else workLog.progress)
            updateWorkLogUseCase(updatedLog)
            if (newStatus == "Completed") {
                automationManager.onWorkCompleted(updatedLog)
                com.nazrul.nextrack.core.ui.components.ToastChannel.work("Work completed ✓")
            }
        }
    }

    fun updateProgress(workLog: WorkLog, newProgress: Int) {
        viewModelScope.launch {
            val updatedLog = workLog.copy(
                progress = newProgress,
                status = if (newProgress == 100) "Completed" else if (newProgress > 0 && workLog.status == "Scheduled") "In Progress" else workLog.status
            )
            updateWorkLogUseCase(updatedLog)
            if (updatedLog.status == "Completed" && workLog.status != "Completed") {
                automationManager.onWorkCompleted(updatedLog)
            }
        }
    }

    fun deleteWorkLog(workLog: WorkLog) {
        viewModelScope.launch {
            workLogRepository.deleteWorkLog(workLog)
            com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Work log deleted")
        }
    }

    fun updateWorkLog(workLog: WorkLog) {
        viewModelScope.launch {
            updateWorkLogUseCase(workLog)
            com.nazrul.nextrack.core.ui.components.ToastChannel.success("Work log updated")
        }
    }
}
