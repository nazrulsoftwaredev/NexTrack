package com.nazrul.nextrack.core.domain.repository

import androidx.paging.PagingSource
import com.nazrul.nextrack.core.domain.model.CategoryAnalytics
import com.nazrul.nextrack.core.domain.model.DashboardSummary
import com.nazrul.nextrack.core.domain.model.IncomePoint
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.MonthlySummary
import com.nazrul.nextrack.core.domain.model.TrendPoint
import com.nazrul.nextrack.core.domain.model.WalletAnalytics
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun getAllTransactions(): Flow<List<Transaction>>
    fun getAllTransactionsPaged(): PagingSource<Int, Transaction>
    fun getRecentTransactions(limit: Int): Flow<List<Transaction>>
    fun getTransactionsByWallet(walletId: Long, limit: Int? = null): Flow<List<Transaction>>
    fun getTransactionsByNetworkEntity(networkEntityId: Long): Flow<List<Transaction>>
    fun getTransactionsByWorkLog(workLogId: Long): Flow<List<Transaction>>
    fun getTransactionsFilteredPaged(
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
    ): PagingSource<Int, Transaction>
    suspend fun insertTransaction(transaction: Transaction)
    suspend fun insertTransactions(transactions: List<Transaction>)
    suspend fun insertTransactionWithBalanceUpdate(transaction: Transaction)
    suspend fun updateTransaction(transaction: Transaction)
    suspend fun deleteTransaction(transaction: Transaction)
    suspend fun getTransactionById(id: Long): Transaction?
    suspend fun existsByTransactionId(txnId: String): Boolean
    suspend fun existsByFingerprint(walletId: Long, amount: Double, dateStart: Long, dateEnd: Long, type: String): Boolean
    suspend fun getRecentTransactionIds(limit: Int): List<String>
    suspend fun executeTransfer(
        fromWalletId: Long,
        toWalletId: Long,
        amount: Double,
        fee: Double,
        note: String,
        date: Long
    ): Long
    fun getDashboardSummary(start: Long, end: Long): Flow<DashboardSummary>
    fun getIncomeTrendByDay(start: Long, end: Long): Flow<List<IncomePoint>>
    fun getMonthlySummaries(walletId: Long): Flow<List<MonthlySummary>>
    fun getWalletAnalytics(walletId: Long, startDate: Long? = null, endDate: Long? = null): Flow<WalletAnalytics>
    fun getDailyTrend(start: Long, end: Long): Flow<List<TrendPoint>>
    fun getCategoryAnalytics(start: Long, end: Long): Flow<List<CategoryAnalytics>>
}
