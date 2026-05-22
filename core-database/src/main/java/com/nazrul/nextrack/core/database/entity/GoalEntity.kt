package com.nazrul.nextrack.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "goals",
    indices = [Index("createdAt"), Index("isCompleted")]
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val deadline: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false,
    val color: Int = 0xFF00E676.toInt(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncState: String = "SYNCED",
    val isDeleted: Boolean = false
)
