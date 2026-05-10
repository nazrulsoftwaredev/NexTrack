package com.nazrul.nextrack.features.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransactionUseCase
import com.nazrul.nextrack.core.domain.usecase.transaction.GetTransactionsUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TransactionViewModel @Inject constructor(
    private val getTransactionsUseCase: GetTransactionsUseCase,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val getWalletsUseCase: GetWalletsUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase
) : ViewModel() {

    private val _transactions = MutableStateFlow<List<Transaction>>(emptyList())
    val transactions: StateFlow<List<Transaction>> = _transactions.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _wallets = MutableStateFlow<List<Wallet>>(emptyList())
    val wallets: StateFlow<List<Wallet>> = _wallets.asStateFlow()

    private val _networkEntities = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val networkEntities: StateFlow<List<NetworkEntity>> = _networkEntities.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        _isLoading.value = true
        viewModelScope.launch {
            getTransactionsUseCase().collect {
                _transactions.value = it.sortedByDescending { tx -> tx.date }
                _isLoading.value = false
            }
        }
        viewModelScope.launch {
            getWalletsUseCase().collect {
                _wallets.value = it
            }
        }
        viewModelScope.launch {
            getNetworkEntitiesUseCase().collect {
                _networkEntities.value = it
            }
        }
    }

    fun addTransaction(
        walletId: Long,
        amount: Double,
        type: String,
        category: String,
        note: String = ""
    ) {
        viewModelScope.launch {
            addTransactionUseCase(
                Transaction(
                    walletId = walletId,
                    amount = amount,
                    type = type,
                    category = category,
                    note = note,
                    date = System.currentTimeMillis()
                )
            )
        }
    }
}
