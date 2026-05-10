package com.nazrul.nextrack.core.domain.model

data class DuePayment(
    val id: Long = 0,
    val dueId: Long,
    val walletId: Long,
    val walletName: String = "",
    val amount: Double,
    val paidAt: Long = System.currentTimeMillis(),
    val note: String? = null
)
