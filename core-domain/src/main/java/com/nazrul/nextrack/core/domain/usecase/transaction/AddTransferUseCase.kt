package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.common.result.NexException
import com.nazrul.nextrack.core.common.result.NexResult
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import javax.inject.Inject

class AddTransferUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val walletRepository: WalletRepository,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase
) {
    suspend operator fun invoke(
        fromWalletId: Long,
        toWalletId: Long,
        amount: Double,
        fee: Double,
        note: String
    ): NexResult<Unit> = try {
        val fromWallet = walletRepository.getWalletById(fromWalletId)
            ?: throw NexException.NotFoundException("Source wallet not found")
        val toWallet = walletRepository.getWalletById(toWalletId)
            ?: throw NexException.NotFoundException("Destination wallet not found")

        val required = amount + fee
        if (required > fromWallet.balance) {
            NexResult.Error(NexException.InsufficientFundsException(fromWallet.balance, required))
        } else {
            val timestamp = System.currentTimeMillis()
            
            // Atomic transfer operation in DB
            val txnId = transactionRepository.executeTransfer(
                fromWalletId = fromWalletId,
                toWalletId = toWalletId,
                amount = amount,
                fee = fee,
                note = note,
                date = timestamp
            )

            // Add timeline entry
            addTimelineEntryUseCase(
                title = "Wallet Transfer",
                content = "Transferred ৳$amount from ${fromWallet.name} to ${toWallet.name}${if (fee > 0) " (Fee: ৳$fee)" else ""}",
                type = "TRANSFER",
                linkedId = txnId
            )
            NexResult.Success(Unit)
        }
    } catch (e: NexException) {
        NexResult.Error(e)
    } catch (e: Exception) {
        NexResult.Error(NexException.DatabaseException("Transfer failed", e))
    }
}
