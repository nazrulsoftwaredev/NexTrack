package com.nazrul.nextrack.core.domain.model

data class WorkLog(
    val id: Long = 0,
    val networkEntityId: Long,
    val title: String,
    val description: String = "",
    val category: String,
    val location: String = "",
    val date: Long,
    val startTime: Long? = null,
    val endTime: Long? = null,
    val income: Double = 0.0,
    val advancePaid: Double = 0.0,
    val expense: Double = 0.0,
    val workerCost: Double = 0.0,
    val equipmentCost: Double = 0.0,
    val transportCost: Double = 0.0,
    val paidAmount: Double = 0.0,
    val status: String,
    val priority: String = "Medium",
    val progress: Int = 0,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val confirmedAt: Long? = null,
    val cancelledAt: Long? = null
) {
    val remainingPayment: Double get() = income - paidAmount
    val paymentProgress: Float get() = if (income > 0) (paidAmount / income).toFloat().coerceIn(0f, 1f) else 0f
    val netProfit: Double get() = paidAmount - expense
    val isFullyPaid: Boolean get() = income > 0 && paidAmount >= income
}
