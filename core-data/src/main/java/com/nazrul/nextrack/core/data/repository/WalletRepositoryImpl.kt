package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.WalletDao
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class WalletRepositoryImpl @Inject constructor(
    private val dao: WalletDao,
    private val syncTrigger: SyncTrigger
) : WalletRepository {
    override fun getAllWallets(): Flow<List<Wallet>> {
        return combine(dao.getAllWallets(), dao.getComputedBalances()) { wallets, computed ->
            val balanceMap = computed.associateBy({ it.id }, { Money.toAmount(it.computedBalance) })
            wallets.map { entity ->
                val model = entity.toModel()
                model.copy(balance = balanceMap[entity.id] ?: model.balance)
            }
        }
    }

    override suspend fun getWalletById(id: Long): Wallet? {
        val wallet = dao.getWalletById(id)?.toModel() ?: return null
        val computed = dao.getComputedBalanceForWallet(id) ?: return wallet
        return wallet.copy(balance = Money.toAmount(computed))
    }

    override suspend fun insertWallet(wallet: Wallet): Long {
        val id = dao.insertWallet(wallet.toEntity())
        val saved = wallet.copy(id = id)
        syncTrigger.onDataChanged("wallets", id.toString(), saved.toSyncMap())
        return id
    }

    override suspend fun updateWallet(wallet: Wallet) {
        dao.updateWallet(wallet.toEntity())
        syncTrigger.onDataChanged("wallets", wallet.id.toString(), wallet.toSyncMap())
    }

    override suspend fun deleteWallet(wallet: Wallet) {
        if (wallet.isRemovable) {
            dao.softDeleteWallet(wallet.id)
            syncTrigger.onDataDeleted("wallets", wallet.id.toString())
        }
    }

    private fun Wallet.toSyncMap(): Map<String, Any?> = mapOf(
        "id" to id, "name" to name, "type" to type,
        "accountNumber" to accountNumber, "balance" to Money.toCents(balance),
        "initialBalance" to Money.toCents(initialBalance), "isDefault" to isDefault,
        "isRemovable" to isRemovable
    )
}
