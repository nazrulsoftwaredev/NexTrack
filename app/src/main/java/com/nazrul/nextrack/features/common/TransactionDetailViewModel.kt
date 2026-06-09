package com.nazrul.nextrack.features.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val networkRepository: NetworkRepository,
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _wallet = MutableStateFlow<Wallet?>(null)
    val wallet = _wallet.asStateFlow()

    private val _networkEntity = MutableStateFlow<NetworkEntity?>(null)
    val networkEntity = _networkEntity.asStateFlow()

    private val _allWallets = MutableStateFlow<List<Wallet>>(emptyList())
    val allWallets = _allWallets.asStateFlow()

    init {
        loadAllWallets()
    }

    fun loadDetails(walletId: Long, networkEntityId: Long?) {
        viewModelScope.launch {
            _wallet.value = walletRepository.getWalletById(walletId)
            _networkEntity.value = networkEntityId?.let { networkRepository.getEntityById(it) }
        }
    }

    private fun loadAllWallets() {
        viewModelScope.launch {
            walletRepository.getAllWallets().collect {
                _allWallets.value = it
            }
        }
    }

    fun confirmAsIncome(transaction: Transaction) {
        viewModelScope.launch {
            val cleanedNote = transaction.note.replace("[UNCONFIRMED_SMS]", "").trim()
            transactionRepository.updateTransaction(transaction.copy(note = cleanedNote))
        }
    }

    fun convertToTransfer(transaction: Transaction, sourceWalletId: Long) {
        viewModelScope.launch {
            // Delete the unconfirmed transaction first (restores balance)
            transactionRepository.deleteTransaction(transaction)

            // Execute the transfer (from source wallet to destination wallet)
            val cleanedNote = transaction.note.replace("[UNCONFIRMED_SMS]", "").trim()
            transactionRepository.executeTransfer(
                fromWalletId = sourceWalletId,
                toWalletId = transaction.walletId,
                amount = transaction.amount,
                fee = transaction.fee,
                note = cleanedNote.ifBlank { "Auto-reconciled from SMS" },
                date = transaction.date
            )
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            transactionRepository.deleteTransaction(transaction)
        }
    }
}
