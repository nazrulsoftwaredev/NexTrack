package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.database.dao.WorkLogDao
import com.nazrul.nextrack.core.domain.model.CategoryAnalytics
import com.nazrul.nextrack.core.domain.model.FinancialStats
import com.nazrul.nextrack.core.domain.model.IncomePoint
import com.nazrul.nextrack.core.domain.repository.AnalyticsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsRepositoryImpl @Inject constructor(
    private val workLogDao: WorkLogDao
) : AnalyticsRepository {

    override fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats> {
        // Combines two separate database queries into one FinancialStats result
        // This approach allows efficient parallel execution of both queries
        return combine(
            workLogDao.getTotalIncome(start, end),      // Query: SUM(income)
            workLogDao.getTotalExpense(start, end)      // Query: SUM(expense)
        ) { income, expense ->
            // Null-safe conversion: database SUM() returns NULL if no rows exist
            val totalIncome = income ?: 0.0
            val totalExpense = expense ?: 0.0

            // Calculate profit: Income - Expense
            val netProfit = totalIncome - totalExpense

            // Calculate savings rate: (Profit / Income) * 100%
            val savingsRate = if (totalIncome > 0)
                ((netProfit) / totalIncome).toFloat()
                else 0f

            // Return aggregated financial statistics
            FinancialStats(
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                netProfit = netProfit,  // The profit value shown in UI
                savingsRate = savingsRate
            )
        }
    }

    override fun getIncomeTrend(start: Long, end: Long): Flow<List<IncomePoint>> {
        return workLogDao.getWorkLogsByDateRange(start, end).map { workLogs ->
            workLogs
                .groupBy {
                    val cal = java.util.Calendar.getInstance().apply { timeInMillis = it.date }
                    "${cal.get(java.util.Calendar.MONTH) + 1}/${cal.get(java.util.Calendar.DAY_OF_MONTH)}"
                }
                .map { (label, items) -> IncomePoint(label, items.sumOf { it.income }) }
                .sortedBy { it.label }
        }
    }

    override fun getCategoryDistribution(start: Long, end: Long): Flow<List<CategoryAnalytics>> {
        return workLogDao.getCategoryAnalytics(start, end).map { results ->
            val totalAll = results.sumOf { it.total }
            results.map { 
                CategoryAnalytics(
                    category = it.category,
                    count = it.count,
                    total = it.total,
                    percentage = if (totalAll > 0) (it.total / totalAll).toFloat() else 0f
                )
            }
        }
    }

    override fun getSmartInsights(): Flow<List<String>> {
        // This will be implemented in AnalyticsEngine as it's more "business logic"
        return kotlinx.coroutines.flow.flowOf(emptyList())
    }
}
