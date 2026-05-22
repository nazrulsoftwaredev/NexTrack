package com.nazrul.nextrack.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "due_payments",
    foreignKeys = [
        ForeignKey(
            entity = DueEntity::class,
            parentColumns = ["id"],
            childColumns = ["dueId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["walletId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dueId"), Index("walletId")]
)
data class DuePaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dueId: Long,
    val walletId: Long,
    val amount: Double,
    val paidAt: Long,
    val note: String? = null
)
