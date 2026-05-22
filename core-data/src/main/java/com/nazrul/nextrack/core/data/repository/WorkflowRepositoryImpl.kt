package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.database.dao.WorkflowDao
import com.nazrul.nextrack.core.database.dao.WorkLogStepDao
import com.nazrul.nextrack.core.database.entity.toEntity
import com.nazrul.nextrack.core.database.entity.toModel
import com.nazrul.nextrack.core.domain.model.WorkLogStep
import com.nazrul.nextrack.core.domain.model.WorkflowTemplate
import com.nazrul.nextrack.core.domain.repository.WorkflowRepository
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkflowRepositoryImpl @Inject constructor(
    private val workflowDao: WorkflowDao,
    private val workLogStepDao: WorkLogStepDao,
    private val syncTrigger: SyncTrigger,
) : WorkflowRepository {

    override fun getAllTemplates(): Flow<List<WorkflowTemplate>> =
        workflowDao.getAllTemplates().map { list ->
            list.map { it.toModel() }
        }

    override suspend fun getTemplateByCategory(category: String): WorkflowTemplate? =
        workflowDao.getTemplateByCategory(category)

    override suspend fun saveTemplate(template: WorkflowTemplate) {
        workflowDao.insertTemplateWithSteps(
            template.toEntity(),
            template.steps.map { it.toEntity(0) } // templateId is handled by DAO @Transaction
        )
        // Syncing templates might be optional but good for multi-device consistency
        syncTrigger.onDataChanged(
            "workflow_templates",
            template.category,
            mapOf(
                "name" to template.name,
                "category" to template.category,
                "steps" to template.steps.map { mapOf("title" to it.title, "order" to it.order) }
            )
        )
    }

    override suspend fun deleteTemplate(template: WorkflowTemplate) {
        workflowDao.deleteTemplate(template.toEntity())
        syncTrigger.onDataDeleted("workflow_templates", template.category)
    }

    override fun getStepsForWorkLog(workLogId: Long): Flow<List<WorkLogStep>> =
        workLogStepDao.getStepsForWorkLog(workLogId).map { list -> list.map { it.toModel() } }

    override suspend fun insertWorkLogSteps(steps: List<WorkLogStep>) {
        val entities = steps.map { it.toEntity() }
        workLogStepDao.insertSteps(entities)
        // Sync each step individually with correct fields
        if (steps.isNotEmpty()) {
            val workLogId = steps.first().workLogId
            val inserted = workLogStepDao.getStepsForWorkLog(workLogId).first()
            inserted.forEach { entity ->
                syncTrigger.onDataChanged("work_log_steps", entity.id.toString(), mapOf(
                    "id" to entity.id, "workLogId" to entity.workLogId, "title" to entity.title,
                    "description" to entity.description, "stepOrder" to entity.stepOrder,
                    "isCompleted" to entity.isCompleted, "completedAt" to entity.completedAt
                ))
            }
        }
    }

    override suspend fun updateWorkLogStep(step: WorkLogStep) {
        workLogStepDao.updateStep(step.toEntity())
        syncTrigger.onDataChanged("work_log_steps", step.id.toString(), mapOf(
            "id" to step.id, "workLogId" to step.workLogId, "title" to step.title,
            "description" to step.description, "stepOrder" to step.order,
            "isCompleted" to step.isCompleted, "completedAt" to step.completedAt
        ))
    }

    override suspend fun insertWorkLogStep(step: WorkLogStep): Long {
        val id = workLogStepDao.insertStep(step.toEntity())
        syncTrigger.onDataChanged("work_log_steps", id.toString(), mapOf(
            "id" to id, "workLogId" to step.workLogId, "title" to step.title,
            "description" to step.description, "stepOrder" to step.order,
            "isCompleted" to step.isCompleted, "completedAt" to step.completedAt
        ))
        return id
    }

    override suspend fun deleteWorkLogStep(step: WorkLogStep) {
        workLogStepDao.deleteStep(step.toEntity())
        syncTrigger.onDataDeleted("work_log_steps", step.id.toString())
    }

    override suspend fun deleteStepsForWorkLog(workLogId: Long) {
        workLogStepDao.deleteStepsForWorkLog(workLogId)
    }
}
