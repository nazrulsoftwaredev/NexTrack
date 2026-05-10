package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.CategoryAnalytics
import com.nazrul.nextrack.core.domain.model.FinancialStats
import com.nazrul.nextrack.core.domain.model.IncomePoint
import kotlinx.coroutines.flow.Flow

interface AnalyticsRepository {
    fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats>
    fun getIncomeTrend(start: Long, end: Long): Flow<List<IncomePoint>>
    fun getCategoryDistribution(start: Long, end: Long): Flow<List<CategoryAnalytics>>
    fun getSmartInsights(): Flow<List<String>>
}
