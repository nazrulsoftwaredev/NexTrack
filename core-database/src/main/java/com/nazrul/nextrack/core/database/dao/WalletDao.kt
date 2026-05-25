package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.WalletEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WalletDao {
    @Query("SELECT * FROM wallets WHERE isDeleted = 0")
    abstract fun getAllWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets WHERE id = :id")
    abstract suspend fun getWalletById(id: Long): WalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertWallet(wallet: WalletEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertWallets(wallets: List<WalletEntity>)

    @Update
    abstract suspend fun updateWallet(wallet: WalletEntity)

    @Delete
    abstract suspend fun deleteWallet(wallet: WalletEntity)

    @Transaction
    open suspend fun upsertIfNewer(wallet: WalletEntity) {
        val localRecord = getWalletById(wallet.id)
        if (localRecord == null) {
            insertWallet(wallet)
        } else if (wallet.updatedAt >= localRecord.updatedAt) {
            if (localRecord.isDeleted && !wallet.isDeleted && localRecord.updatedAt > wallet.updatedAt) {
                return
            }
            updateWallet(wallet)
        }
    }

    @Query("UPDATE wallets SET isDeleted = 1, updatedAt = :now WHERE id = :id")
    abstract suspend fun softDeleteWallet(id: Long, now: Long = System.currentTimeMillis())

    @Query("""
        SELECT w.id, w.name,
            COALESCE(
                (SELECT SUM(CASE WHEN LOWER(t.type) = 'income' THEN t.amount - t.fee 
                                  WHEN LOWER(t.type) = 'expense' THEN -(t.amount + t.fee) 
                                  ELSE 0 END)
                 FROM transactions t WHERE t.walletId = w.id AND t.isDeleted = 0), 0
            ) + w.initialBalance as computedBalance
        FROM wallets w WHERE w.isDeleted = 0
    """)
    abstract fun getComputedBalances(): Flow<List<WalletBalanceResult>>

    @Query("""
        SELECT COALESCE(
            (SELECT SUM(CASE WHEN LOWER(t.type) = 'income' THEN t.amount - t.fee 
                              WHEN LOWER(t.type) = 'expense' THEN -(t.amount + t.fee) 
                              ELSE 0 END)
             FROM transactions t WHERE t.walletId = :walletId AND t.isDeleted = 0), 0
        ) + (SELECT initialBalance FROM wallets WHERE id = :walletId)
    """)
    abstract suspend fun getComputedBalanceForWallet(walletId: Long): Long?
}

data class WalletBalanceResult(
    val id: Long,
    val name: String,
    val computedBalance: Long
)
