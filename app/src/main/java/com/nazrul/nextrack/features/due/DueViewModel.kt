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
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator

@HiltViewModel
class DueViewModel @Inject constructor(
    private val getDuesUseCase: GetDuesUseCase,
    private val addDueUseCase: AddDueUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val getWalletsUseCase: GetWalletsUseCase,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase,
    private val dueRepository: com.nazrul.nextrack.core.domain.repository.DueRepository,
    private val workLogRepository: WorkLogRepository,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    private val _dues = MutableStateFlow<List<Due>>(emptyList())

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

    fun triggerAdd() { _triggerAddModal.tryEmit(Unit) }

    // Pre-computed filtered groups — avoids recomputation in Compose
    private val filterParams = combine(_filterStatus, _searchQuery, _startDate, _endDate) { s, q, sd, ed -> FilterParams(s, q, sd, ed) }

    val receivableGroups: StateFlow<List<PersonDueGroup>> = combine(_dues, _peopleMap, filterParams) { dues, people, filter ->
        buildGroups(dues.filter { it.type == DueType.Receivable }, people, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payableGroups: StateFlow<List<PersonDueGroup>> = combine(_dues, _peopleMap, filterParams) { dues, people, filter ->
        buildGroups(dues.filter { it.type == DueType.Payable }, people, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Summary stats (computed once, not per-frame)
    val receivableTotal: StateFlow<Double> = _dues.map { list ->
        list.filter { it.type == DueType.Receivable }.sumOf { it.remainingAmount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val payableTotal: StateFlow<Double> = _dues.map { list ->
        list.filter { it.type == DueType.Payable }.sumOf { it.remainingAmount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val overdueCount: StateFlow<Int> = _dues.map { list ->
        list.count { it.statusType == DueStatus.Overdue }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeReceivableCount: StateFlow<Int> = _dues.map { list ->
        list.count { it.type == DueType.Receivable && !it.isCompleted }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activePayableCount: StateFlow<Int> = _dues.map { list ->
        list.count { it.type == DueType.Payable && !it.isCompleted }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        loadData()
        viewModelScope.launch { syncOrchestrator.syncDues() }
    }

    val activeProjects: StateFlow<List<WorkLog>> = workLogRepository.getAllWorkLogs()
        .map { list -> list.filter { it.status == "Confirmed" || it.status == "In Progress" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
        viewModelScope.launch { getWalletsUseCase().collect { _wallets.value = it } }
    }

    private fun buildGroups(dues: List<Due>, people: Map<Long, NetworkEntity>, filter: FilterParams): List<PersonDueGroup> {
        val filtered = dues.filter { due ->
            val name = people[due.networkEntityId]?.name ?: ""
            val matchSearch = filter.query.isBlank() || name.contains(filter.query, true)
            val matchFilter = when (filter.status) {
                "Overdue" -> due.statusType == DueStatus.Overdue
                "Partial" -> due.statusType == DueStatus.Partial
                "Completed" -> due.statusType == DueStatus.Completed
                "Upcoming" -> due.statusType == DueStatus.Upcoming
                else -> true
            }
            val matchDate = (filter.startDate == null || due.dueDate >= filter.startDate) &&
                    (filter.endDate == null || due.dueDate <= filter.endDate)
            matchSearch && matchFilter && matchDate
        }
        return filtered.groupBy { it.networkEntityId }
            .map { (personId, personDues) ->
                PersonDueGroup(
                    personId = personId,
                    dues = personDues,
                    totalRemaining = personDues.sumOf { it.remainingAmount },
                    totalAmount = personDues.sumOf { it.totalAmount },
                    dueCount = personDues.size,
                    hasOverdue = personDues.any { it.statusType == DueStatus.Overdue },
                    latestDueDate = personDues.maxOf { it.dueDate }
                )
            }
            .sortedByDescending { it.latestDueDate }
    }

    private val _navigateToDue = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val navigateToDue = _navigateToDue.asSharedFlow()

    fun addDue(person: NetworkEntity, amount: Double, dueDate: Long, type: DueType, notes: String = "", subType: PayableSubType? = null, workLogId: Long? = null) {
        if (amount <= 0 && subType != PayableSubType.Store) return
        viewModelScope.launch {
            try {
                val id = addDueUseCase(Due(
                    networkEntityId = person.id, type = type, subType = subType,
                    totalAmount = amount, dueDate = dueDate, status = "Pending", notes = notes,
                    workLogId = workLogId
                ))
                com.nazrul.nextrack.core.ui.components.ToastChannel.due("Due added • ৳$amount")
                // Auto-navigate to details for Store dues so user can add items
                if (subType == PayableSubType.Store) {
                    _navigateToDue.tryEmit(id)
                }
            } catch (e: android.database.sqlite.SQLiteFullException) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Device storage is full. Please free up space.")
            } catch (_: Exception) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Failed to add due")
            }
        }
    }

    fun recordPayment(due: Due, amount: Double, walletId: Long) {
        if (amount <= 0) return
        viewModelScope.launch {
            try {
                val currentDue = dueRepository.getDueByIdAsync(due.id) ?: return@launch
                dueRepository.recordPayment(DuePayment(dueId = currentDue.id, walletId = walletId, amount = amount, paidAt = System.currentTimeMillis()))
                val isFullyPaid = currentDue.paidAmount + amount >= currentDue.totalAmount
                dueRepository.updateDue(currentDue.copy(status = if (isFullyPaid) "Paid" else "Partial"))
                addTransactionUseCase(Transaction(
                    walletId = walletId, networkEntityId = currentDue.networkEntityId, amount = amount,
                    type = if (currentDue.type == DueType.Receivable) "Income" else "Expense",
                    category = if (currentDue.type == DueType.Receivable) "Due Collection" else "Due Payment",
                    note = "Payment for due: ${currentDue.notes}", date = System.currentTimeMillis(),
                    workLogId = currentDue.workLogId
                ))
                addTimelineEntryUseCase(
                    title = if (currentDue.type == DueType.Receivable) "Due Collected" else "Due Paid",
                    content = "Amount: ৳$amount ${if (isFullyPaid) "(Fully Paid)" else ""}", type = "DUE"
                )
                if (currentDue.workLogId != null && currentDue.type == DueType.Receivable) {
                    workLogRepository.getWorkLogById(currentDue.workLogId!!)?.let {
                        workLogRepository.updateWorkLog(it.copy(paidAmount = it.paidAmount + amount))
                    }
                }
                com.nazrul.nextrack.core.ui.components.ToastChannel.due("Payment recorded • ৳$amount")
            } catch (e: android.database.sqlite.SQLiteFullException) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Device storage is full. Please free up space.")
            } catch (_: Exception) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Payment failed")
            }
        }
    }

    fun deleteDue(due: Due) {
        viewModelScope.launch { dueRepository.deleteDue(due); com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Due deleted") }
    }

    fun updateDue(due: Due) {
        viewModelScope.launch { dueRepository.updateDue(due); com.nazrul.nextrack.core.ui.components.ToastChannel.success("Due updated") }
    }

    fun applyFilter(status: String?, search: String, startDate: Long?, endDate: Long?) {
        _filterStatus.value = status
        _searchQuery.value = search
        _startDate.value = startDate
        _endDate.value = endDate
    }

    fun setFilterStatus(status: String?) { _filterStatus.value = status }
    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setDateRange(start: Long?, end: Long?) { _startDate.value = start; _endDate.value = end }
    fun clearFilters() { _filterStatus.value = null; _searchQuery.value = ""; _startDate.value = null; _endDate.value = null }

    private data class FilterParams(val status: String?, val query: String, val startDate: Long?, val endDate: Long?)
}
