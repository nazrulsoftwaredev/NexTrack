package com.nazrul.nextrack.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "dues",
    foreignKeys = [
        ForeignKey(
            entity = NetworkEntity::class,
            parentColumns = ["id"],
            childColumns = ["networkEntityId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("networkEntityId"),
        Index("dueDate"),
        Index("type"),
        Index("workLogId")
    ]
)
data class DueEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val networkEntityId: Long,
    val type: String, // "Payable" or "Receivable"
    val subType: String? = null, // "Individual" or "Store" (only for Payable)
    val totalAmount: Double,
    val dueDate: Long,
    val status: String,
    val notes: String = "",
    val workLogId: Long? = null,
    @ColumnInfo(defaultValue = "0")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "SYNCED")
    val syncState: String = "SYNCED",
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Boolean = false
)
