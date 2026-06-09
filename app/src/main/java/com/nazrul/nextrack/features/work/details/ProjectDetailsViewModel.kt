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
    private val notificationHelper: com.nazrul.nextrack.core.notification.NotificationHelper
) : ViewModel() {

    init {
        viewModelScope.launch { syncOrchestrator.syncWork() }
    }


    val allClients: StateFlow<List<NetworkEntity>> = networkRepository.getAllEntities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pastLocations: StateFlow<List<String>> = workLogRepository.getDistinctLocations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workflowTemplates: StateFlow<List<WorkflowTemplate>> = workflowRepository.getAllTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

            val currentSteps = steps.value.map {
                if (it.id == step.id) updatedStep else it
            }
            updateProjectProgressAndTimes(currentSteps)
        }
    }

    private suspend fun updateProjectProgressAndTimes(currentSteps: List<WorkLogStep>) {
        val current = project.value ?: return

        val completedCount = currentSteps.count { it.isCompleted }
        val progress = if (currentSteps.isEmpty()) 0
                       else (completedCount.toFloat() / currentSteps.size * 100).toInt()

        val newStatus = when {
            progress > 0 && (current.status == "Confirmed" || current.status == "Scheduled" || current.status == "Pending") -> "In Progress"
            else -> current.status
        }

        val completedTimes = currentSteps.mapNotNull { it.completedAt }
        val startTime = completedTimes.minOrNull()
        val endTime = if (progress == 100) completedTimes.maxOrNull() else null

        workLogRepository.updateWorkLog(
            current.copy(
                progress = progress,
                status = newStatus,
                startTime = startTime,
                endTime = endTime
            )
        )

        if (progress == 100 && current.status != "Completed") {
             _showFinishModal.emit(Unit)
             
             if (!current.isFullyPaid) {
                 notificationHelper.show(
                     com.nazrul.nextrack.core.notification.model.SmartNotification(
                         id = "payment_pending_${current.id}",
                         type = com.nazrul.nextrack.core.notification.model.NotificationType.PAYMENT_COLLECTION,
                         priority = com.nazrul.nextrack.core.notification.model.NotificationPriority.HIGH,
                         title = "Payment Pending",
                         body = "Milestones completed for ${current.title}. Please collect payment of ৳${current.remainingPayment.toInt()}.",
                         destination = "work",
                         dedupeKey = "payment_pending_${current.id}"
                     )
                 )
             }
        }
    }

    private suspend fun updateProjectProgress(currentSteps: List<WorkLogStep>) {
        updateProjectProgressAndTimes(currentSteps)
    }

    fun updateProject(updated: WorkLog) {
        viewModelScope.launch {
            workLogRepository.updateWorkLog(updated)
        }
    }

    fun updateStatus(newStatus: String) {
        viewModelScope.launch {
            workLogRepository.getWorkLogById(projectId)?.let { current ->
                val now = System.currentTimeMillis()
                val updated = current.copy(
                    status = newStatus,
                    confirmedAt = if (newStatus == "Confirmed") now else current.confirmedAt,
                    cancelledAt = if (newStatus == "Cancelled") now else current.cancelledAt
                )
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
                    notificationHelper.showNotification(
                        title = "Expense Recorded",
                        content = "৳$amount added to ${current.title}"
                    )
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
                notificationHelper.showNotification(
                    title = "Payment Received",
                    content = "৳$amount received for ${current.title}"
                )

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

    fun finishProject(finalCost: Double, walletId: Long, markAsDue: Boolean = false, otherCost: Double = 0.0) {
        viewModelScope.launch {
            project.value?.let { current ->
                if (current.status == "Completed") return@launch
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

                if (otherCost > 0.0) {
                    // Other project cost is treated as cash outflow (Expense) from the wallet
                    val transaction = Transaction(
                        walletId = walletId,
                        amount = otherCost,
                        date = System.currentTimeMillis(),
                        category = "Project Expense",
                        note = "Other project cost for: ${current.title}",
                        type = "Expense",
                        workLogId = projectId
                    )
                    addTransactionUseCase(transaction)
                }

                val paidIncrease = if (markAsDue) 0.0 else finalCost
                val updated = current.copy(
                    paidAmount = current.paidAmount + paidIncrease,
                    expense = current.expense + otherCost,
                    status = "Completed",
                    progress = 100
                )
                workLogRepository.updateWorkLog(updated)
                
                // Complete all steps
                val now = System.currentTimeMillis()
                steps.value.forEach { step ->
                    if (!step.isCompleted) {
                        workflowRepository.updateWorkLogStep(step.copy(isCompleted = true, completedAt = now))
                    }
                }
                val allCompletedTimes = steps.value.map { it.completedAt ?: now }
                workLogRepository.updateWorkLog(
                    updated.copy(
                        startTime = updated.startTime ?: (allCompletedTimes.minOrNull() ?: now),
                        endTime = allCompletedTimes.maxOrNull() ?: now
                    )
                )

                notificationHelper.showNotification(
                    title = "Project Completed",
                    content = "${current.title} has been completed"
                )
            }
            
            ToastChannel.success("Project finished successfully")
        }
    }

    fun deleteProject(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            project.value?.let {
                try {
                    android.util.Log.d("ProjectDetailsVM", "Deleting project: ${it.id}")
                    workLogRepository.deleteWorkLog(it)
                    ToastChannel.delete("Project deleted")
                    onSuccess()
                } catch (e: Exception) {
                    e.printStackTrace()
                    ToastChannel.error("Delete failed: ${e.message}")
                }
            } ?: android.util.Log.w("ProjectDetailsVM", "No project to delete")
        }
    }
}
