package com.nazrul.nextrack.core.domain.model

data class Due(
    val id: Long = 0,
    val networkEntityId: Long,
    val type: DueType,
    val subType: PayableSubType? = null,
    val totalAmount: Double,
    val dueDate: Long,
    val status: String,
    val notes: String = "",
    val workLogId: Long? = null,
    val paymentHistory: List<DuePayment> = emptyList(),
    val items: List<DueItem> = emptyList()
) {
    /** Store payables track items. Also covers legacy dues with items or zero-amount payables. */
    val canHaveItems: Boolean
        get() = (type == DueType.Payable && subType == PayableSubType.Store) ||
                (type == DueType.Payable && totalAmount == 0.0 && items.isEmpty() && subType != PayableSubType.Individual) ||
                items.isNotEmpty()

    val paidAmount: Double
        get() = paymentHistory.sumOf { it.amount }

    val remainingAmount: Double
        get() = (totalAmount - paidAmount).coerceAtLeast(0.0)

    val progress: Float
        get() = if (totalAmount > 0) (paidAmount / totalAmount).toFloat().coerceIn(0f, 1f) else 0f

    /** A due is completed only when explicitly marked Paid OR fully paid with a positive total. */
    val isCompleted: Boolean
        get() = status == "Paid" || (totalAmount > 0 && paidAmount >= totalAmount)

    val statusType: DueStatus
        get() = when {
            isCompleted -> DueStatus.Completed
            paidAmount > 0 && totalAmount > 0 -> DueStatus.Partial
            totalAmount == 0.0 -> DueStatus.Upcoming
            dueDate < System.currentTimeMillis() -> DueStatus.Overdue
            dueDate < System.currentTimeMillis() + 86400000 -> DueStatus.DueToday
            else -> DueStatus.Upcoming
        }
}

enum class DueStatus { Upcoming, DueToday, Overdue, Partial, Completed }
