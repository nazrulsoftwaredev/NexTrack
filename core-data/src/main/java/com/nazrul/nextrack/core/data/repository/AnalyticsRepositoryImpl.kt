package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.database.dao.TransactionDao
import com.nazrul.nextrack.core.database.dao.WorkLogDao
import com.nazrul.nextrack.core.domain.model.CategoryAnalytics
import com.nazrul.nextrack.core.domain.model.FinancialStats
import com.nazrul.nextrack.core.domain.model.IncomePoint
import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.domain.repository.AnalyticsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsRepositoryImpl @Inject constructor(
    private val transactionDao: TransactionDao,
    private val workLogDao: WorkLogDao
) : AnalyticsRepository {

    override fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats> {
        return transactionDao.getDashboardSummary(start, end).map { summary ->
            val totalIncome = Money.toAmount(summary.income)
            val totalExpense = Money.toAmount(summary.expense)
            val netProfit = totalIncome - totalExpense
            val savingsRate = if (totalIncome > 0) (netProfit / totalIncome).toFloat() else 0f
            FinancialStats(totalIncome = totalIncome, totalExpense = totalExpense, netProfit = netProfit, savingsRate = savingsRate)
        }
    }

    override fun getIncomeTrend(start: Long, end: Long): Flow<List<IncomePoint>> {
        return transactionDao.getIncomeTrendByDay(start, end).map { list ->
            list.map { IncomePoint(label = it.label, amount = Money.toAmount(it.amount), date = it.date) }
        }
    }

    override fun getCategoryDistribution(start: Long, end: Long): Flow<List<CategoryAnalytics>> {
        return transactionDao.getCategoryAnalytics(start, end).map { results ->
            val totalAll = results.sumOf { it.total }
            results.map {
                CategoryAnalytics(
                    category = it.category,
                    count = it.count,
                    total = Money.toAmount(it.total),
                    percentage = if (totalAll > 0) (it.total.toFloat() / totalAll.toFloat()) else 0f
                )
            }
        }
    }

    override fun getSmartInsights(): Flow<List<String>> = flowOf(emptyList())
}
