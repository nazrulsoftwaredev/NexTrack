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
        val id = insertTemplate(template)
        deleteStepsForTemplate(id) // Clear existing if any
        insertSteps(steps.map { it.copy(templateId = id) })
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
