package com.nazrul.nextrack.core.database.entity

import androidx.room.Embedded

data class NetworkEntityWithSummary(
    @Embedded val entity: NetworkEntity,
    val totalReceivable: Long,
    val totalPayable: Long,
    val lastActivity: Long?,
    val transactionCount: Int,
    val lastTransactionAmount: Long?
)
