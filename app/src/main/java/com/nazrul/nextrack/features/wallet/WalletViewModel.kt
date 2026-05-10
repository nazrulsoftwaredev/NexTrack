package com.nazrul.nextrack.features.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.usecase.transaction.GetTransactionsUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.AddWalletUseCase
import com.nazrul.nextrack.core.domain.usecase.wallet.GetWalletsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WalletStats(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val balance: Double = 0.0
)

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val getWalletsUseCase: GetWalletsUseCase,
    private val addWalletUseCase: AddWalletUseCase,
    private val getTransactionsUseCase: GetTransactionsUseCase,
    private val transactionRepository: TransactionRepository,
    private val walletRepository: WalletRepository
) : ViewModel() {

    private val _wallets = MutableStateFlow<List<Wallet>>(emptyList())
    val wallets: StateFlow<List<Wallet>> = _wallets.asStateFlow()

    private val _selectedWallet = MutableStateFlow<Wallet?>(null)
    val selectedWallet: StateFlow<Wallet?> = _selectedWallet.asStateFlow()

    private val _recentTransactions = MutableStateFlow<List<Transaction>>(emptyList())
    val recentTransactions: StateFlow<List<Transaction>> = _recentTransactions.asStateFlow()

    private val _walletStats = MutableStateFlow(WalletStats())
    val walletStats: StateFlow<WalletStats> = _walletStats.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadWallets()
    }

    private fun loadWallets() {
        _isLoading.value = true
        viewModelScope.launch {
            getWalletsUseCase().collect {
                _wallets.value = it
                if (_selectedWallet.value == null && it.isNotEmpty()) {
                    selectWallet(it.first())
                } else if (it.isEmpty()) {
                    _selectedWallet.value = null
                    _recentTransactions.value = emptyList()
                    _walletStats.value = WalletStats()
                }
                _isLoading.value = false
            }
        }
    }

    fun selectWallet(wallet: Wallet) {
        _selectedWallet.value = wallet
        loadDataForWallet(wallet.id)
    }

    private fun loadDataForWallet(walletId: Long) {
        viewModelScope.launch {
            transactionRepository.getTransactionsByWallet(walletId).collect { transactions ->
                _recentTransactions.value = transactions.take(10)
                
                val income = transactions.filter { it.type == "Income" }.sumOf { it.amount }
                val expense = transactions.filter { it.type == "Expense" }.sumOf { it.amount }
                
                _walletStats.value = WalletStats(
                    totalIncome = income,
                    totalExpense = expense,
                    balance = _selectedWallet.value?.balance ?: 0.0
                )
            }
        }
    }

    fun addWallet(name: String, type: String, accountNumber: String?, initialBalance: Double) {
        viewModelScope.launch {
            addWalletUseCase(
                Wallet(
                    name = name,
                    type = type,
                    accountNumber = accountNumber,
                    balance = initialBalance
                )
            )
        }
    }

    fun deleteWallet(wallet: Wallet) {
        viewModelScope.launch {
            walletRepository.deleteWallet(wallet)
            if (_selectedWallet.value?.id == wallet.id) {
                _selectedWallet.value = null
            }
        }
    }
}
