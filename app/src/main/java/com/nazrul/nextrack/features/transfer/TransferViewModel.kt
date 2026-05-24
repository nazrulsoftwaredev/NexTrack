package com.nazrul.nextrack.features.transfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.common.result.NexException
import com.nazrul.nextrack.core.common.result.NexResult
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransferUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import kotlinx.coroutines.launch

@HiltViewModel
class TransferViewModel @Inject constructor(
    private val getWalletsUseCase: GetWalletsUseCase,
    private val addTransferUseCase: AddTransferUseCase,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    private val _wallets = MutableStateFlow<List<Wallet>>(emptyList())
    val wallets: StateFlow<List<Wallet>> = _wallets.asStateFlow()

    private val _events = MutableSharedFlow<TransferUiEvent>()
    val events: SharedFlow<TransferUiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch { syncOrchestrator.syncWallets() }
        viewModelScope.launch {
            getWalletsUseCase().collect {
                _wallets.value = it
            }
        }
    }

    fun transfer(fromId: Long, toId: Long, amount: Double, fee: Double, note: String) {
        if (amount <= 0) return
        viewModelScope.launch {
            when (val result = addTransferUseCase(fromId, toId, amount, fee, note)) {
                is NexResult.Success -> {
                    _events.emit(TransferUiEvent.Success)
                    com.nazrul.nextrack.core.ui.components.ToastChannel.transfer("Transfer complete • ৳$amount")
                }
                is NexResult.Error -> {
                    val message = when (val e = result.exception) {
                        is NexException.InsufficientFundsException -> {
                            "Insufficient balance. Available ৳${"%.2f".format(e.available)}, required ৳${"%.2f".format(e.required)}"
                        }
                        else -> e.message ?: "Transfer failed"
                    }
                    _events.emit(TransferUiEvent.Error(message))
                    com.nazrul.nextrack.core.ui.components.ToastChannel.error(message)
                }
                is NexResult.Loading -> {}
            }
        }
    }
}

sealed class TransferUiEvent {
    data object Success : TransferUiEvent()
    data class Error(val message: String) : TransferUiEvent()
}
