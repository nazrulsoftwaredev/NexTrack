package com.nazrul.nextrack.core.domain.model

data class FinancialStats(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netProfit: Double = 0.0,
    val savingsRate: Float = 0f,
    val growthRate: Float = 0f
)

data class IncomePoint(
    val label: String,
    val amount: Double,
    val date: Long = 0L
)

data class TrendPoint(
    val label: String,
    val income: Double,
    val expense: Double,
    val date: Long
)

data class CategoryAnalytics(
    val category: String,
    val count: Int,
    val total: Double = 0.0,
    val percentage: Float = 0f
)

data class ClientInsight(
    val clientName: String,
    val totalWorkCount: Int,
    val totalIncome: Double
)
