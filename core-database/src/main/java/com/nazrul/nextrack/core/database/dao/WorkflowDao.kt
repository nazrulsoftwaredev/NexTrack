package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.WorkflowStepEntity
import com.nazrul.nextrack.core.database.entity.WorkflowTemplateEntity
import com.nazrul.nextrack.core.database.entity.WorkflowTemplateWithSteps
import com.nazrul.nextrack.core.database.entity.toModel
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkflowDao {
    @Query("SELECT * FROM workflow_templates")
    fun getAllTemplateEntities(): Flow<List<WorkflowTemplateEntity>>

    @Query("SELECT * FROM workflow_templates")
    suspend fun getAllTemplateEntitiesSync(): List<WorkflowTemplateEntity>

    @Transaction
    @Query("SELECT * FROM workflow_templates")
    fun getAllTemplates(): Flow<List<WorkflowTemplateWithSteps>>

    @Query("SELECT * FROM workflow_templates WHERE LOWER(category) = LOWER(:category) LIMIT 1")
    suspend fun getTemplateEntityByCategory(category: String): WorkflowTemplateEntity?

    @Transaction
    @Query("SELECT * FROM workflow_templates WHERE LOWER(category) = LOWER(:category) LIMIT 1")
    suspend fun getTemplateWithStepsByCategory(category: String): WorkflowTemplateWithSteps?

    suspend fun getTemplateByCategory(category: String): com.nazrul.nextrack.core.domain.model.WorkflowTemplate? {
        return getTemplateWithStepsByCategory(category)?.toModel()
    }

    @Query("SELECT * FROM workflow_steps WHERE templateId = :templateId ORDER BY stepOrder ASC")
    fun getStepsForTemplate(templateId: Long): Flow<List<WorkflowStepEntity>>

    @Query("SELECT * FROM workflow_steps WHERE templateId = :templateId ORDER BY stepOrder ASC")
    suspend fun getStepsForTemplateSync(templateId: Long): List<WorkflowStepEntity>

    @Transaction
    suspend fun insertTemplateWithSteps(template: WorkflowTemplateEntity, steps: List<WorkflowStepEntity>) {
        // 1. Check if a template with this category already exists to avoid duplication
        val existing = getTemplateEntityByCategory(template.category)
        val templateId = if (existing != null) {
            // Update existing template
            insertTemplate(template.copy(id = existing.id))
            existing.id
        } else {
            // Insert new template
            insertTemplate(template)
        }
        
        // 2. Clear old steps and insert new ones
        deleteStepsForTemplate(templateId)
        insertSteps(steps.map { it.copy(id = 0, templateId = templateId) })
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: WorkflowTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<WorkflowStepEntity>)

    @Delete
    suspend fun deleteTemplate(template: WorkflowTemplateEntity)

    @Query("DELETE FROM workflow_steps WHERE templateId = :templateId")
    suspend fun deleteStepsForTemplate(templateId: Long)
}
