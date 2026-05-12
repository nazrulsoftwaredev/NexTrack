package com.nazrul.nextrack.features.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import com.nazrul.nextrack.core.automation.sms.WalletSmsImporter
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.features.wallet.data.WalletFilter
import com.nazrul.nextrack.features.wallet.data.WalletUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val transactionRepository: TransactionRepository,
    private val walletSmsImporter: WalletSmsImporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(WalletUiState(isLoading = true))
    val uiState = _uiState.asStateFlow()

    private val _filter = MutableStateFlow(WalletFilter())
    val filter = _filter.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            kotlinx.coroutines.delay(300)
            _isRefreshing.value = false
        }
    }

    init {
        viewModelScope.launch {
            walletRepository.getAllWallets().collect { wallets ->
                _uiState.update { it.copy(
                    wallets = wallets,
                    totalBalance = wallets.sumOf { w -> w.balance },
                    isLoading = false
                ) }
            }
        }

        viewModelScope.launch {
            transactionRepository.getRecentTransactions(5).collect { transactions ->
                _uiState.update { it.copy(recentTransactions = transactions) }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class, kotlinx.coroutines.FlowPreview::class)
    val transactions = _filter
        .debounce(300)
        .flatMapLatest { filter ->
        Pager(
            config = PagingConfig(pageSize = 20, prefetchDistance = 10),
            pagingSourceFactory = {
                transactionRepository.getTransactionsFilteredPaged(
                    query = filter.query.takeIf { it.isNotBlank() },
                    categories = filter.categories.toList().takeIf { it.isNotEmpty() },
                    walletIds = filter.walletIds.toList().takeIf { it.isNotEmpty() },
                    startDate = filter.dateRange?.start,
                    endDate = filter.dateRange?.end,
                    minAmount = filter.minAmount,
                    maxAmount = filter.maxAmount
                )
            }
        ).flow
    }.cachedIn(viewModelScope)

    fun updateSearchQuery(query: String) {
        _filter.update { it.copy(query = query) }
    }

    fun deleteWallet(wallet: Wallet) {
        viewModelScope.launch {
            walletRepository.deleteWallet(wallet)
        }
    }

    fun addWallet(name: String, type: String, accountNumber: String?, initialBalance: Double) {
        viewModelScope.launch {
            val id = walletRepository.insertWallet(
                Wallet(
                    name = name,
                    type = type,
                    accountNumber = accountNumber,
                    balance = initialBalance
                )
            )
            // Scan all SMS and import matching transactions for the new wallet
            val wallet = walletRepository.getWalletById(id) ?: return@launch
            walletSmsImporter.importForWallet(wallet)
        }
    }
}
