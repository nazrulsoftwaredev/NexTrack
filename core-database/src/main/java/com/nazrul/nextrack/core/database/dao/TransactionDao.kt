package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT SUM(amount) FROM transactions WHERE LOWER(type) = 'income' AND date BETWEEN :start AND :end")
    fun getTotalIncome(start: Long, end: Long): Flow<Double?>

    @Query("SELECT SUM(amount) FROM transactions WHERE LOWER(type) = 'expense' AND date BETWEEN :start AND :end")
    fun getTotalExpense(start: Long, end: Long): Flow<Double?>

    @Query("SELECT category, COUNT(*) as count, SUM(amount) as total FROM transactions WHERE LOWER(type) = 'expense' AND date BETWEEN :start AND :end GROUP BY category ORDER BY total DESC")
    fun getCategoryAnalytics(start: Long, end: Long): Flow<List<CategoryResult>>

    @Query("SELECT * FROM transactions WHERE walletId = :walletId ORDER BY date DESC")
    fun getTransactionsByWallet(walletId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE transactionId = :txnId AND transactionId IS NOT NULL)")
    suspend fun existsByTransactionId(txnId: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE walletId = :walletId AND amount = :amount AND date BETWEEN :dateStart AND :dateEnd AND type = :type)")
    suspend fun existsByFingerprint(walletId: Long, amount: Double, dateStart: Long, dateEnd: Long, type: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)
}

data class CategoryResult(
    val category: String,
    val count: Int,
    val total: Double
)
