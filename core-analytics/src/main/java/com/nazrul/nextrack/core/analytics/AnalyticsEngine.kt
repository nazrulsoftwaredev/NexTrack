package com.nazrul.nextrack.core.analytics

import com.nazrul.nextrack.core.domain.model.CategoryAnalytics
import com.nazrul.nextrack.core.domain.model.ClientInsight
import com.nazrul.nextrack.core.domain.model.FinancialStats
import com.nazrul.nextrack.core.domain.model.IncomePoint
import com.nazrul.nextrack.core.domain.model.TrendPoint
import com.nazrul.nextrack.core.domain.repository.AnalyticsRepository
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsEngine @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val transactionRepository: TransactionRepository,
    private val workLogRepository: WorkLogRepository,
    private val networkRepository: NetworkRepository
) {
    fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats> {
        return transactionRepository.getAllTransactions().map { all ->
            val filtered = all.filter { it.date in start..end }
            val income = filtered.filter { it.type == "Income" }.sumOf { it.amount }
            val expense = filtered.filter { it.type == "Expense" }.sumOf { it.amount }
            val net = income - expense
            val savingsRate = if (income > 0) (net / income).toFloat() else 0f

            // Growth rate: compare to previous period
            val periodLength = end - start
            val prevStart = start - periodLength
            val prevFiltered = all.filter { it.date in prevStart until start }
            val prevIncome = prevFiltered.filter { it.type == "Income" }.sumOf { it.amount }
            val growthRate = if (prevIncome > 0) (((income - prevIncome) / prevIncome) * 100).toFloat() else 0f

            FinancialStats(
                totalIncome = income,
                totalExpense = expense,
                netProfit = net,
                savingsRate = savingsRate,
                growthRate = growthRate
            )
        }
    }

    fun getIncomeTrend(start: Long, end: Long): Flow<List<IncomePoint>> {
        return transactionRepository.getAllTransactions().map { all ->
            all.filter { it.type == "Income" && it.date in start..end }
                .groupBy { txn ->
                    val cal = Calendar.getInstance().apply { timeInMillis = txn.date }
                    // Zero out time for day-level grouping
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
                }
                .map { (dayMillis, txns) ->
                    val cal = Calendar.getInstance().apply { timeInMillis = dayMillis }
                    val label = "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}"
                    IncomePoint(label, txns.sumOf { it.amount }, dayMillis)
                }
                .sortedBy { it.date }
        }
    }

    fun getTrendData(start: Long, end: Long): Flow<List<TrendPoint>> {
        return transactionRepository.getAllTransactions().map { all ->
            val filtered = all.filter { it.date in start..end }
            
            // Determine the actual start date to begin generating points
            val actualStart = if (start > 0) {
                start
            } else {
                // If start is 0 (TimeRange.ALL), start from the first transaction or today
                all.minByOrNull { it.date }?.date ?: System.currentTimeMillis()
            }

            val result = mutableListOf<TrendPoint>()
            val calendar = Calendar.getInstance().apply { 
                timeInMillis = actualStart 
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            
            val endCalendar = Calendar.getInstance().apply { 
                timeInMillis = end 
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // Fill all days between start and end to ensure a continuous line
            while (calendar.timeInMillis <= endCalendar.timeInMillis) {
                val dayMillis = calendar.timeInMillis
                val dayTxns = filtered.filter { txn ->
                    val tCal = Calendar.getInstance().apply { timeInMillis = txn.date }
                    tCal.set(Calendar.HOUR_OF_DAY, 0); tCal.set(Calendar.MINUTE, 0)
                    tCal.set(Calendar.SECOND, 0); tCal.set(Calendar.MILLISECOND, 0)
                    tCal.timeInMillis == dayMillis
                }
                
                val label = "${calendar.get(Calendar.DAY_OF_MONTH)}/${calendar.get(Calendar.MONTH) + 1}"
                result.add(TrendPoint(
                    label = label,
                    income = dayTxns.filter { it.type == "Income" }.sumOf { it.amount },
                    expense = dayTxns.filter { it.type == "Expense" }.sumOf { it.amount },
                    date = dayMillis
                ))
                
                calendar.add(Calendar.DAY_OF_YEAR, 1)
                
                // Safety break for very large ranges
                if (result.size > 500) break 
            }
            
            // If we still have only 1 point, pad it so it's visible
            if (result.size == 1) {
                val point = result[0]
                val prevDay = Calendar.getInstance().apply { 
                    timeInMillis = point.date
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                val label = "${prevDay.get(Calendar.DAY_OF_MONTH)}/${prevDay.get(Calendar.MONTH) + 1}"
                result.add(0, TrendPoint(label, 0.0, 0.0, prevDay.timeInMillis))
            }

            result
        }
    }

    fun getCategoryDistribution(start: Long, end: Long): Flow<List<CategoryAnalytics>> {
        return transactionRepository.getAllTransactions().map { all ->
            val expenses = all.filter { it.type == "Expense" && it.date in start..end }
            val total = expenses.sumOf { it.amount }
            expenses.groupBy { it.category }
                .map { (cat, txns) ->
                    CategoryAnalytics(
                        category = cat,
                        count = txns.size,
                        total = txns.sumOf { it.amount },
                        percentage = if (total > 0) (txns.sumOf { it.amount } / total).toFloat() else 0f
                    )
                }
                .sortedByDescending { it.total }
        }
    }

    fun getTopClients(): Flow<List<ClientInsight>> {
        return combine(
            workLogRepository.getAllWorkLogs(),
            networkRepository.getAllEntities()
        ) { logs, entities ->
            logs.groupBy { it.networkEntityId }
                .map { (entityId, clientLogs) ->
                    ClientInsight(
                        clientName = entities.find { it.id == entityId }?.name ?: "Unknown",
                        totalWorkCount = clientLogs.size,
                        totalIncome = clientLogs.sumOf { it.income }
                    )
                }
                .sortedByDescending { it.totalIncome }
        }
    }
}
