package com.nazrul.nextrack.features.due

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransactionUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DueDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val dueRepository: DueRepository,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val getWalletsUseCase: GetWalletsUseCase,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase
) : ViewModel() {

    private val dueId: Long = checkNotNull(savedStateHandle["dueId"])

    val due: StateFlow<Due?> = dueRepository.getDueById(dueId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val person: StateFlow<NetworkEntity?> = due.filterNotNull()
        .flatMapLatest { d ->
            getNetworkEntitiesUseCase().map { entities ->
                entities.find { it.id == d.networkEntityId }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val wallets: StateFlow<List<Wallet>> = getWalletsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addItem(name: String, quantity: Double, unitPrice: Double, date: Long = System.currentTimeMillis()) {
        val currentDue = due.value ?: return
        viewModelScope.launch {
            val item = DueItem(
                dueId = currentDue.id,
                name = name,
                quantity = quantity,
                unitPrice = unitPrice,
                addedAt = date
            )
            dueRepository.insertDueItem(item)
            // Update total amount
            val newTotal = currentDue.totalAmount + (quantity * unitPrice)
            dueRepository.updateDue(currentDue.copy(totalAmount = newTotal))
        }
    }

    fun deleteItem(item: DueItem) {
        val currentDue = due.value ?: return
        viewModelScope.launch {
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
        val currentDue = due.value ?: return
        viewModelScope.launch {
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
        }
    }

    fun deleteDue() {
        val currentDue = due.value ?: return
        viewModelScope.launch { dueRepository.deleteDue(currentDue) }
    }
}
