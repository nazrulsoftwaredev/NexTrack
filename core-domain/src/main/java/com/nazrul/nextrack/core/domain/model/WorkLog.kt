package com.nazrul.nextrack.core.domain.model

data class WorkLog(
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
    val status: String,
    val priority: String = "Medium",
    val progress: Int = 0,
    val notes: String = ""
)
