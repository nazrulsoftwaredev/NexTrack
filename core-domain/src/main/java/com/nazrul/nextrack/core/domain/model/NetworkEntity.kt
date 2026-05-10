package com.nazrul.nextrack.core.domain.model

data class NetworkEntity(
    val id: Long = 0,
    val name: String,
    val type: String,
    val phone: String,
    val address: String = "",
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val photoUrl: String? = null
)
