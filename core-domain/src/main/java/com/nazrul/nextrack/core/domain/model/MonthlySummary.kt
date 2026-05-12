package com.nazrul.nextrack.core.domain.model

data class MonthlySummary(
    val monthYear: String, // MM/YYYY
    val count: Int,
    val netAmount: Double
)
