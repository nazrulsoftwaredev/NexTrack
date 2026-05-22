package com.nazrul.nextrack.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "network_entities",
    indices = [
        Index("name"),
        Index("phone"),
        Index("relationshipType"),
        Index("jobTitle")
    ]
)
data class NetworkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // Identity
    val name: String,
    val nickname: String? = null,
    val phone: String,
    val whatsapp: String? = null,
    val email: String? = null,
    val photoUrl: String? = null,
    
    // Relationship
    val relationshipType: String,
    
    // Business Info
    val companyName: String? = null,
    val jobTitle: String? = null,
    val businessType: String? = null,
    val serviceNeeded: String? = null,
    val address: String = "",
    val facebookPage: String? = null,
    val website: String? = null,
    
    // Project Information
    val currentProject: String? = null,
    val projectType: String? = null,
    val eventDate: Long? = null,
    val equipmentInstalled: String? = null,
    val budget: Double? = null,
    val paymentStatus: String? = null,
    
    // Financial Relationship
    val creditLimit: Double? = null,
    val defaultPaymentMethod: String? = null,
    val totalBusinessValue: Double = 0.0,
    val lastInteraction: Long = System.currentTimeMillis(),
    val trustLevel: Int = 0,

    // Relationship Intelligence
    val interactionCount: Int = 0,
    val trustScore: Float = 0f,
    val responseRate: Float = 0f,
    val paymentSpeedScore: Float = 0f,
    val lastContactDate: Long? = null,
    val relationshipStrength: Float = 0f,
    
    // Others
    val notes: String = "",
    val tags: String = "", // Comma separated for now
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "SYNCED")
    val syncState: String = "SYNCED",
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Boolean = false
)

@Fts4(contentEntity = NetworkEntity::class)
@Entity(tableName = "network_entities_fts")
data class NetworkEntityFts(
    val name: String,
    val phone: String,
    val jobTitle: String?
)
