package com.nazrul.nextrack.features.transfer

import com.nazrul.nextrack.core.domain.model.Wallet
import kotlin.math.roundToInt

object TransferFeeCalculator {
    private const val BKASH_TO_BANK_STANDARD_RATE = 0.0125
    private const val BKASH_TO_BANK_NPSB_RATE = 0.0085

    fun isBkashToBank(fromWallet: Wallet?, toWallet: Wallet?): Boolean {
        if (fromWallet == null || toWallet == null) return false
        return isBkashWallet(fromWallet) && isBankWallet(toWallet)
    }

    fun calculateFee(amount: Double, method: TransferMethod?): Double? {
        if (method == null || amount <= 0.0) return null
        val rate = when (method) {
            TransferMethod.BKASH_TO_BANK_STANDARD -> BKASH_TO_BANK_STANDARD_RATE
            TransferMethod.BKASH_TO_BANK_NPSB -> BKASH_TO_BANK_NPSB_RATE
        }
        return roundToTwoDecimals(amount * rate)
    }

    private fun isBkashWallet(wallet: Wallet): Boolean {
        return wallet.name.contains("bkash", ignoreCase = true)
    }

    private fun isBankWallet(wallet: Wallet): Boolean {
        return wallet.type.equals("Bank", ignoreCase = true) ||
            wallet.name.contains("bank", ignoreCase = true) ||
            wallet.name.contains("dbbl", ignoreCase = true) ||
            wallet.name.contains("brac", ignoreCase = true)
    }

    private fun roundToTwoDecimals(value: Double): Double {
        return (value * 100).roundToInt() / 100.0
    }
}

enum class TransferMethod(val label: String) {
    BKASH_TO_BANK_STANDARD("bKash to Bank"),
    BKASH_TO_BANK_NPSB("NPSB")
}

