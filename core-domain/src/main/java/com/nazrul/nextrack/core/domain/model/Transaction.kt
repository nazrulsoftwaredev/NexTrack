package com.nazrul.nextrack.core.domain.model

data class Transaction(
    val id: Long = 0,
    val walletId: Long,
    val networkEntityId: Long? = null,
    val workLogId: Long? = null,
    val amount: Double,
    val fee: Double = 0.0,
    val balanceAfter: Double? = null,
    val merchant: String? = null,
    val date: Long,
    val category: String,
    val note: String = "",
    val type: String,
    val transactionId: String? = null
)
