package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.WalletDao
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class WalletRepositoryImpl @Inject constructor(
    private val dao: WalletDao
) : WalletRepository {
    override fun getAllWallets(): Flow<List<Wallet>> {
        return dao.getAllWallets().map { list -> list.map { it.toModel() } }
    }

    override suspend fun getWalletById(id: Long): Wallet? {
        return dao.getWalletById(id)?.toModel()
    }

    override suspend fun insertWallet(wallet: Wallet): Long {
        return dao.insertWallet(wallet.toEntity())
    }

    override suspend fun updateWallet(wallet: Wallet) {
        dao.updateWallet(wallet.toEntity())
    }

    override suspend fun deleteWallet(wallet: Wallet) {
        if (wallet.isRemovable) {
            dao.deleteWallet(wallet.toEntity())
        }
    }
}
