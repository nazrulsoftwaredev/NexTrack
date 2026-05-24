package com.nazrul.nextrack.features.work.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.repository.WorkflowRepository
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransactionUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import com.nazrul.nextrack.core.ui.components.ToastChannel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    private val dueRepository: com.nazrul.nextrack.core.domain.repository.DueRepository,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    init {
        viewModelScope.launch { syncOrchestrator.syncWork() }
    }


    private val projectId: Long = checkNotNull(savedStateHandle["projectId"])

    @OptIn(ExperimentalCoroutinesApi::class)
    val project: StateFlow<WorkLog?> = workLogRepository.getWorkLogFlow(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val client: StateFlow<NetworkEntity?> = project.flatMapLatest { log ->
        if (log != null) {
            networkRepository.getEntityFlow(log.networkEntityId)
        } else {
            flowOf(null)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val steps: StateFlow<List<WorkLogStep>> = workflowRepository.getStepsForWorkLog(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectTransactions: StateFlow<List<Transaction>> = transactionRepository.getTransactionsByWorkLog(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectDues: StateFlow<List<com.nazrul.nextrack.core.domain.model.Due>> =
        dueRepository.getDuesByWorkLogId(projectId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wallets: StateFlow<List<Wallet>> = getWalletsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _showFinishModal = MutableSharedFlow<Unit>()
    val showFinishModal: SharedFlow<Unit> = _showFinishModal.asSharedFlow()

    fun toggleStep(step: WorkLogStep) {
        viewModelScope.launch {
            val updatedStep = step.copy(
                isCompleted = !step.isCompleted,
                completedAt = if (!step.isCompleted) System.currentTimeMillis() else null
            )
            workflowRepository.updateWorkLogStep(updatedStep)
            // No need to manually update as it should be driven by flow
            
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
        
        project.value?.let { currentProject ->
            val newStatus = when {
                progress == 100 -> "Completed"
                progress > 0 && (currentProject.status == "Confirmed" || currentProject.status == "Scheduled") -> "In Progress"
                progress > 0 -> currentProject.status
                else -> currentProject.status
            }
            val updatedProject = currentProject.copy(progress = progress, status = newStatus)
            workLogRepository.updateWorkLog(updatedProject)
            
            if (progress == 100) {
                _showFinishModal.emit(Unit)
            }
        }
    }

    fun updateProject(updated: WorkLog) {
        viewModelScope.launch {
            workLogRepository.updateWorkLog(updated)
        }
    }

    fun updateStatus(newStatus: String) {
        viewModelScope.launch {
            workLogRepository.getWorkLogById(projectId)?.let { current ->
                val updated = current.copy(status = newStatus)
                workLogRepository.updateWorkLog(updated)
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
        if (amount <= 0) return
        viewModelScope.launch {
            try {
                val transaction = Transaction(
                    walletId = walletId,
                    amount = amount,
                    date = System.currentTimeMillis(),
                    category = category,
                    note = "Project: ${project.value?.title ?: ""}. $note",
                    type = "Expense",
                    workLogId = projectId
                )
                addTransactionUseCase(transaction)
                
                project.value?.let { current ->
                    workLogRepository.updateWorkLog(current.copy(expense = current.expense + amount))
                }
            } catch (e: Exception) {
                ToastChannel.error("Failed to add expense: ${e.message}")
            }
        }
    }

    fun recordPayment(amount: Double, walletId: Long, note: String) {
        if (amount <= 0) return
        viewModelScope.launch {
            try {
                val current = workLogRepository.getWorkLogById(projectId) ?: return@launch
                val transaction = Transaction(
                    walletId = walletId,
                    amount = amount,
                    date = System.currentTimeMillis(),
                    category = "Project Payment",
                    note = "Payment for: ${current.title}. $note",
                    type = "Income",
                    workLogId = projectId
                )
                addTransactionUseCase(transaction)
                
                val updated = current.copy(paidAmount = current.paidAmount + amount)
                workLogRepository.updateWorkLog(updated)

                projectDues.value.filter { !it.isCompleted }.forEach { due ->
                    val dueRemaining = due.remainingAmount
                    if (dueRemaining > 0) {
                        val paymentAmount = amount.coerceAtMost(dueRemaining)
                        dueRepository.recordPayment(
                            DuePayment(
                                dueId = due.id,
                                walletId = walletId,
                                amount = paymentAmount,
                                paidAt = System.currentTimeMillis(),
                                note = "Recorded via project payment"
                            )
                        )
                        val isFullyPaid = due.paidAmount + paymentAmount >= due.totalAmount
                        dueRepository.updateDue(due.copy(status = if (isFullyPaid) "Paid" else "Partial"))
                    }
                }

                ToastChannel.success("Payment recorded: ৳$amount")
            } catch (e: Exception) {
                ToastChannel.error("Payment failed: ${e.message}")
            }
        }
    }

    fun finishProject(finalCost: Double, walletId: Long, markAsDue: Boolean = false) {
        viewModelScope.launch {
            project.value?.let { current ->
                if (markAsDue && finalCost > 0) {
                    // Amount goes to due (receivable), not income
                    val due = Due(
                        networkEntityId = current.networkEntityId,
                        type = DueType.Receivable,
                        totalAmount = finalCost,
                        dueDate = System.currentTimeMillis() + 30L * 86400000L,
                        status = "Pending",
                        notes = "Due from project: ${current.title}",
                        workLogId = projectId
                    )
                    try {
                        dueRepository.insertDue(due)
                    } catch (e: Exception) {
                        timber.log.Timber.e(e, "Failed to insert due for project $projectId")
                        ToastChannel.error("Failed to create due: ${e.message}")
                    }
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

    fun deleteProject(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            project.value?.let {
                workLogRepository.deleteWorkLog(it)
                ToastChannel.delete("Project deleted")
                onSuccess()
            }
        }
    }
}
