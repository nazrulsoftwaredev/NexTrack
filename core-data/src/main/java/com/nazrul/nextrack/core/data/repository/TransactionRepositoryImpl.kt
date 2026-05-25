package com.nazrul.nextrack.core.data.repository

import androidx.paging.PagingSource
import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.TransactionDao
import com.nazrul.nextrack.core.domain.model.DashboardSummary
import com.nazrul.nextrack.core.domain.model.IncomePoint
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TransactionRepositoryImpl @Inject constructor(
    private val dao: TransactionDao,
    private val syncTrigger: SyncTrigger
) : TransactionRepository {
    override fun getAllTransactions(): Flow<List<Transaction>> {
        return dao.getAllTransactions().map { list -> list.map { it.toModel() } }
    }

    override fun getAllTransactionsPaged(): PagingSource<Int, Transaction> {
        return object : PagingSource<Int, Transaction>() {
            private val delegate = dao.getAllTransactionsPaged()

            init {
                delegate.registerInvalidatedCallback { invalidate() }
                registerInvalidatedCallback { delegate.invalidate() }
            }

            override fun getRefreshKey(state: androidx.paging.PagingState<Int, Transaction>): Int? =
                state.anchorPosition

            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Transaction> {
                return try {
                    when (val result = delegate.load(params)) {
                        is LoadResult.Page -> LoadResult.Page(
                            data = result.data.map { it.toModel() },
                            prevKey = result.prevKey,
                            nextKey = result.nextKey
                        )

                        is LoadResult.Error -> LoadResult.Error(result.throwable)
                        is LoadResult.Invalid -> LoadResult.Invalid()
                    }
                } catch (e: Exception) {
                    LoadResult.Error(e)
                }
            }
        }
    }

    override fun getRecentTransactions(limit: Int): Flow<List<Transaction>> {
        return dao.getRecentTransactions(limit).map { list -> list.map { it.toModel() } }
    }

    override fun getTransactionsByWallet(walletId: Long, limit: Int?): Flow<List<Transaction>> {
        val source = if (limit != null) {
            dao.getRecentTransactionsByWallet(walletId, limit)
        } else {
            // Need a non-limited version or use a very large limit if we want to keep it simple
            dao.getRecentTransactionsByWallet(walletId, Int.MAX_VALUE)
        }
        return source.map { list -> list.map { it.toModel() } }
    }

    override fun getTransactionsByNetworkEntity(networkEntityId: Long): Flow<List<Transaction>> {
        return dao.getTransactionsByNetworkEntity(networkEntityId).map { list -> list.map { it.toModel() } }
    }

    override fun getTransactionsByWorkLog(workLogId: Long): Flow<List<Transaction>> {
        return dao.getTransactionsByWorkLog(workLogId).map { list -> list.map { it.toModel() } }
    }

    override fun getTransactionsFilteredPaged(
        query: String?,
        categories: List<String>?,
        types: List<String>?,
        walletIds: List<Long>?,
        startDate: Long?,
        endDate: Long?,
        minAmount: Double?,
        maxAmount: Double?,
        sortBy: String,
        sortOrder: String
    ): PagingSource<Int, Transaction> {
        return object : PagingSource<Int, Transaction>() {
            private val delegate = dao.getTransactionsFilteredPaged(
                query = query,
                categories = categories,
                types = types,
                walletIds = walletIds,
                startDate = startDate,
                endDate = endDate,
                minAmount = minAmount?.let { Money.toCents(it) },
                maxAmount = maxAmount?.let { Money.toCents(it) },
                sortBy = sortBy,
                sortOrder = sortOrder
            )

            init {
                // Forward invalidation from Room's PagingSource
                delegate.registerInvalidatedCallback { invalidate() }
                registerInvalidatedCallback { delegate.invalidate() }
            }

            override fun getRefreshKey(state: androidx.paging.PagingState<Int, Transaction>): Int? =
                state.anchorPosition

            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Transaction> {
                return try {
                    when (val result = delegate.load(params)) {
                        is LoadResult.Page -> LoadResult.Page(
                            data = result.data.map { it.toModel() },
                            prevKey = result.prevKey,
                            nextKey = result.nextKey
                        )

                        is LoadResult.Error -> LoadResult.Error(result.throwable)
                        is LoadResult.Invalid -> LoadResult.Invalid()
                    }
                } catch (e: Exception) {
                    LoadResult.Error(e)
                }
            }
        }
    }

    override suspend fun insertTransaction(transaction: Transaction) {
        val id = dao.insertTransaction(transaction.toEntity())
        syncTrigger.onDataChanged("transactions", id.toString(), transaction.copy(id = id).toSyncMap())
    }

    override suspend fun insertTransactions(transactions: List<Transaction>) {
        val ids = dao.insertTransactions(transactions.map { it.toEntity() })
        transactions.zip(ids).forEach { (txn, id) ->
            syncTrigger.onDataChanged("transactions", id.toString(), txn.copy(id = id).toSyncMap())
        }
    }

    override suspend fun insertTransactionWithBalanceUpdate(transaction: Transaction) {
        val id = dao.insertTransactionWithBalanceUpdate(transaction.toEntity())
        if (id == -1L) {
            throw IllegalStateException("Wallet ${transaction.walletId} not found, transaction not inserted")
        }
        syncTrigger.onDataChanged("transactions", id.toString(), transaction.copy(id = id).toSyncMap())
    }

    override suspend fun updateTransaction(transaction: Transaction) {
        dao.updateTransaction(transaction.toEntity())
        syncTrigger.onDataChanged("transactions", transaction.id.toString(), transaction.toSyncMap())
    }

    override suspend fun deleteTransaction(transaction: Transaction) {
        dao.deleteTransaction(transaction.toEntity())
        syncTrigger.onDataDeleted("transactions", transaction.id.toString())
    }

    override suspend fun existsByTransactionId(txnId: String): Boolean {
        return dao.existsByTransactionId(txnId)
    }

    override suspend fun existsByFingerprint(
        walletId: Long,
        amount: Double,
        dateStart: Long,
        dateEnd: Long,
        type: String
    ): Boolean {
        return dao.existsByFingerprint(walletId, Money.toCents(amount), dateStart, dateEnd, type)
    }

    override suspend fun getRecentTransactionIds(limit: Int): List<String> {
        return dao.getRecentTransactionIds(limit)
    }

    override suspend fun executeTransfer(
        fromWalletId: Long, toWalletId: Long, amount: Double, fee: Double, note: String, date: Long
    ) {
        dao.executeTransfer(fromWalletId, toWalletId, Money.toCents(amount), Money.toCents(fee), note, date)
        // Sync the latest transactions (the 2 transfer transactions just created)
        val recent = dao.getRecentTransactionsList(2)
        recent.forEach { txn ->
            syncTrigger.onDataChanged("transactions", txn.id.toString(), mapOf(
                "id" to txn.id, "walletId" to txn.walletId, "networkEntityId" to txn.networkEntityId,
                "workLogId" to txn.workLogId, "amount" to txn.amount, "fee" to txn.fee, "date" to txn.date,
                "category" to txn.category, "note" to txn.note, "type" to txn.type, "transactionId" to txn.transactionId
            ))
        }
        // Also sync updated wallet balances
        val fromWallet = dao.getWalletEntityById(fromWalletId)
        val toWallet = dao.getWalletEntityById(toWalletId)
        fromWallet?.let {
            syncTrigger.onDataChanged("wallets", it.id.toString(), mapOf(
                "id" to it.id, "name" to it.name, "type" to it.type,
                "accountNumber" to it.accountNumber, "balance" to it.balance, "isDefault" to it.isDefault
            ))
        }
        toWallet?.let {
            syncTrigger.onDataChanged("wallets", it.id.toString(), mapOf(
                "id" to it.id, "name" to it.name, "type" to it.type,
                "accountNumber" to it.accountNumber, "balance" to it.balance, "isDefault" to it.isDefault
            ))
        }
    }

    override fun getDashboardSummary(start: Long, end: Long): Flow<DashboardSummary> {
        return dao.getDashboardSummary(start, end).map {
            DashboardSummary(income = Money.toAmount(it.income), expense = Money.toAmount(it.expense))
        }
    }

    override fun getIncomeTrendByDay(start: Long, end: Long): Flow<List<IncomePoint>> {
        return dao.getIncomeTrendByDay(start, end).map { list ->
            list.map { IncomePoint(label = it.label, amount = Money.toAmount(it.amount), date = it.date) }
        }
    }

    override fun getMonthlySummaries(walletId: Long): Flow<List<com.nazrul.nextrack.core.domain.model.MonthlySummary>> {
        return dao.getMonthlySummaries(walletId).map { list ->
            list.map {
                com.nazrul.nextrack.core.domain.model.MonthlySummary(
                    monthYear = it.monthYear, count = it.count, netAmount = Money.toAmount(it.netAmount)
                )
            }
        }
    }

    override fun getWalletAnalytics(
        walletId: Long,
        startDate: Long?,
        endDate: Long?
    ): Flow<com.nazrul.nextrack.core.domain.model.WalletAnalytics> {
        return dao.getWalletAnalytics(walletId, startDate, endDate).map { result ->
            val income = Money.toAmount(result.totalIncome ?: 0)
            val expense = Money.toAmount(result.totalExpense ?: 0)
            com.nazrul.nextrack.core.domain.model.WalletAnalytics(
                totalIncome = income,
                totalExpense = expense,
                netFlow = income - expense,
                transactionCount = result.transactionCount,
                highestExpense = Money.toAmount(result.highestExpense ?: 0),
                avgDailySpending = if (startDate != null && endDate != null) {
                    val days = ((endDate - startDate) / (1000 * 60 * 60 * 24)).coerceAtLeast(1)
                    expense / days
                } else 0.0
            )
        }
    }

    override fun getDailyTrend(start: Long, end: Long): Flow<List<com.nazrul.nextrack.core.domain.model.TrendPoint>> {
        return dao.getDailyTrend(start, end).map { list ->
            list.map { com.nazrul.nextrack.core.domain.model.TrendPoint(label = it.label, income = Money.toAmount(it.income), expense = Money.toAmount(it.expense), date = it.date) }
        }
    }

    override fun getCategoryAnalytics(start: Long, end: Long): Flow<List<com.nazrul.nextrack.core.domain.model.CategoryAnalytics>> {
        return dao.getCategoryAnalytics(start, end).map { results ->
            val totalAll = results.sumOf { it.total }
            results.map {
                com.nazrul.nextrack.core.domain.model.CategoryAnalytics(
                    category = it.category,
                    count = it.count,
                    total = Money.toAmount(it.total),
                    percentage = if (totalAll > 0) (it.total.toFloat() / totalAll.toFloat()) else 0f
                )
            }
        }
    }

    private fun Transaction.toSyncMap(): Map<String, Any?> = mapOf(
        "id" to id, "walletId" to walletId, "networkEntityId" to networkEntityId,
        "workLogId" to workLogId, "amount" to Money.toCents(amount), "fee" to Money.toCents(fee), "date" to date,
        "category" to category, "note" to note, "type" to type, "transactionId" to transactionId
    )
}
