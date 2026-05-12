package com.nazrul.nextrack.core.database.entity

data class NetworkRelationshipSummary(
    val entityId: Long,
    val totalReceivable: Double,
    val totalPayable: Double,
    val lastActivity: Long?,
    val transactionCount: Int,
    val lastTransactionAmount: Double?
)
