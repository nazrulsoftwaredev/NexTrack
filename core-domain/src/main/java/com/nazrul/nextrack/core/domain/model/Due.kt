package com.nazrul.nextrack.core.domain.model

data class Due(
    val id: Long = 0,
    val networkEntityId: Long,
    val type: DueType,
    val totalAmount: Double,
    val dueDate: Long,
    val status: String,
    val notes: String = "",
    val workLogId: Long? = null,
    val paymentHistory: List<DuePayment> = emptyList(),
    val items: List<DueItem> = emptyList()
) {
    val paidAmount: Double
        get() = paymentHistory.sumOf { it.amount }

    val remainingAmount: Double
        get() = totalAmount - paidAmount

    val progress: Float
        get() = if (totalAmount > 0) (paidAmount / totalAmount).toFloat() else 0f

    val isCompleted: Boolean
        get() = remainingAmount <= 0

    val statusType: DueStatus
        get() = when {
            isCompleted -> DueStatus.Completed
            paidAmount > 0 -> DueStatus.Partial
            dueDate < System.currentTimeMillis() -> DueStatus.Overdue
            dueDate < System.currentTimeMillis() + 86400000 -> DueStatus.DueToday
            else -> DueStatus.Upcoming
        }
}

enum class DueStatus {
    Upcoming,
    DueToday,
    Overdue,
    Partial,
    Completed
}
