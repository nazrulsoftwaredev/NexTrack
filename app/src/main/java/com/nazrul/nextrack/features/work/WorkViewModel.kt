package com.nazrul.nextrack.features.work

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.automation.AutomationManager
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.work.AddWorkLogUseCase
import com.nazrul.nextrack.core.domain.usecase.work.GetWorkLogsUseCase
import com.nazrul.nextrack.core.domain.usecase.work.UpdateWorkLogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WorkViewModel @Inject constructor(
    private val getWorkLogsUseCase: GetWorkLogsUseCase,
    private val addWorkLogUseCase: AddWorkLogUseCase,
    private val updateWorkLogUseCase: UpdateWorkLogUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val automationManager: AutomationManager
) : ViewModel() {

    private val _workLogs = MutableStateFlow<List<WorkLog>>(emptyList())
    val workLogs: StateFlow<List<WorkLog>> = _workLogs.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _clients = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val clients: StateFlow<List<NetworkEntity>> = _clients.asStateFlow()

    private val _suggestedClients = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val suggestedClients: StateFlow<List<NetworkEntity>> = _suggestedClients.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        _isLoading.value = true
        viewModelScope.launch {
            getWorkLogsUseCase().collect { logs ->
                _workLogs.value = logs.sortedByDescending { log -> log.date }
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
        }
    }

    fun updateStatus(workLog: WorkLog, newStatus: String) {
        viewModelScope.launch {
            val updatedLog = workLog.copy(status = newStatus)
            updateWorkLogUseCase(updatedLog)
            if (newStatus == "Completed") {
                automationManager.onWorkCompleted(updatedLog)
            }
        }
    }
}
