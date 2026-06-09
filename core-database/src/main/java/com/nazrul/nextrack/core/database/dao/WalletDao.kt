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
            COALESCE(t.computed, 0) + COALESCE(w.initialBalance, 0) as computedBalance
        FROM wallets w
        LEFT JOIN (
            SELECT walletId, 
                   SUM(CASE WHEN LOWER(type) = 'income' THEN amount - fee 
                            WHEN LOWER(type) = 'expense' THEN -(amount + fee) 
                            ELSE 0 END) as computed
            FROM transactions 
            WHERE isDeleted = 0
            GROUP BY walletId
        ) t ON w.id = t.walletId
        WHERE w.isDeleted = 0
    """)
    abstract fun getComputedBalances(): Flow<List<WalletBalanceResult>>

    @Query("""
        SELECT COALESCE(t.computed, 0) + COALESCE(w.initialBalance, 0)
        FROM wallets w
        LEFT JOIN (
            SELECT walletId, 
                   SUM(CASE WHEN LOWER(type) = 'income' THEN amount - fee 
                            WHEN LOWER(type) = 'expense' THEN -(amount + fee) 
                            ELSE 0 END) as computed
            FROM transactions 
            WHERE isDeleted = 0 AND walletId = :walletId
            GROUP BY walletId
        ) t ON w.id = t.walletId
        WHERE w.id = :walletId
    """)
    abstract suspend fun getComputedBalanceForWallet(walletId: Long): Long?
}

data class WalletBalanceResult(
    val id: Long,
    val name: String,
    val computedBalance: Long
)
