package com.nazrul.nextrack.core.domain.model

data class Wallet(
    val id: Long = 0,
    val name: String,
    val type: String,
    val accountNumber: String? = null,
    val balance: Double = 0.0,
    val isDefault: Boolean = false
)
