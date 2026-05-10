package com.nazrul.nextrack.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "network_entities")
data class NetworkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: String,
    val phone: String,
    val address: String = "",
    val notes: String = "",
    val tags: String = "", // Comma separated for now
    val photoUrl: String? = null
)
