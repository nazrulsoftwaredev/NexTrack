package com.nazrul.nextrack.core.database.dao

import androidx.paging.PagingSource
import androidx.room.*
import com.nazrul.nextrack.core.database.entity.TransactionEntity
import com.nazrul.nextrack.core.database.entity.WalletEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    abstract fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    abstract fun getAllTransactionsPaged(): PagingSource<Int, TransactionEntity>

    @Query("SELECT SUM(amount) FROM transactions WHERE type IN ('Income', 'income') AND date BETWEEN :start AND :end")
    abstract fun getTotalIncome(start: Long, end: Long): Flow<Double?>

    @Query("SELECT SUM(amount) FROM transactions WHERE type IN ('Expense', 'expense') AND date BETWEEN :start AND :end")
    abstract fun getTotalExpense(start: Long, end: Long): Flow<Double?>

    @Query("SELECT category, COUNT(*) as count, SUM(amount) as total FROM transactions WHERE type IN ('Expense', 'expense') AND date BETWEEN :start AND :end GROUP BY category ORDER BY total DESC")
    abstract fun getCategoryAnalytics(start: Long, end: Long): Flow<List<CategoryResult>>

    @Query("SELECT * FROM transactions WHERE walletId = :walletId ORDER BY date DESC LIMIT :limit")
    abstract fun getRecentTransactionsByWallet(walletId: Long, limit: Int): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE workLogId = :workLogId ORDER BY date DESC")
    abstract fun getTransactionsByWorkLog(workLogId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY date DESC LIMIT :limit")
    abstract fun getRecentTransactions(limit: Int): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY id DESC LIMIT :limit")
    abstract suspend fun getRecentTransactionsList(limit: Int): List<TransactionEntity>

    @Query("""
        SELECT * FROM transactions 
        WHERE (:walletIds IS NULL OR walletId IN (:walletIds))
        AND (:categories IS NULL OR category IN (:categories))
        AND (:types IS NULL OR type IN (:types))
        AND (:query IS NULL OR note LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR merchant LIKE '%' || :query || '%')
        AND (:startDate IS NULL OR date >= :startDate)
        AND (:endDate IS NULL OR date <= :endDate)
        AND (:minAmount IS NULL OR amount >= :minAmount)
        AND (:maxAmount IS NULL OR amount <= :maxAmount)
        ORDER BY 
            CASE WHEN :sortBy = 'DATE' AND :sortOrder = 'DESC' THEN date END DESC,
            CASE WHEN :sortBy = 'DATE' AND :sortOrder = 'ASC' THEN date END ASC,
            CASE WHEN :sortBy = 'AMOUNT' AND :sortOrder = 'DESC' THEN amount END DESC,
            CASE WHEN :sortBy = 'AMOUNT' AND :sortOrder = 'ASC' THEN amount END ASC,
            CASE WHEN :sortBy = 'CATEGORY' AND :sortOrder = 'ASC' THEN category END ASC,
            CASE WHEN :sortBy = 'CATEGORY' AND :sortOrder = 'DESC' THEN category END DESC,
            date DESC
    """)
    abstract fun getTransactionsFilteredPaged(
        query: String? = null,
        categories: List<String>? = null,
        types: List<String>? = null,
        walletIds: List<Long>? = null,
        startDate: Long? = null,
        endDate: Long? = null,
        minAmount: Double? = null,
        maxAmount: Double? = null,
        sortBy: String = "DATE",
        sortOrder: String = "DESC"
    ): PagingSource<Int, TransactionEntity>

    @Query("""
        SELECT transactions.* FROM transactions
        JOIN transactions_fts ON transactions.rowid = transactions_fts.rowid
        WHERE transactions_fts MATCH :query
        ORDER BY transactions.date DESC
    """)
    abstract fun searchTransactionsFts(query: String): PagingSource<Int, TransactionEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE transactionId = :txnId AND transactionId IS NOT NULL)")
    abstract suspend fun existsByTransactionId(txnId: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE walletId = :walletId AND amount = :amount AND date BETWEEN :dateStart AND :dateEnd AND type = :type)")
    abstract suspend fun existsByFingerprint(walletId: Long, amount: Double, dateStart: Long, dateEnd: Long, type: String): Boolean

    @Query("SELECT transactionId FROM transactions WHERE transactionId IS NOT NULL ORDER BY date DESC LIMIT :limit")
    abstract suspend fun getRecentTransactionIds(limit: Int): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertTransactions(transactions: List<TransactionEntity>): List<Long>

    @Update
    abstract suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    abstract suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("SELECT * FROM wallets WHERE id = :id")
    protected abstract suspend fun getWalletById(id: Long): WalletEntity?

    @Query("SELECT * FROM wallets WHERE id = :id")
    abstract suspend fun getWalletEntityById(id: Long): WalletEntity?

    @Update
    abstract suspend fun updateWallet(wallet: WalletEntity)

    @Transaction
    open suspend fun insertTransactionWithBalanceUpdate(transaction: TransactionEntity): Long {
        val wallet = getWalletById(transaction.walletId) ?: return -1L
        val newBalance = when (transaction.type.lowercase()) {
            "income" -> wallet.balance + transaction.amount - transaction.fee
            "expense" -> wallet.balance - transaction.amount - transaction.fee
            else -> wallet.balance
        }
        val id = insertTransaction(transaction)
        updateWallet(wallet.copy(balance = newBalance))
        return id
    }

    @Transaction
    open suspend fun executeTransfer(
        fromWalletId: Long,
        toWalletId: Long,
        amount: Double,
        fee: Double,
        note: String,
        date: Long
    ) {
        val fromWallet = getWalletById(fromWalletId) ?: throw Exception("Source wallet not found")
        val toWallet = getWalletById(toWalletId) ?: throw Exception("Destination wallet not found")

        if (fromWallet.balance < (amount + fee)) {
            throw Exception("Insufficient funds in source wallet")
        }

        // 1. Create Expense transaction for source wallet
        insertTransaction(
            TransactionEntity(
                walletId = fromWalletId,
                amount = amount,
                type = "Expense",
                category = "Transfer Out",
                fee = fee,
                note = "Transfer to ${toWallet.name}. $note",
                date = date
            )
        )

        // 2. Create Income transaction for destination wallet
        insertTransaction(
            TransactionEntity(
                walletId = toWalletId,
                amount = amount,
                type = "Income",
                category = "Transfer In",
                note = "Transfer from ${fromWallet.name}. $note",
                date = date
            )
        )

        // 3. Update source wallet balance
        updateWallet(fromWallet.copy(balance = fromWallet.balance - amount - fee))

        // 4. Update destination wallet balance
        updateWallet(toWallet.copy(balance = toWallet.balance + amount))
    }

    @Query("""
        SELECT SUM(CASE WHEN type IN ('Income', 'income') THEN amount ELSE 0 END) as income,
               SUM(CASE WHEN type IN ('Expense', 'expense') THEN amount ELSE 0 END) as expense
        FROM transactions 
        WHERE date BETWEEN :start AND :end
    """)
    abstract fun getDashboardSummary(start: Long, end: Long): Flow<DashboardSummaryResult>

    @Query("""
        SELECT strftime('%d/%m', date/1000, 'unixepoch') as label,
               SUM(amount) as amount,
               MIN(date) as date
        FROM transactions 
        WHERE type IN ('Income', 'income') AND date BETWEEN :start AND :end
        GROUP BY strftime('%d/%m', date/1000, 'unixepoch')
        ORDER BY date ASC
    """)
    abstract fun getIncomeTrendByDay(start: Long, end: Long): Flow<List<IncomeTrendResult>>

    @Query("""
        SELECT 
            SUM(CASE WHEN type IN ('Income', 'income') THEN amount ELSE 0 END) as totalIncome,
            SUM(CASE WHEN type IN ('Expense', 'expense') THEN amount ELSE 0 END) as totalExpense,
            COUNT(*) as transactionCount,
            MAX(CASE WHEN type IN ('Expense', 'expense') THEN amount ELSE 0 END) as highestExpense
        FROM transactions 
        WHERE walletId = :walletId
        AND (:startDate IS NULL OR date >= :startDate)
        AND (:endDate IS NULL OR date <= :endDate)
    """)
    abstract fun getWalletAnalytics(walletId: Long, startDate: Long?, endDate: Long?): Flow<WalletAnalyticsResult>

    @Query("""
        SELECT strftime('%m/%Y', date/1000, 'unixepoch') as monthYear,
               COUNT(*) as count,
               SUM(CASE WHEN type IN ('Income', 'income') THEN amount ELSE -amount END) as netAmount
        FROM transactions 
        WHERE walletId = :walletId
        GROUP BY strftime('%m/%Y', date/1000, 'unixepoch')
        ORDER BY MIN(date) DESC
    """)
    abstract fun getMonthlySummaries(walletId: Long): Flow<List<MonthlySummary>>

    @Query("""
        SELECT strftime('%d/%m', date/1000, 'unixepoch') as label,
               SUM(CASE WHEN type IN ('Income', 'income') THEN amount ELSE 0 END) as income,
               SUM(CASE WHEN type IN ('Expense', 'expense') THEN amount ELSE 0 END) as expense,
               MIN(date) as date
        FROM transactions 
        WHERE date BETWEEN :start AND :end
        GROUP BY strftime('%Y-%m-%d', date/1000, 'unixepoch')
        ORDER BY date ASC
    """)
    abstract fun getDailyTrend(start: Long, end: Long): Flow<List<DailyTrendResult>>

}

data class WalletAnalyticsResult(
    val totalIncome: Double?,
    val totalExpense: Double?,
    val transactionCount: Int,
    val highestExpense: Double?
)

data class MonthlySummary(
    val monthYear: String, // MM/YYYY
    val count: Int,
    val netAmount: Double
)

data class CategoryResult(
    val category: String,
    val count: Int,
    val total: Double
)

data class DashboardSummaryResult(
    val income: Double,
    val expense: Double
)

data class IncomeTrendResult(
    val label: String,
    val amount: Double,
    val date: Long
)

data class DailyTrendResult(
    val label: String,
    val income: Double,
    val expense: Double,
    val date: Long
)