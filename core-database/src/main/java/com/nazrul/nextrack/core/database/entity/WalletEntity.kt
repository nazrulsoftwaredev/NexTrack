package com.nazrul.nextrack.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: String, // PHYSICAL, MFS, BANK
    val accountNumber: String? = null,
    val balance: Double = 0.0,
    val isDefault: Boolean = false
)
