package com.nazrul.nextrack.core.domain.model

data class Item(
    val id: Long = 0,
    val name: String,
    val price: Double,
    val category: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
