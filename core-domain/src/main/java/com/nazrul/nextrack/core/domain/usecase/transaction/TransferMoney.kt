package com.nazrul.nextrack.core.domain.usecase.transaction

import com.nazrul.nextrack.core.domain.model.Transaction
import javax.inject.Inject

class TransferMoney @Inject constructor(
    private val addTransaction: AddTransaction
) {
    suspend operator fun invoke(
        fromWalletId: Long,
        toWalletId: Long,
        amount: Double,
        fee: Double = 0.0,
        note: String = ""
    ) {
        val timestamp = System.currentTimeMillis()

        // 1. Transaction OUT
        addTransaction(
            Transaction(
                walletId = fromWalletId,
                amount = amount,
                fee = fee,
                date = timestamp,
                category = "Transfer",
                note = "To Wallet: $toWalletId. $note",
                type = "TRANSFER_OUT"
            )
        )

        // 2. Transaction IN
        addTransaction(
            Transaction(
                walletId = toWalletId,
                amount = amount,
                fee = 0.0,
                date = timestamp,
                category = "Transfer",
                note = "From Wallet: $fromWalletId. $note",
                type = "TRANSFER_IN"
            )
        )
    }
}
