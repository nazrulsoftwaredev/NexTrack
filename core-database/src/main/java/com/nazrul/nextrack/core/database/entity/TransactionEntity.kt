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
        ),
        ForeignKey(
            entity = NetworkEntity::class,
            parentColumns = ["id"],
            childColumns = ["networkEntityId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = WorkLogEntity::class,
            parentColumns = ["id"],
            childColumns = ["workLogId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("walletId"),
        Index("networkEntityId"),
        Index("workLogId"),
        Index("date"),
        Index(value = ["type", "date"]),
        Index(value = ["walletId", "date"]),
        Index(value = ["isDeleted", "date"]),
        Index(value = ["walletId", "isDeleted", "date"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val walletId: Long,
    val networkEntityId: Long? = null,
    val workLogId: Long? = null,
    val amount: Long,
    val fee: Long = 0,
    val balanceAfter: Long? = null,
    val merchant: String? = null,
    val date: Long,
    val category: String,
    val note: String = "",
    val type: String,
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
