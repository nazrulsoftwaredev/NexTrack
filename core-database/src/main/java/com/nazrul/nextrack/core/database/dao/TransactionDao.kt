package com.nazrul.nextrack.core.database.dao

import androidx.paging.PagingSource
import androidx.room.*
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import com.nazrul.nextrack.core.database.entity.TransactionEntity
import com.nazrul.nextrack.core.database.entity.WalletEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TransactionDao {
    @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY date DESC")
    abstract fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY date DESC")
    abstract fun getAllTransactionsPaged(): PagingSource<Int, TransactionEntity>

    @Query("""
        SELECT SUM(t.amount) FROM transactions t
        INNER JOIN wallets w ON t.walletId = w.id
        WHERE t.type IN ('Income', 'income') 
        AND t.date BETWEEN :start AND :end
        AND w.type IN ('Physical', 'Mobile Banking')
        AND t.category NOT IN ('Transfer In', 'Transfer Out')
        AND t.isDeleted = 0
    """)
    abstract fun getTotalIncome(start: Long, end: Long): Flow<Long?>

    @Query("""
        SELECT SUM(t.amount) FROM transactions t
        INNER JOIN wallets w ON t.walletId = w.id
        WHERE t.type IN ('Expense', 'expense') 
        AND t.date BETWEEN :start AND :end
        AND w.type IN ('Physical', 'Mobile Banking')
        AND t.category NOT IN ('Transfer In', 'Transfer Out')
        AND t.isDeleted = 0
    """)
    abstract fun getTotalExpense(start: Long, end: Long): Flow<Long?>

    @Query("""
        SELECT t.category, COUNT(*) as count, SUM(t.amount) as total 
        FROM transactions t
        INNER JOIN wallets w ON t.walletId = w.id
        WHERE t.type IN ('Expense', 'expense') 
        AND t.date BETWEEN :start AND :end 
        AND w.type IN ('Physical', 'Mobile Banking')
        AND t.category NOT IN ('Transfer In', 'Transfer Out')
        AND t.isDeleted = 0
        GROUP BY t.category ORDER BY total DESC
    """)
    abstract fun getCategoryAnalytics(start: Long, end: Long): Flow<List<CategoryResult>>

    @Query("SELECT * FROM transactions WHERE walletId = :walletId AND isDeleted = 0 ORDER BY date DESC LIMIT :limit")
    abstract fun getRecentTransactionsByWallet(walletId: Long, limit: Int): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE walletId = :walletId AND isDeleted = 0 ORDER BY date DESC")
    abstract fun getTransactionsByWalletPaged(walletId: Long): PagingSource<Int, TransactionEntity>

    @Query("SELECT * FROM transactions WHERE networkEntityId = :networkEntityId AND isDeleted = 0 ORDER BY date DESC")
    abstract fun getTransactionsByNetworkEntity(networkEntityId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE workLogId = :workLogId AND isDeleted = 0 ORDER BY date DESC")
    abstract fun getTransactionsByWorkLog(workLogId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE workLogId = :workLogId AND isDeleted = 0")
    abstract suspend fun getTransactionsByWorkLogList(workLogId: Long): List<TransactionEntity>

    @Query("UPDATE transactions SET isDeleted = 1, updatedAt = :now WHERE workLogId = :workLogId")
    abstract suspend fun softDeleteByWorkLogId(workLogId: Long, now: Long = System.currentTimeMillis())

    @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY date DESC LIMIT :limit")
    abstract fun getRecentTransactions(limit: Int): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY id DESC LIMIT :limit")
    abstract suspend fun getRecentTransactionsList(limit: Int): List<TransactionEntity>

    @RawQuery(observedEntities = [TransactionEntity::class])
    abstract fun getTransactionsFilteredPagedRaw(
        query: SupportSQLiteQuery
    ): PagingSource<Int, TransactionEntity>

    fun getTransactionsFilteredPaged(
        query: String? = null,
        categories: List<String>? = null,
        types: List<String>? = null,
        walletIds: List<Long>? = null,
        startDate: Long? = null,
        endDate: Long? = null,
        minAmount: Long? = null,
        maxAmount: Long? = null,
        sortBy: String = "DATE",
        sortOrder: String = "DESC"
    ): PagingSource<Int, TransactionEntity> {
        val sb = StringBuilder("SELECT * FROM transactions WHERE isDeleted = 0")
        val args = mutableListOf<Any>()

        if (!walletIds.isNullOrEmpty()) {
            sb.append(" AND walletId IN (${walletIds.joinToString(",") { "?" }})")
            args.addAll(walletIds)
        }
        if (!categories.isNullOrEmpty()) {
            sb.append(" AND category IN (${categories.joinToString(",") { "?" }})")
            args.addAll(categories)
        }
        if (!types.isNullOrEmpty()) {
            sb.append(" AND type IN (${types.joinToString(",") { "?" }})")
            args.addAll(types)
        }
        if (!query.isNullOrBlank()) {
            sb.append(" AND (note LIKE ? OR category LIKE ? OR merchant LIKE ?)")
            val like = "%$query%"
            args.addAll(listOf(like, like, like))
        }
        if (startDate != null) {
            sb.append(" AND date >= ?")
            args.add(startDate)
        }
        if (endDate != null) {
            sb.append(" AND date <= ?")
            args.add(endDate)
        }
        if (minAmount != null) {
            sb.append(" AND amount >= ?")
            args.add(minAmount)
        }
        if (maxAmount != null) {
            sb.append(" AND amount <= ?")
            args.add(maxAmount)
        }

        val validSort = if (sortBy in listOf("DATE", "AMOUNT", "CATEGORY")) sortBy else "DATE"
        val validOrder = if (sortOrder == "ASC") "ASC" else "DESC"
        val col = when (validSort) {
            "AMOUNT" -> "amount"
            "CATEGORY" -> "category"
            else -> "date"
        }
        sb.append(" ORDER BY $col $validOrder")

        return getTransactionsFilteredPagedRaw(
            SimpleSQLiteQuery(
                sb.toString(),
                args.toTypedArray()
            )
        )
    }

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
    abstract suspend fun existsByFingerprint(walletId: Long, amount: Long, dateStart: Long, dateEnd: Long, type: String): Boolean

    @Query("SELECT transactionId FROM transactions WHERE transactionId IS NOT NULL ORDER BY date DESC LIMIT :limit")
    abstract suspend fun getRecentTransactionIds(limit: Int): List<String>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    abstract suspend fun getTransactionByIdRaw(id: Long): TransactionEntity?

    @Transaction
    open suspend fun upsertIfNewer(transaction: TransactionEntity) {
        val localRecord = getTransactionByIdRaw(transaction.id)
        if (localRecord == null) {
            insertTransaction(transaction)
        } else if (transaction.updatedAt >= localRecord.updatedAt) {
            if (localRecord.isDeleted && !transaction.isDeleted && localRecord.updatedAt > transaction.updatedAt) {
                return
            }
            updateTransaction(transaction)
        }
    }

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

    @Query("""
        SELECT COALESCE(
            (SELECT SUM(CASE WHEN LOWER(t.type) = 'income' THEN t.amount - t.fee 
                              WHEN LOWER(t.type) = 'expense' THEN -(t.amount + t.fee) 
                              ELSE 0 END)
             FROM transactions t WHERE t.walletId = :walletId), 0
        ) + (SELECT COALESCE(initialBalance, 0) FROM wallets WHERE id = :walletId)
    """)
    protected abstract suspend fun getComputedBalance(walletId: Long): Long

    @Query("SELECT * FROM wallets WHERE id = :id")
    abstract suspend fun getWalletEntityById(id: Long): WalletEntity?

    @Update
    abstract suspend fun updateWallet(wallet: WalletEntity)

    @Transaction
    open suspend fun insertTransactionWithBalanceUpdate(transaction: TransactionEntity): Long {
        val wallet = getWalletById(transaction.walletId) ?: return -1L
        
        val newBalance = if (transaction.type.equals("Income", ignoreCase = true)) {
            wallet.balance + transaction.amount - transaction.fee
        } else {
            wallet.balance - transaction.amount - transaction.fee
        }
        
        val updatedTransaction = transaction.copy(balanceAfter = newBalance)
        val id = insertTransaction(updatedTransaction)
        
        updateWallet(wallet.copy(balance = newBalance, updatedAt = System.currentTimeMillis()))
        
        return id
    }

    @Transaction
    open suspend fun executeTransfer(
        fromWalletId: Long,
        toWalletId: Long,
        amount: Long,
        fee: Long,
        note: String,
        date: Long
    ) {
        val fromWallet = getWalletById(fromWalletId) ?: throw Exception("Source wallet not found")
        val toWallet = getWalletById(toWalletId) ?: throw Exception("Destination wallet not found")

        val newFromBalance = fromWallet.balance - amount - fee
        val newToBalance = toWallet.balance + amount

        if (newFromBalance < 0) {
            throw Exception("Insufficient funds in source wallet")
        }

        insertTransaction(
            TransactionEntity(
                walletId = fromWalletId,
                amount = amount,
                type = "Expense",
                category = "Transfer Out",
                fee = fee,
                balanceAfter = newFromBalance,
                note = "Transfer to ${toWallet.name}. $note",
                date = date
            )
        )

        insertTransaction(
            TransactionEntity(
                walletId = toWalletId,
                amount = amount,
                type = "Income",
                category = "Transfer In",
                balanceAfter = newToBalance,
                note = "Transfer from ${fromWallet.name}. $note",
                date = date
            )
        )

        updateWallet(fromWallet.copy(balance = newFromBalance, updatedAt = System.currentTimeMillis()))
        updateWallet(toWallet.copy(balance = newToBalance, updatedAt = System.currentTimeMillis()))
    }

    @Query("""
        SELECT SUM(CASE WHEN t.type IN ('Income', 'income') THEN t.amount ELSE 0 END) as income,
               SUM(CASE WHEN t.type IN ('Expense', 'expense') THEN t.amount ELSE 0 END) as expense
        FROM transactions t
        INNER JOIN wallets w ON t.walletId = w.id
        WHERE t.date BETWEEN :start AND :end
        AND w.type IN ('Physical', 'Mobile Banking')
        AND t.category NOT IN ('Transfer In', 'Transfer Out')
        AND t.isDeleted = 0
    """)
    abstract fun getDashboardSummary(start: Long, end: Long): Flow<DashboardSummaryResult>

    @Query("""
        SELECT strftime('%d/%m', t.date/1000, 'unixepoch') as label,
               SUM(t.amount) as amount,
               MIN(t.date) as date
        FROM transactions t
        INNER JOIN wallets w ON t.walletId = w.id
        WHERE t.type IN ('Income', 'income') AND t.date BETWEEN :start AND :end
        AND w.type IN ('Physical', 'Mobile Banking')
        AND t.category NOT IN ('Transfer In', 'Transfer Out')
        AND t.isDeleted = 0
        GROUP BY strftime('%d/%m', t.date/1000, 'unixepoch')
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
        AND category NOT IN ('Transfer In', 'Transfer Out')
        AND isDeleted = 0
    """)
    abstract fun getWalletAnalytics(walletId: Long, startDate: Long?, endDate: Long?): Flow<WalletAnalyticsResult>

    @Query("""
        SELECT strftime('%m/%Y', date/1000, 'unixepoch') as monthYear,
               COUNT(*) as count,
               SUM(CASE WHEN type IN ('Income', 'income') THEN amount ELSE -amount END) as netAmount
        FROM transactions 
        WHERE walletId = :walletId
        AND isDeleted = 0
        GROUP BY strftime('%m/%Y', date/1000, 'unixepoch')
        ORDER BY MIN(date) DESC
    """)
    abstract fun getMonthlySummaries(walletId: Long): Flow<List<MonthlySummary>>

    @Query("""
        SELECT strftime('%d/%m', t.date/1000, 'unixepoch') as label,
               SUM(CASE WHEN t.type IN ('Income', 'income') THEN t.amount ELSE 0 END) as income,
               SUM(CASE WHEN t.type IN ('Expense', 'expense') THEN t.amount ELSE 0 END) as expense,
               MIN(t.date) as date
        FROM transactions t
        INNER JOIN wallets w ON t.walletId = w.id
        WHERE t.date BETWEEN :start AND :end
        AND w.type IN ('Physical', 'Mobile Banking')
        AND t.category NOT IN ('Transfer In', 'Transfer Out')
        AND t.isDeleted = 0
        GROUP BY strftime('%Y-%m-%d', t.date/1000, 'unixepoch')
        ORDER BY date ASC
    """)
    abstract fun getDailyTrend(start: Long, end: Long): Flow<List<DailyTrendResult>>

}

data class WalletAnalyticsResult(
    val totalIncome: Long?,
    val totalExpense: Long?,
    val transactionCount: Int,
    val highestExpense: Long?
)

data class MonthlySummary(
    val monthYear: String,
    val count: Int,
    val netAmount: Long
)

data class CategoryResult(
    val category: String,
    val count: Int,
    val total: Long
)

data class DashboardSummaryResult(
    val income: Long,
    val expense: Long
)

data class IncomeTrendResult(
    val label: String,
    val amount: Long,
    val date: Long
)

data class DailyTrendResult(
    val label: String,
    val income: Long,
    val expense: Long,
    val date: Long
)
