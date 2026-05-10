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

    private val _due = MutableStateFlow<Due?>(null)
    val due: StateFlow<Due?> = _due.asStateFlow()

    private val _person = MutableStateFlow<NetworkEntity?>(null)
    val person: StateFlow<NetworkEntity?> = _person.asStateFlow()

    private val _wallets = MutableStateFlow<List<Wallet>>(emptyList())
    val wallets: StateFlow<List<Wallet>> = _wallets.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            dueRepository.getAllDues().collect { dues ->
                val currentDue = dues.find { it.id == dueId }
                _due.value = currentDue
                
                if (currentDue != null && _person.value == null) {
                    getNetworkEntitiesUseCase().collect { entities ->
                        _person.value = entities.find { it.id == currentDue.networkEntityId }
                    }
                }
            }
        }
        viewModelScope.launch {
            getWalletsUseCase().collect {
                _wallets.value = it
            }
        }
    }

    fun recordPayment(amount: Double, walletId: Long) {
        val currentDue = _due.value ?: return
        viewModelScope.launch {
            val payment = DuePayment(
                dueId = currentDue.id,
                walletId = walletId,
                amount = amount,
                paidAt = System.currentTimeMillis()
            )
            
            dueRepository.recordPayment(payment)

            val currentPaid = currentDue.paidAmount + amount
            val isFullyPaid = currentPaid >= currentDue.totalAmount
            val updatedDue = currentDue.copy(
                status = if (isFullyPaid) "Paid" else "Partial"
            )
            dueRepository.updateDue(updatedDue)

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
        val currentDue = _due.value ?: return
        viewModelScope.launch {
            dueRepository.deleteDue(currentDue)
        }
    }
}
