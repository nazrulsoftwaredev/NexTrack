package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.WorkflowStep
import com.nazrul.nextrack.core.domain.model.WorkflowTemplate
import com.nazrul.nextrack.core.domain.model.WorkLogStep
import kotlinx.coroutines.flow.Flow

interface WorkflowRepository {
    // Templates
    fun getAllTemplates(): Flow<List<WorkflowTemplate>>
    suspend fun getTemplateByCategory(category: String): WorkflowTemplate?
    suspend fun saveTemplate(template: WorkflowTemplate)
    suspend fun deleteTemplate(template: WorkflowTemplate)

    // Project Steps
    fun getStepsForWorkLog(workLogId: Long): Flow<List<WorkLogStep>>
    suspend fun insertWorkLogSteps(steps: List<WorkLogStep>)
    suspend fun updateWorkLogStep(step: WorkLogStep)
    suspend fun deleteStepsForWorkLog(workLogId: Long)
}
