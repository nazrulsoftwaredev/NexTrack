package com.nazrul.nextrack.core.database.entity

data class NetworkRelationshipSummary(
    val entityId: Long,
    val totalReceivable: Long,
    val totalPayable: Long,
    val lastActivity: Long?,
    val transactionCount: Int,
    val lastTransactionAmount: Long?
)
