package com.nazrul.nextrack.core.analytics

import com.nazrul.nextrack.core.domain.model.CategoryAnalytics
import com.nazrul.nextrack.core.domain.model.ClientInsight
import com.nazrul.nextrack.core.domain.model.FinancialStats
import com.nazrul.nextrack.core.domain.model.IncomePoint
import com.nazrul.nextrack.core.domain.repository.AnalyticsRepository
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsEngine @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val workLogRepository: WorkLogRepository,
    private val networkRepository: NetworkRepository
) {
    fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats> = 
        analyticsRepository.getFinancialStats(start, end)

    fun getIncomeTrend(start: Long, end: Long): Flow<List<IncomePoint>> = 
        analyticsRepository.getIncomeTrend(start, end)

    fun getCategoryDistribution(start: Long, end: Long): Flow<List<CategoryAnalytics>> = 
        analyticsRepository.getCategoryDistribution(start, end)

    fun getTopClients(): Flow<List<ClientInsight>> {
        return combine(
            workLogRepository.getAllWorkLogs(),
            networkRepository.getAllEntities()
        ) { logs, entities ->
            logs.groupBy { it.networkEntityId }
                .map { (entityId, clientLogs) ->
                    val entity = entities.find { it.id == entityId }
                    ClientInsight(
                        clientName = entity?.name ?: "Unknown",
                        totalWorkCount = clientLogs.size,
                        totalIncome = clientLogs.sumOf { it.income }
                    )
                }
                .sortedByDescending { it.totalIncome }
        }
    }

    fun getSmartInsights(): Flow<List<String>> {
        return combine(
            workLogRepository.getAllWorkLogs(),
            analyticsRepository.getFinancialStats(0, Long.MAX_VALUE) // Overall stats
        ) { logs, stats ->
            val insights = mutableListOf<String>()
            
            if (stats.totalExpense > stats.totalIncome) {
                insights.add("Your expenses exceeded income by ৳${(stats.totalExpense - stats.totalIncome).toInt()}. Consider reviewing your budget.")
            }

            if (stats.savingsRate > 0.3f) {
                insights.add("Great job! You're saving ${(stats.savingsRate * 100).toInt()}% of your income.")
            }

            val busyDay = logs.groupBy { 
                val cal = java.util.Calendar.getInstance().apply { timeInMillis = it.date }
                cal.get(java.util.Calendar.DAY_OF_WEEK)
            }.maxByOrNull { it.value.size }

            busyDay?.let {
                val dayName = when(it.key) {
                    java.util.Calendar.MONDAY -> "Monday"
                    java.util.Calendar.FRIDAY -> "Friday"
                    java.util.Calendar.SATURDAY -> "Saturday"
                    java.util.Calendar.SUNDAY -> "Sunday"
                    else -> "a weekday"
                }
                insights.add("You're most productive on $dayName with ${it.value.size} tasks logged.")
            }

            if (insights.isEmpty()) {
                insights.add("Keep tracking your finances to unlock smart insights.")
            }
            
            insights
        }
    }
}
