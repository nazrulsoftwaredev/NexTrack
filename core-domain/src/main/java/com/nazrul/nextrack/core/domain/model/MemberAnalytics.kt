package com.nazrul.nextrack.core.domain.model

data class MemberAnalytics(
    val memberSince: Long,
    val totalTransactions: Int,
    val totalIncome: Double,
    val totalExpense: Double,
    val totalProjects: Int,
    val completedProjects: Int,
    val avgProjectValue: Double,
    val totalDues: Int,
    val onTimeDuePayments: Int,
    val lateDuePayments: Int,
    val avgPaymentDelayDays: Int,
    val paymentReliabilityScore: Float,
    val lastActivityDate: Long,
    val monthlyAvgIncome: Double,
    val topCategories: List<Pair<String, Double>>
)
