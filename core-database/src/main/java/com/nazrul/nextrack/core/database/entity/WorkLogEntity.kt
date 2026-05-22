package com.nazrul.nextrack.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "work_logs",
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
        Index("date"),
        Index("status"),
        Index("category"),
        Index("priority"),
        Index("status", "date"),
        Index("networkEntityId", "date")
    ]
)
data class WorkLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val networkEntityId: Long,
    val title: String,
    val description: String = "",
    val category: String,
    val location: String = "",
    val date: Long,
    val startTime: Long? = null,
    val endTime: Long? = null,
    val income: Double = 0.0,
    val advancePaid: Double = 0.0,
    val expense: Double = 0.0,
    val workerCost: Double = 0.0,
    val equipmentCost: Double = 0.0,
    val transportCost: Double = 0.0,
    val paidAmount: Double = 0.0,
    val status: String,
    val priority: String = "Medium",
    val progress: Int = 0,
    val notes: String = "",
    @ColumnInfo(defaultValue = "0")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "SYNCED")
    val syncState: String = "SYNCED",
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Boolean = false
)
