package com.nazrul.nextrack.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["walletId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("walletId"),
        Index("networkEntityId"),
        Index("workLogId"),
        Index("date"),
        Index("category"),
        Index("type"),
        Index("amount"),
        Index(value = ["type", "date"]),
        Index(value = ["walletId", "date"]),
        Index(value = ["category", "date"]),
        Index(value = ["amount", "date"]),
        Index(value = ["walletId", "amount", "date", "type"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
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
    val type: String, // INCOME, EXPENSE, TRANSFER, etc.
    val transactionId: String? = null,
    @ColumnInfo(defaultValue = "0")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "SYNCED")
    val syncState: String = "SYNCED",
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Boolean = false
)

@androidx.room.Fts4(contentEntity = TransactionEntity::class)
@Entity(tableName = "transactions_fts")
data class TransactionFts(
    val note: String,
    val category: String,
    val merchant: String?
)
