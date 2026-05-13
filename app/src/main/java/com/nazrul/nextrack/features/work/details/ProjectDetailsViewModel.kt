package com.nazrul.nextrack.features.work.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.model.WorkLogStep
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.repository.WorkflowRepository
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransactionUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import com.nazrul.nextrack.core.ui.components.ToastChannel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProjectDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workLogRepository: WorkLogRepository,
    private val networkRepository: NetworkRepository,
    private val workflowRepository: WorkflowRepository,
    private val transactionRepository: TransactionRepository,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val getWalletsUseCase: GetWalletsUseCase
) : ViewModel() {

    private val projectId: Long = checkNotNull(savedStateHandle["projectId"])

    private val _project = MutableStateFlow<WorkLog?>(null)
    val project: StateFlow<WorkLog?> = _project.asStateFlow()

    private val _client = MutableStateFlow<NetworkEntity?>(null)
    val client: StateFlow<NetworkEntity?> = _client.asStateFlow()

    val steps: StateFlow<List<WorkLogStep>> = workflowRepository.getStepsForWorkLog(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectTransactions: StateFlow<List<Transaction>> = transactionRepository.getTransactionsByWorkLog(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wallets: StateFlow<List<Wallet>> = getWalletsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            val log = workLogRepository.getWorkLogById(projectId)
            _project.value = log
            log?.let {
                val entity = networkRepository.getEntityById(it.networkEntityId)
                _client.value = entity
            }
        }
    }

    fun toggleStep(step: WorkLogStep) {
        viewModelScope.launch {
            val updatedStep = step.copy(
                isCompleted = !step.isCompleted,
                completedAt = if (!step.isCompleted) System.currentTimeMillis() else null
            )
            workflowRepository.updateWorkLogStep(updatedStep)
            // No need to manually update _project.value here as it should be driven by flow
            // But if we want immediate UI feedback for the progress bar:
            updateProjectProgress()
        }
    }

    private suspend fun updateProjectProgress() {
        val currentSteps = steps.value
        if (currentSteps.isEmpty()) return
        
        val completedCount = currentSteps.count { it.isCompleted }
        val progress = (completedCount.toFloat() / currentSteps.size * 100).toInt()
        
        _project.value?.let { currentProject ->
            val updatedProject = currentProject.copy(
                progress = progress,
                status = if (progress == 100) "Completed" else if (progress > 0) "In Progress" else "Scheduled"
            )
            workLogRepository.updateWorkLog(updatedProject)
            _project.value = updatedProject
        }
    }

    fun addExpense(amount: Double, category: String, walletId: Long, note: String) {
        viewModelScope.launch {
            val transaction = Transaction(
                walletId = walletId,
                amount = amount,
                date = System.currentTimeMillis(),
                category = category,
                note = "Project: ${_project.value?.title ?: ""}. $note",
                type = "Expense",
                workLogId = projectId
            )
            addTransactionUseCase(transaction)
            
            // Update worklog expense total
            _project.value?.let { current ->
                val updated = current.copy(expense = current.expense + amount)
                workLogRepository.updateWorkLog(updated)
                _project.value = updated
            }
        }
    }

    fun finishProject(finalCost: Double, walletId: Long) {
        viewModelScope.launch {
            if (finalCost > 0) {
                val transaction = Transaction(
                    walletId = walletId,
                    amount = finalCost,
                    date = System.currentTimeMillis(),
                    category = "Project Close-out",
                    note = "Final costs for ${_project.value?.title ?: ""}",
                    type = "Expense",
                    workLogId = projectId
                )
                addTransactionUseCase(transaction)
            }
            
            _project.value?.let { current ->
                val updated = current.copy(
                    expense = current.expense + finalCost,
                    status = "Completed",
                    progress = 100
                )
                workLogRepository.updateWorkLog(updated)
                _project.value = updated
                
                // Complete all steps
                val currentSteps = steps.value
                currentSteps.forEach { step ->
                    if (!step.isCompleted) {
                        workflowRepository.updateWorkLogStep(step.copy(isCompleted = true, completedAt = System.currentTimeMillis()))
                    }
                }
            }
            
            ToastChannel.success("Project finished successfully")
        }
    }

    fun deleteProject() {
        viewModelScope.launch {
            _project.value?.let {
                workLogRepository.deleteWorkLog(it)
                ToastChannel.delete("Project deleted")
            }
        }
    }
}
