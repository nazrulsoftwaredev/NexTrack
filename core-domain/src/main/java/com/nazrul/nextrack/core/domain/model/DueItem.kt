package com.nazrul.nextrack.core.domain.model

data class DueItem(
    val id: Long = 0,
    val dueId: Long,
    val name: String,
    val quantity: Double = 1.0,
    val unitPrice: Double,
    val addedAt: Long = System.currentTimeMillis(),
    val isPaid: Boolean = false
) {
    val totalPrice: Double get() = quantity * unitPrice
}
