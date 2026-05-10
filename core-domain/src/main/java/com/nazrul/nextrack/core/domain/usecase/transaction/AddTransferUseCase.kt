package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import javax.inject.Inject

class AddTransferUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val walletRepository: WalletRepository,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase
) {
    sealed class TransferResult {
        data object Success : TransferResult()
        data class InsufficientFunds(val available: Double, val required: Double) : TransferResult()
    }

    suspend operator fun invoke(
        fromWalletId: Long,
        toWalletId: Long,
        amount: Double,
        fee: Double,
        note: String
    ): TransferResult {
        val fromWallet = walletRepository.getWalletById(fromWalletId)
        val toWallet = walletRepository.getWalletById(toWalletId)

        if (fromWallet == null || toWallet == null) return TransferResult.Success

        val required = amount + fee
        if (required > fromWallet.balance) {
            return TransferResult.InsufficientFunds(fromWallet.balance, required)
        }

        // 1. Create Expense transaction for source wallet
        transactionRepository.insertTransaction(
            Transaction(
                walletId = fromWalletId,
                amount = amount,
                type = "Expense",
                category = "Transfer Out",
                fee = fee,
                note = "Transfer to ${toWallet.name}. $note",
                date = System.currentTimeMillis()
            )
        )

        // 2. Create Income transaction for destination wallet
        transactionRepository.insertTransaction(
            Transaction(
                walletId = toWalletId,
                amount = amount,
                type = "Income",
                category = "Transfer In",
                note = "Transfer from ${fromWallet.name}. $note",
                date = System.currentTimeMillis()
            )
        )

        // 3. Update source wallet balance
        walletRepository.updateWallet(fromWallet.copy(balance = fromWallet.balance - amount - fee))

        // 4. Update destination wallet balance
        walletRepository.updateWallet(toWallet.copy(balance = toWallet.balance + amount))

        // 5. Add timeline entry
        addTimelineEntryUseCase(
            title = "Wallet Transfer",
            content = "Transferred ৳$amount from ${fromWallet.name} to ${toWallet.name}${if (fee > 0) " (Fee: ৳$fee)" else ""}",
            type = "TRANSACTION"
        )
        return TransferResult.Success
    }
}
