package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import javax.inject.Inject

class AddTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val walletRepository: WalletRepository,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase
) {
    suspend operator fun invoke(transaction: Transaction) {
        transactionRepository.insertTransaction(transaction)
        
        // Update wallet balance automatically
        val wallet = walletRepository.getWalletById(transaction.walletId)
        if (wallet != null) {
            val newBalance = when (transaction.type) {
                "Income" -> wallet.balance + transaction.amount - transaction.fee
                "Expense" -> wallet.balance - transaction.amount - transaction.fee
                else -> wallet.balance // Transfers handled separately usually
            }
            walletRepository.updateWallet(wallet.copy(balance = newBalance))

            // Add to timeline
            val transactionReference = transaction.transactionId?.takeIf { it.isNotBlank() }
            addTimelineEntryUseCase(
                title = "${transaction.type}: ${transaction.category}",
                content = buildString {
                    append("Amount: ৳${transaction.amount}")
                    if (transaction.note.isNotBlank()) {
                        append(" - ${transaction.note}")
                    }
                    if (transactionReference != null) {
                        append(" - Txn ID: $transactionReference")
                    }
                },
                type = "TRANSACTION"
            )
        }
    }
}
