package com.nazrul.nextrack.features.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import com.nazrul.nextrack.core.automation.reconciliation.ReconciliationScheduler
import com.nazrul.nextrack.core.automation.sms.WalletSmsImporter
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import com.nazrul.nextrack.features.wallet.data.WalletFilter
import com.nazrul.nextrack.features.wallet.data.WalletUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, kotlinx.coroutines.FlowPreview::class)
@HiltViewModel
class WalletViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val transactionRepository: TransactionRepository,
    private val walletSmsImporter: WalletSmsImporter,
    private val reconciliationScheduler: ReconciliationScheduler,
    private val syncOrchestrator: SyncOrchestrator
) : ViewModel() {

    private val _filter = MutableStateFlow(WalletFilter())
    val filter = _filter.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    val uiState: StateFlow<WalletUiState> = combine(
        walletRepository.getAllWallets(),
        transactionRepository.getRecentTransactions(5)
    ) { wallets, transactions ->
        WalletUiState(
            wallets = wallets,
            totalBalance = wallets
                .filter { it.type == "Physical" || it.type == "Mobile Banking" }
                .sumOf { it.balance },
            recentTransactions = transactions,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WalletUiState(isLoading = true))

    val transactions = _filter
        .debounce(150)
        .flatMapLatest { filter ->
            val isTransferFilter = filter.transactionTypes.any { it.equals("Transfer", ignoreCase = true) }
            Pager(
                config = PagingConfig(pageSize = 30, prefetchDistance = 15, initialLoadSize = 60),
                pagingSourceFactory = {
                    transactionRepository.getTransactionsFilteredPaged(
                        query = filter.query.takeIf { it.isNotBlank() },
                        categories = if (isTransferFilter) listOf("Transfer In", "Transfer Out")
                        else filter.categories.toList().takeIf { it.isNotEmpty() },
                        types = if (isTransferFilter) null
                        else filter.transactionTypes.toList().takeIf { it.isNotEmpty() },
                        walletIds = filter.walletIds.toList().takeIf { it.isNotEmpty() },
                        startDate = filter.startDate,
                        endDate = filter.endDate,
                        minAmount = filter.minAmount,
                        maxAmount = filter.maxAmount
                    )
                }
            ).flow
        }
        .cachedIn(viewModelScope)

    init {
        viewModelScope.launch { syncOrchestrator.syncWallets() }
    }

    fun refresh() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            runCatching { syncOrchestrator.forceSync(setOf("wallets", "transactions")) }
            delay(300)
            _isRefreshing.value = false
        }
    }

    fun updateSearchQuery(query: String) { _filter.update { it.copy(query = query) } }
    fun setTypeFilter(types: Set<String>) { _filter.update { it.copy(transactionTypes = types) } }
    fun setDateRange(start: Long?, end: Long?) { _filter.update { it.copy(startDate = start, endDate = end) } }

    fun deleteWallet(wallet: Wallet) {
        viewModelScope.launch {
            val hasTxn = transactionRepository.getTransactionsByWallet(wallet.id, limit = 1).first().isNotEmpty()
            if (hasTxn) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Cannot delete wallet with transactions")
            } else {
                walletRepository.deleteWallet(wallet)
                com.nazrul.nextrack.core.ui.components.ToastChannel.delete("Wallet deleted")
            }
        }
    }

    fun updateWallet(wallet: Wallet) {
        viewModelScope.launch {
            walletRepository.updateWallet(wallet)
            com.nazrul.nextrack.core.ui.components.ToastChannel.success("Wallet updated")
        }
    }

    fun addWallet(name: String, type: String, accountNumber: String?, initialBalance: Double) {
        viewModelScope.launch {
            try {
                val id = walletRepository.insertWallet(
                    Wallet(name = name, type = type, accountNumber = accountNumber,
                        balance = initialBalance, initialBalance = initialBalance,
                        isRemovable = type != "Physical")
                )
                val wallet = walletRepository.getWalletById(id) ?: return@launch
                val imported = walletSmsImporter.importForWallet(wallet)
                if (imported > 0) reconciliationScheduler.reconcileNow()
                com.nazrul.nextrack.core.ui.components.ToastChannel.success("Wallet added • $name")
            } catch (e: android.database.sqlite.SQLiteFullException) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Device storage is full. Please free up space.")
            } catch (e: Exception) {
                com.nazrul.nextrack.core.ui.components.ToastChannel.error("Failed to add wallet: ${e.message}")
            }
        }
    }
}
