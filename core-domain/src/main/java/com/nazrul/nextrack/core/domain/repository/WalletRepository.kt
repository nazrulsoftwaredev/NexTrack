package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.Wallet
import kotlinx.coroutines.flow.Flow

interface WalletRepository {
    fun getAllWallets(): Flow<List<Wallet>>
    suspend fun getWalletById(id: Long): Wallet?
    suspend fun insertWallet(wallet: Wallet): Long
    suspend fun updateWallet(wallet: Wallet)
    suspend fun deleteWallet(wallet: Wallet)
}
