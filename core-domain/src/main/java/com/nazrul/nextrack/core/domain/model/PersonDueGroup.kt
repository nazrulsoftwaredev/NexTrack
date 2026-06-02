package com.nazrul.nextrack.core.domain.model

data class PersonDueGroup(
    val personId: Long,
    val dues: List<Due>,
    val totalRemaining: Double,
    val totalAmount: Double,
    val dueCount: Int,
    val hasOverdue: Boolean,
    val latestDueDate: Long
)
