package com.nazrul.nextrack.core.domain.model

data class NetworkEntity(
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
    val tags: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)
