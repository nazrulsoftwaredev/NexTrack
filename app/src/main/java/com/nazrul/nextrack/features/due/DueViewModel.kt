package com.nazrul.nextrack.features.due

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.usecase.due.AddDueUseCase
import com.nazrul.nextrack.core.domain.usecase.due.GetDuesUseCase
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransactionUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DueViewModel @Inject constructor(
    private val getDuesUseCase: GetDuesUseCase,
    private val addDueUseCase: AddDueUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val getWalletsUseCase: GetWalletsUseCase,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase,
    private val dueRepository: com.nazrul.nextrack.core.domain.repository.DueRepository,
    private val workLogRepository: WorkLogRepository
) : ViewModel() {

    private val _dues = MutableStateFlow<List<Due>>(emptyList())
    val dues: StateFlow<List<Due>> = _dues.asStateFlow()

    private val _peopleMap = MutableStateFlow<Map<Long, NetworkEntity>>(emptyMap())
    val peopleMap: StateFlow<Map<Long, NetworkEntity>> = _peopleMap.asStateFlow()

    private val _peopleList = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val peopleList: StateFlow<List<NetworkEntity>> = _peopleList.asStateFlow()

    private val _wallets = MutableStateFlow<List<Wallet>>(emptyList())
    val wallets: StateFlow<List<Wallet>> = _wallets.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _filterStatus = MutableStateFlow<String?>(null)
    val filterStatus: StateFlow<String?> = _filterStatus.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _startDate = MutableStateFlow<Long?>(null)
    val startDate: StateFlow<Long?> = _startDate.asStateFlow()

    private val _endDate = MutableStateFlow<Long?>(null)
    val endDate: StateFlow<Long?> = _endDate.asStateFlow()

    private val _triggerAddModal = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val triggerAddModal = _triggerAddModal.asSharedFlow()

    fun triggerAdd() {
        _triggerAddModal.tryEmit(Unit)
    }

    val payables = dues.map { list -> 
        list.filter { it.type == DueType.Payable } 
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val receivables = dues.map { list -> 
        list.filter { it.type == DueType.Receivable } 
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadData()
    }

    private fun loadData() {
        _isLoading.value = true
        viewModelScope.launch {
            getDuesUseCase().collect {
                _dues.value = it.sortedByDescending { d -> d.dueDate }
                _isLoading.value = false
            }
        }
        viewModelScope.launch {
            getNetworkEntitiesUseCase().collect { entities ->
                _peopleList.value = entities
                _peopleMap.value = entities.associateBy { it.id }
            }
        }
        viewModelScope.launch {
            getWalletsUseCase().collect {
                _wallets.value = it
            }
        }
    }

    fun addDue(person: NetworkEntity, amount: Double, dueDate: Long, type: DueType, notes: String = "", subType: PayableSubType? = null) {
        viewModelScope.launch {
            try {
                addDueUseCase(
                    Due(
                        networkEntityId = person.id,
                        type = type,
                        subType = subType,
                        totalAmount = amount,
                        dueDate = dueDate,
                        status = "Pending",
                        notes = notes
                    )
                )
                com.nazrul.nextrack.core.ui.components.ToastChannel.due("Due added • ৳$amount")
            } catch (e: Exception) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Failed to add due")
            }
        }
    }

    fun recordPayment(due: Due, amount: Double, walletId: Long) {
        viewModelScope.launch {
            try {
                val payment = DuePayment(
                    dueId = due.id,
                    walletId = walletId,
                    amount = amount,
                    paidAt = System.currentTimeMillis()
                )
                
                dueRepository.recordPayment(payment)

                val currentPaid = due.paidAmount + amount
                val isFullyPaid = currentPaid >= due.totalAmount
                val updatedDue = due.copy(
                    status = if (isFullyPaid) "Paid" else "Partial"
                )
                dueRepository.updateDue(updatedDue)

                addTransactionUseCase(
                    Transaction(
                        walletId = walletId,
                        networkEntityId = due.networkEntityId,
                        amount = amount,
                        type = if (due.type == DueType.Receivable) "Income" else "Expense",
                        category = if (due.type == DueType.Receivable) "Due Collection" else "Due Payment",
                        note = "Payment for due: ${due.notes}",
                        date = System.currentTimeMillis()
                    )
                )

                addTimelineEntryUseCase(
                    title = if (due.type == DueType.Receivable) "Due Collected" else "Due Paid",
                    content = "Amount: ৳$amount ${if (isFullyPaid) "(Fully Paid)" else ""}",
                    type = "DUE"
                )

                // Update linked project's paidAmount when due is collected
                if (due.workLogId != null && due.type == DueType.Receivable) {
                    val project = workLogRepository.getWorkLogById(due.workLogId!!)
                    if (project != null) {
                        workLogRepository.updateWorkLog(project.copy(paidAmount = project.paidAmount + amount))
                    }
                }

                com.nazrul.nextrack.core.ui.components.ToastChannel.due("Payment recorded • ৳$amount")
            } catch (e: Exception) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Payment failed")
            }
        }
    }

    fun updateDueStatus(due: Due, newStatus: String) {
        viewModelScope.launch {
            dueRepository.updateDue(due.copy(status = newStatus))
        }
    }

    fun deleteDue(due: Due) {
        viewModelScope.launch {
            dueRepository.deleteDue(due)
            com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Due deleted")
        }
    }

    fun updateDue(due: Due) {
        viewModelScope.launch {
            dueRepository.updateDue(due)
            com.nazrul.nextrack.core.ui.components.ToastChannel.success("Due updated")
        }
    }

    fun setFilterStatus(status: String?) { _filterStatus.value = status }
    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setDateRange(start: Long?, end: Long?) { _startDate.value = start; _endDate.value = end }
    fun clearFilters() { _filterStatus.value = null; _searchQuery.value = ""; _startDate.value = null; _endDate.value = null }
}
