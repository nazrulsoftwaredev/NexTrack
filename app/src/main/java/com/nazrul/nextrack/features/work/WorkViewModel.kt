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

@HiltViewModel
class WorkViewModel @Inject constructor(
    private val workLogRepository: WorkLogRepository,
    private val addWorkLogUseCase: AddWorkLogUseCase,
    private val updateWorkLogUseCase: UpdateWorkLogUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val automationManager: AutomationManager
) : ViewModel() {

    private val _allWorkLogs = MutableStateFlow<List<WorkLog>>(emptyList())

    private val _selectedStatus = MutableStateFlow("All")
    val selectedStatus: StateFlow<String> = _selectedStatus.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _clients = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val clients: StateFlow<List<NetworkEntity>> = _clients.asStateFlow()

    val filteredWorkLogs: StateFlow<List<WorkLog>> = combine(
        _allWorkLogs, _selectedStatus
    ) { logs, status ->
        when (status) {
            "All" -> logs
            else -> logs.filter { it.status == status }
        }.sortedByDescending { it.date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<WorkStats> = _allWorkLogs.map { logs ->
        val active = logs.filter { it.status != "Completed" && it.status != "Cancelled" }
        val received = logs.sumOf { it.paidAmount }
        val expenses = logs.sumOf { it.expense }
        WorkStats(
            activeCount = active.count { it.status == "In Progress" },
            completedCount = logs.count { it.status == "Completed" },
            pendingCount = logs.count { it.status == "Pending" || it.status == "Confirmed" },
            totalRevenue = received,
            totalProfit = received - expenses,
            totalProjects = logs.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkStats())

    val categoryEarnings: StateFlow<List<CategoryEarning>> = _allWorkLogs.map { logs ->
        logs.filter { it.status != "Cancelled" }
            .groupBy { it.category }
            .map { (cat, items) ->
                CategoryEarning(
                    category = cat,
                    totalIncome = items.sumOf { it.paidAmount },
                    totalExpense = items.sumOf { it.expense },
                    projectCount = items.size
                )
            }.sortedByDescending { it.netProfit }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val statusCounts: StateFlow<Map<String, Int>> = _allWorkLogs.map { logs ->
        mapOf(
            "All" to logs.size,
            "Pending" to logs.count { it.status == "Pending" },
            "Confirmed" to logs.count { it.status == "Confirmed" },
            "In Progress" to logs.count { it.status == "In Progress" },
            "Completed" to logs.count { it.status == "Completed" },
            "Cancelled" to logs.count { it.status == "Cancelled" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            workLogRepository.getAllWorkLogs().collect { logs ->
                _allWorkLogs.value = logs
                _isLoading.value = false
            }
        }
        viewModelScope.launch {
            getNetworkEntitiesUseCase().collect { _clients.value = it }
        }
    }

    fun setStatusFilter(status: String) {
        _selectedStatus.value = status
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
            com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Project deleted")
        }
    }
}
