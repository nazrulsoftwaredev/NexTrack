package com.nazrul.nextrack.features.due

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.ItemRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntityByIdUseCase
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransactionUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import com.nazrul.nextrack.features.common.DueItemSelection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator

@HiltViewModel
class DueDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val dueRepository: DueRepository,
    private val getNetworkEntityByIdUseCase: GetNetworkEntityByIdUseCase,
    private val getWalletsUseCase: GetWalletsUseCase,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase,
    private val itemRepository: ItemRepository,
    private val workLogRepository: WorkLogRepository,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    init {
        viewModelScope.launch { syncOrchestrator.syncDues() }
    }


    private val dueId: Long = checkNotNull(savedStateHandle["dueId"])

    val due: StateFlow<Due?> = dueRepository.getDueById(dueId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val userItems: StateFlow<List<Item>> = itemRepository.getAllItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val person: StateFlow<NetworkEntity?> = due.filterNotNull()
        .flatMapLatest { d ->
            flow { emit(getNetworkEntityByIdUseCase(d.networkEntityId)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val wallets: StateFlow<List<Wallet>> = getWalletsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addItems(items: List<DueItemSelection>, date: Long = System.currentTimeMillis()) {
        val validItems = items.filter { it.quantity > 0 }
        if (validItems.isEmpty()) return

        viewModelScope.launch {
            val currentDue = dueRepository.getDueByIdAsync(dueId) ?: return@launch
            val totalToAdd = validItems.sumOf { selection -> selection.quantity * selection.item.price }

            validItems.forEach { selection ->
                dueRepository.insertDueItem(
                    DueItem(
                        dueId = currentDue.id,
                        name = selection.item.name,
                        quantity = selection.quantity,
                        unitPrice = selection.item.price,
                        addedAt = date
                    )
                )
            }

            dueRepository.updateDue(currentDue.copy(totalAmount = currentDue.totalAmount + totalToAdd))
        }
    }

    fun addItem(name: String, quantity: Double, unitPrice: Double, date: Long = System.currentTimeMillis()) {
        addItems(
            listOf(
                DueItemSelection(
                    item = Item(name = name, price = unitPrice),
                    quantity = quantity
                )
            ),
            date = date
        )
    }

    fun createItem(name: String, price: Double, category: String = "") {
        viewModelScope.launch {
            itemRepository.insertItem(
                Item(
                    name = name,
                    price = price,
                    category = category
                )
            )
        }
    }

    fun deleteItem(item: DueItem) {
        viewModelScope.launch {
            val currentDue = dueRepository.getDueByIdAsync(dueId) ?: return@launch
            dueRepository.deleteDueItem(item)
            val newTotal = (currentDue.totalAmount - item.totalPrice).coerceAtLeast(0.0)
            dueRepository.updateDue(currentDue.copy(totalAmount = newTotal))
        }
    }

    fun toggleItemPaid(item: DueItem) {
        viewModelScope.launch {
            dueRepository.updateDueItem(item.copy(isPaid = !item.isPaid))
        }
    }

    fun recordPayment(amount: Double, walletId: Long) {
        if (amount <= 0) return
        viewModelScope.launch {
            try {
                val currentDue = dueRepository.getDueByIdAsync(dueId) ?: return@launch
                val payment = DuePayment(
                    dueId = currentDue.id,
                    walletId = walletId,
                    amount = amount,
                    paidAt = System.currentTimeMillis()
                )
                dueRepository.recordPayment(payment)

                val totalPaidSoFar = currentDue.paidAmount + amount
                
                // Automatically mark items as paid using FIFO (First In First Out)
                var remainingBalance = totalPaidSoFar
                currentDue.items.sortedBy { it.addedAt }.forEach { item ->
                    if (remainingBalance >= item.totalPrice) {
                        if (!item.isPaid) {
                            dueRepository.updateDueItem(item.copy(isPaid = true))
                        }
                        remainingBalance -= item.totalPrice
                    } else {
                        if (item.isPaid) {
                            dueRepository.updateDueItem(item.copy(isPaid = false))
                        }
                    }
                }

                val isFullyPaid = totalPaidSoFar >= currentDue.totalAmount
                dueRepository.updateDue(currentDue.copy(status = if (isFullyPaid) "Paid" else "Partial"))

                addTransactionUseCase(
                    Transaction(
                        walletId = walletId,
                        networkEntityId = currentDue.networkEntityId,
                        workLogId = currentDue.workLogId,
                        amount = amount,
                        type = if (currentDue.type == DueType.Receivable) "Income" else "Expense",
                        category = if (currentDue.type == DueType.Receivable) "Due Collection" else "Due Payment",
                        note = "Payment for due: ${currentDue.notes}",
                        date = System.currentTimeMillis()
                    )
                )

                addTimelineEntryUseCase(
                    title = if (currentDue.type == DueType.Receivable) "Due Collected" else "Due Paid",
                    content = "Amount: ৳$amount ${if (isFullyPaid) "(Fully Paid)" else ""}",
                    type = "DUE"
                )

                // Update linked project's paidAmount when due is collected
                if (currentDue.workLogId != null && currentDue.type == DueType.Receivable) {
                    val project = workLogRepository.getWorkLogById(currentDue.workLogId!!)
                    if (project != null) {
                        workLogRepository.updateWorkLog(project.copy(paidAmount = project.paidAmount + amount))
                    }
                }
            } catch (e: Exception) {
                timber.log.Timber.e(e, "Failed to record payment")
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Payment failed: ${e.message}")
            }
        }
    }

    fun deleteDue() {
        val currentDue = due.value ?: return
        viewModelScope.launch { dueRepository.deleteDue(currentDue) }
    }

    fun updateDue(due: Due) {
        viewModelScope.launch {
            dueRepository.updateDue(due)
            com.nazrul.nextrack.core.ui.components.ToastChannel.success("Due updated")
        }
    }
}
