package com.nazrul.nextrack.features.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.usecase.network.GetNetworkEntitiesUseCase
import com.nazrul.nextrack.core.domain.usecase.transaction.AddTransactionUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import kotlinx.coroutines.launch

@HiltViewModel
class TransactionViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val getWalletsUseCase: GetWalletsUseCase,
    private val getNetworkEntitiesUseCase: GetNetworkEntitiesUseCase,
    private val itemRepository: com.nazrul.nextrack.core.domain.repository.ItemRepository,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    val transactions: Flow<PagingData<Transaction>> = Pager(
        config = PagingConfig(pageSize = 20, enablePlaceholders = false),
        pagingSourceFactory = { transactionRepository.getAllTransactionsPaged() }
    ).flow.cachedIn(viewModelScope)

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _wallets = MutableStateFlow<List<Wallet>>(emptyList())
    val wallets: StateFlow<List<Wallet>> = _wallets.asStateFlow()

    private val _networkEntities = MutableStateFlow<List<NetworkEntity>>(emptyList())
    val networkEntities: StateFlow<List<NetworkEntity>> = _networkEntities.asStateFlow()

    val items: StateFlow<List<com.nazrul.nextrack.core.domain.model.Item>> = itemRepository.getAllItems()
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch { syncOrchestrator.syncTransactions() }
        loadData()
    }

    private fun loadData() {
        _isLoading.value = false // Paging handles its own loading state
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
        if (amount <= 0) return
        val finalCategory = if (type == "Income" && category.isBlank()) "Income" else category
        viewModelScope.launch {
            val result = addTransactionUseCase(
                Transaction(
                    walletId = walletId,
                    amount = amount,
                    type = type,
                    category = finalCategory,
                    note = note,
                    date = System.currentTimeMillis()
                )
            )
            when (result) {
                is com.nazrul.nextrack.core.common.result.NexResult.Success -> {
                    com.nazrul.nextrack.core.ui.components.ToastChannel.show(
                        "$type added • ৳$amount",
                        if (type == "Income") com.nazrul.nextrack.core.ui.components.ToastType.INCOME
                        else com.nazrul.nextrack.core.ui.components.ToastType.EXPENSE
                    )
                }
                is com.nazrul.nextrack.core.common.result.NexResult.Error -> {
                    com.nazrul.nextrack.core.ui.components.ToastChannel.error(result.exception.message ?: "Failed to add transaction")
                }
                is com.nazrul.nextrack.core.common.result.NexResult.Loading -> { /* no-op */ }
            }
        }
    }
}
