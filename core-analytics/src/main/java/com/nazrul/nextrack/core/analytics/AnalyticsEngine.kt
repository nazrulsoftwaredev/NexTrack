package com.nazrul.nextrack.core.analytics

import com.nazrul.nextrack.core.domain.model.CategoryAnalytics
import com.nazrul.nextrack.core.domain.model.ClientInsight
import com.nazrul.nextrack.core.domain.model.FinancialStats
import com.nazrul.nextrack.core.domain.model.IncomePoint
import com.nazrul.nextrack.core.domain.model.TrendPoint
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsEngine @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val workLogRepository: WorkLogRepository
) {
    fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats> {
        val periodLength = end - start
        val prevStart = start - periodLength
        return combine(
            transactionRepository.getDashboardSummary(start, end),
            transactionRepository.getDashboardSummary(prevStart, start)
        ) { current, previous ->
            val income = current.income
            val expense = current.expense
            val net = income - expense
            val savingsRate = if (income > 0) (net / income).toFloat() else 0f
            val growthRate = if (previous.income > 0) (((income - previous.income) / previous.income) * 100).toFloat() else 0f
            FinancialStats(totalIncome = income, totalExpense = expense, netProfit = net, savingsRate = savingsRate, growthRate = growthRate)
        }
    }

    fun getIncomeTrend(start: Long, end: Long): Flow<List<IncomePoint>> {
        return transactionRepository.getIncomeTrendByDay(start, end)
    }

    fun getTrendData(start: Long, end: Long): Flow<List<TrendPoint>> {
        return transactionRepository.getDailyTrend(start, end)
    }

    fun getCategoryDistribution(start: Long, end: Long): Flow<List<CategoryAnalytics>> {
        return transactionRepository.getCategoryAnalytics(start, end)
    }

    fun getTopClients(): Flow<List<ClientInsight>> {
        return workLogRepository.getTopClients(10)
    }
}
