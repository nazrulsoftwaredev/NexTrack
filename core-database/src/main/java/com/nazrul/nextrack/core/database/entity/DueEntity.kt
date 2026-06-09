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
        ),
        ForeignKey(
            entity = WorkLogEntity::class,
            parentColumns = ["id"],
            childColumns = ["workLogId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("networkEntityId"),
        Index("dueDate"),
        Index("type"),
        Index("workLogId"),
        Index(value = ["isDeleted", "dueDate"]),
        Index(value = ["status", "dueDate"])
    ]
)
data class DueEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val networkEntityId: Long,
    val type: String,
    val subType: String? = null,
    val totalAmount: Long,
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
