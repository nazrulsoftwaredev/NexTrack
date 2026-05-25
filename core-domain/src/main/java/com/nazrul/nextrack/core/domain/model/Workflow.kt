package com.nazrul.nextrack.core.domain.model

data class WorkflowTemplate(
    val id: Long = 0,
    val name: String,
    val category: String,
    val steps: List<WorkflowStep> = emptyList()
)

data class WorkflowStep(
    val id: Long = 0,
    val templateId: Long = 0,
    val title: String,
    val description: String = "",
    val order: Int
)

data class WorkLogStep(
    val id: Long = 0,
    val workLogId: Long,
    val title: String,
    val description: String = "",
    val order: Int,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val isDeleted: Boolean = false
)
