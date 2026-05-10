package com.nazrul.nextrack.core.domain.usecase.wallet

import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetWalletsUseCase @Inject constructor(
    private val repository: WalletRepository
) {
    operator fun invoke(): Flow<List<Wallet>> {
        return repository.getAllWallets()
    }
}
