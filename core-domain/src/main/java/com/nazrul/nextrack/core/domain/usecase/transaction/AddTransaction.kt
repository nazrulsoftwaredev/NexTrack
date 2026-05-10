package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.service.AutomationService
import javax.inject.Inject

class AddTransaction @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val walletRepository: WalletRepository,
    private val automationService: AutomationService
) {
    suspend operator fun invoke(transaction: Transaction) {
        // 1. Save the transaction
        transactionRepository.insertTransaction(transaction)

        // 2. Update wallet balance
        val wallet = walletRepository.getWalletById(transaction.walletId)
        wallet?.let {
            val newBalance = when (transaction.type) {
                "INCOME" -> it.balance + transaction.amount - transaction.fee
                "EXPENSE" -> it.balance - transaction.amount - transaction.fee
                "TRANSFER_OUT" -> it.balance - transaction.amount - transaction.fee
                "TRANSFER_IN" -> it.balance + transaction.amount
                else -> it.balance
            }
            walletRepository.updateWallet(it.copy(balance = newBalance))
        }

        // 3. Trigger Automation
        automationService.onTransactionCreated(transaction.amount, transaction.category)
    }
}
