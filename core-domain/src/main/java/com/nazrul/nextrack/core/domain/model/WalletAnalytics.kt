package com.nazrul.nextrack.core.domain.model

data class WalletAnalytics(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netFlow: Double = 0.0,
    val avgDailySpending: Double = 0.0,
    val highestExpense: Double = 0.0,
    val transactionCount: Int = 0,
    val spendingChangePercentage: Float = 0f // e.g., 0.12 for 12%
)
