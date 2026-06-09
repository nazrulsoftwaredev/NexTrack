package com.nazrul.nextrack.features.work

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.model.WorkflowTemplate
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.WorkflowRepository
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.work.AddWorkLogUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator

data class AddWorkUiState(
    val date: Long = System.currentTimeMillis(),
    val networkEntities: List<NetworkEntity> = emptyList(),
    val workflowTemplates: List<WorkflowTemplate> = emptyList(),
    val pastLocations: List<String> = emptyList(),
    val startTime: Long? = null,
    val endTime: Long? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val savedSuccessfully: Boolean = false
)

@HiltViewModel
class AddWorkViewModel @Inject constructor(
    private val addWorkLogUseCase: AddWorkLogUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val workflowRepository: WorkflowRepository,
    private val workLogRepository: com.nazrul.nextrack.core.domain.repository.WorkLogRepository,
    savedStateHandle: SavedStateHandle,
    private val syncOrchestrator: SyncOrchestrator,
    private val getWalletsUseCase: GetWalletsUseCase,
    private val addTransactionUseCase: AddTransactionUseCase
) : ViewModel() {

    val wallets: StateFlow<List<Wallet>> = getWalletsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(AddWorkUiState())
    val uiState: StateFlow<AddWorkUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { syncOrchestrator.syncWork() }
        val dateMillis = savedStateHandle.get<Long>("date") ?: System.currentTimeMillis()
        _uiState.value = _uiState.value.copy(date = dateMillis)
        loadNetworkEntities()
        loadWorkflowTemplates()
        loadPastLocations()
    }

    private fun loadPastLocations() {
        viewModelScope.launch {
            workLogRepository.getDistinctLocations().collect { locations ->
                _uiState.value = _uiState.value.copy(pastLocations = locations)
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

    private fun loadWorkflowTemplates() {
        viewModelScope.launch {
            workflowRepository.getAllTemplates().collect { templates ->
                _uiState.value = _uiState.value.copy(workflowTemplates = templates)
            }
        }
    }

    fun setDate(date: Long) {
        _uiState.value = _uiState.value.copy(date = date)
    }

    fun setStartTime(time: Long?) {
        _uiState.value = _uiState.value.copy(startTime = time)
    }

    fun setEndTime(time: Long?) {
        _uiState.value = _uiState.value.copy(endTime = time)
    }

    fun saveWork(
        networkEntityId: Long,
        title: String,
        category: String,
        description: String,
        status: String,
        location: String,
        priority: String,
        income: Double,
        advancePaid: Double,
        workerCost: Double,
        equipmentCost: Double,
        transportCost: Double,
        progress: Int,
        notes: String,
        walletId: Long? = null
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            try {
                val finalStatus = if (advancePaid > 0.0) "Confirmed" else status
                val now = System.currentTimeMillis()
                val projectId = addWorkLogUseCase(
                    WorkLog(
                        networkEntityId = networkEntityId,
                        title = title,
                        category = category,
                        description = description,
                        date = _uiState.value.date,
                        status = finalStatus,
                        location = location,
                        priority = priority,
                        startTime = _uiState.value.startTime,
                        endTime = _uiState.value.endTime,
                        income = income,
                        advancePaid = advancePaid,
                        paidAmount = advancePaid,
                        workerCost = workerCost,
                        equipmentCost = equipmentCost,
                        transportCost = transportCost,
                        progress = progress,
                        notes = notes,
                        confirmedAt = if (finalStatus == "Confirmed") now else null,
                        cancelledAt = if (finalStatus == "Cancelled") now else null
                    )
                )

                if (advancePaid > 0.0 && walletId != null) {
                    addTransactionUseCase(
                        Transaction(
                            walletId = walletId,
                            amount = advancePaid,
                            date = System.currentTimeMillis(),
                            category = "Advance Payment",
                            note = "Advance payment for project: $title",
                            type = "Income",
                            workLogId = projectId
                        )
                    )
                }

                com.nazrul.nextrack.core.ui.components.ToastChannel.work("Work added • $title")
                _uiState.value = _uiState.value.copy(isSaving = false, savedSuccessfully = true)
            } catch (e: android.database.sqlite.SQLiteFullException) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Device storage is full. Please free up space.")
                _uiState.value = _uiState.value.copy(isSaving = false)
            } catch (e: Exception) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Failed to save work")
                _uiState.value = _uiState.value.copy(isSaving = false)
            }
        }
    }
}
