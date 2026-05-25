package com.nazrul.nextrack.core.database.entity

import androidx.room.*
import com.nazrul.nextrack.core.domain.model.WorkflowStep
import com.nazrul.nextrack.core.domain.model.WorkflowTemplate
import com.nazrul.nextrack.core.domain.model.WorkLogStep

@Entity(
    tableName = "workflow_templates",
    indices = [Index("category", unique = true)]
)
data class WorkflowTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val category: String
)

@Entity(
    tableName = "workflow_steps",
    foreignKeys = [
        ForeignKey(
            entity = WorkflowTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("templateId"),
        Index("templateId", "title", unique = true)
    ]
)
data class WorkflowStepEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val templateId: Long,
    val title: String,
    val description: String = "",
    val stepOrder: Int
)

@Entity(
    tableName = "work_log_steps",
    indices = [
        Index("workLogId"),
        Index("workLogId", "title", unique = true),
        Index(value = ["isDeleted", "workLogId"])
    ]
)
data class WorkLogStepEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val workLogId: Long,
    val title: String,
    val description: String = "",
    val stepOrder: Int,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    @ColumnInfo(defaultValue = "0")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "SYNCED")
    val syncState: String = "SYNCED",
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Boolean = false
)

data class WorkflowTemplateWithSteps(
    @Embedded val template: WorkflowTemplateEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "templateId"
    )
    val steps: List<WorkflowStepEntity>
)

// Mappers
fun WorkflowTemplateEntity.toModel(steps: List<WorkflowStepEntity> = emptyList()) = WorkflowTemplate(
    id = id,
    name = name,
    category = category,
    steps = steps.map { it.toModel() }
)

fun WorkflowTemplateWithSteps.toModel() = template.toModel(steps)

fun WorkflowStepEntity.toModel() = WorkflowStep(
    id = id,
    templateId = templateId,
    title = title,
    description = description,
    order = stepOrder
)

fun WorkLogStepEntity.toModel() = WorkLogStep(
    id = id,
    workLogId = workLogId,
    title = title,
    description = description,
    order = stepOrder,
    isCompleted = isCompleted,
    completedAt = completedAt,
    isDeleted = isDeleted
)

fun WorkflowTemplate.toEntity() = WorkflowTemplateEntity(
    id = id,
    name = name,
    category = category
)

fun WorkflowStep.toEntity(templateId: Long) = WorkflowStepEntity(
    id = id,
    templateId = templateId,
    title = title,
    description = description,
    stepOrder = order
)

fun WorkLogStep.toEntity() = WorkLogStepEntity(
    id = id,
    workLogId = workLogId,
    title = title,
    description = description,
    stepOrder = order,
    isCompleted = isCompleted,
    completedAt = completedAt,
    isDeleted = isDeleted
)
