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
    private val getWalletsUseCase: GetWalletsUseCase,
    private val dueRepository: com.nazrul.nextrack.core.domain.repository.DueRepository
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

    val projectDues = MutableStateFlow<List<com.nazrul.nextrack.core.domain.model.Due>>(emptyList())

    val wallets: StateFlow<List<Wallet>> = getWalletsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _showFinishModal = MutableSharedFlow<Unit>()
    val showFinishModal: SharedFlow<Unit> = _showFinishModal.asSharedFlow()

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
                // Load dues linked to this project
                dueRepository.getDuesByClient(it.networkEntityId).collect { dues ->
                    projectDues.value = dues.filter { d -> d.notes.contains("project: ${it.title}", ignoreCase = true) }
                }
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
            
            // Get latest steps to calculate progress correctly
            val currentSteps = steps.value.map { 
                if (it.id == step.id) updatedStep else it
            }
            updateProjectProgress(currentSteps)
        }
    }

    private suspend fun updateProjectProgress(currentSteps: List<WorkLogStep>) {
        if (currentSteps.isEmpty()) return
        
        val completedCount = currentSteps.count { it.isCompleted }
        val progress = (completedCount.toFloat() / currentSteps.size * 100).toInt()
        
        _project.value?.let { currentProject ->
            val newStatus = when {
                progress == 100 -> "Completed"
                progress > 0 && (currentProject.status == "Confirmed" || currentProject.status == "Scheduled") -> "In Progress"
                progress > 0 -> currentProject.status
                else -> currentProject.status
            }
            val updatedProject = currentProject.copy(progress = progress, status = newStatus)
            workLogRepository.updateWorkLog(updatedProject)
            _project.value = updatedProject
            
            if (progress == 100) {
                _showFinishModal.emit(Unit)
            }
        }
    }

    fun updateProject(updated: WorkLog) {
        viewModelScope.launch {
            workLogRepository.updateWorkLog(updated)
            _project.value = updated
        }
    }

    fun updateStatus(newStatus: String) {
        viewModelScope.launch {
            _project.value?.let { current ->
                val updated = current.copy(status = newStatus)
                workLogRepository.updateWorkLog(updated)
                _project.value = updated
            }
        }
    }

    fun addStep(title: String, description: String = "") {
        viewModelScope.launch {
            val nextOrder = (steps.value.maxOfOrNull { it.order } ?: -1) + 1
            workflowRepository.insertWorkLogStep(
                WorkLogStep(workLogId = projectId, title = title, description = description, order = nextOrder)
            )
        }
    }

    fun editStep(step: WorkLogStep, newTitle: String, newDescription: String) {
        viewModelScope.launch {
            workflowRepository.updateWorkLogStep(step.copy(title = newTitle, description = newDescription))
        }
    }

    fun deleteStep(step: WorkLogStep) {
        viewModelScope.launch {
            workflowRepository.deleteWorkLogStep(step)
            updateProjectProgress(steps.value.filter { it.id != step.id })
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

    fun recordPayment(amount: Double, walletId: Long, note: String) {
        viewModelScope.launch {
            val transaction = Transaction(
                walletId = walletId,
                amount = amount,
                date = System.currentTimeMillis(),
                category = "Project Payment",
                note = "Payment for: ${_project.value?.title ?: ""}. $note",
                type = "Income",
                workLogId = projectId
            )
            addTransactionUseCase(transaction)
            
            _project.value?.let { current ->
                val updated = current.copy(paidAmount = current.paidAmount + amount)
                workLogRepository.updateWorkLog(updated)
                _project.value = updated
            }
            ToastChannel.success("Payment recorded: ৳$amount")
        }
    }

    fun finishProject(finalCost: Double, walletId: Long, markAsDue: Boolean = false) {
        viewModelScope.launch {
            _project.value?.let { current ->
                if (markAsDue && finalCost > 0) {
                    // Amount goes to due (receivable), not income
                    val due = com.nazrul.nextrack.core.domain.model.Due(
                        networkEntityId = current.networkEntityId,
                        type = com.nazrul.nextrack.core.domain.model.DueType.Receivable,
                        totalAmount = finalCost,
                        dueDate = System.currentTimeMillis() + 30L * 86400000L,
                        status = "Pending",
                        notes = "Due from project: ${current.title}",
                        workLogId = projectId
                    )
                    dueRepository.insertDue(due)
                } else if (finalCost > 0) {
                    // Amount is actual payment received
                    val transaction = Transaction(
                        walletId = walletId,
                        amount = finalCost,
                        date = System.currentTimeMillis(),
                        category = "Project Payment",
                        note = "Final payment for ${current.title}",
                        type = "Income",
                        workLogId = projectId
                    )
                    addTransactionUseCase(transaction)
                }

                val paidIncrease = if (markAsDue) 0.0 else finalCost
                val updated = current.copy(
                    paidAmount = current.paidAmount + paidIncrease,
                    status = "Completed",
                    progress = 100
                )
                workLogRepository.updateWorkLog(updated)
                _project.value = updated
                
                // Complete all steps
                steps.value.forEach { step ->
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
