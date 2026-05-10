package com.nazrul.nextrack.features.transfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

@HiltViewModel
class TransferViewModel @Inject constructor(
    private val getWalletsUseCase: GetWalletsUseCase,
    private val addTransferUseCase: AddTransferUseCase
) : ViewModel() {

    private val _wallets = MutableStateFlow<List<Wallet>>(emptyList())
    val wallets: StateFlow<List<Wallet>> = _wallets.asStateFlow()

    private val _events = MutableSharedFlow<TransferUiEvent>()
    val events: SharedFlow<TransferUiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            getWalletsUseCase().collect {
                _wallets.value = it
            }
        }
    }

    fun transfer(fromId: Long, toId: Long, amount: Double, fee: Double, note: String) {
        viewModelScope.launch {
            when (val result = addTransferUseCase(fromId, toId, amount, fee, note)) {
                is AddTransferUseCase.TransferResult.Success -> _events.emit(TransferUiEvent.Success)
                is AddTransferUseCase.TransferResult.InsufficientFunds -> {
                    _events.emit(
                        TransferUiEvent.Error(
                            "Insufficient balance. Available ৳${"%.2f".format(result.available)}, required ৳${"%.2f".format(result.required)}"
                        )
                    )
                }
            }
        }
    }
}

sealed class TransferUiEvent {
    data object Success : TransferUiEvent()
    data class Error(val message: String) : TransferUiEvent()
}
