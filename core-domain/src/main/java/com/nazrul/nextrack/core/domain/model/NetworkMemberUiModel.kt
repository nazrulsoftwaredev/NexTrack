package com.nazrul.nextrack.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class NetworkMemberUiModel(
    val entity: NetworkEntity,
    val balance: Double = 0.0,
    val lastActivity: Long? = null,
    val totalReceivable: Double = 0.0,
    val totalPayable: Double = 0.0,
    val transactionCount: Int = 0
)

@Immutable
data class NetworkCardUiModel(
    val id: Long,
    val name: String,
    val avatarChar: String,
    val subtext: String,
    val relationshipType: String,
    val balance: Double,
    val formattedBalance: String,
    val isDue: Boolean,
    val totalPaid: Double = 0.0,
    val totalReceivable: Double = 0.0,
    val totalPayable: Double = 0.0,
    val transactionCount: Int = 0,
    val lastActivity: Long? = null
)
