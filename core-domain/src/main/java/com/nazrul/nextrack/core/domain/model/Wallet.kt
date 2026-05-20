package com.nazrul.nextrack.core.domain.model

data class Wallet(
    val id: Long = 0,
    val name: String,
    val type: String,
    val accountNumber: String? = null,
    val initialBalance: Double = 0.0,
    val balance: Double = 0.0,
    val isDefault: Boolean = false,
    val isRemovable: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
