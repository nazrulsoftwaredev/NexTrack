package com.nazrul.nextrack.core.domain.usecase.wallet

import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import javax.inject.Inject

class AddWalletUseCase @Inject constructor(
    private val repository: WalletRepository
) {
    suspend operator fun invoke(wallet: Wallet) {
        repository.insertWallet(wallet)
    }
}
