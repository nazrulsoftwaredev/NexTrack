package com.nazrul.nextrack.core.domain.usecase.work

import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.model.WorkLogStep
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.repository.WorkflowRepository
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import javax.inject.Inject

class AddWorkLogUseCase @Inject constructor(
    private val repository: WorkLogRepository,
    private val workflowRepository: WorkflowRepository,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase
) {
    suspend operator fun invoke(workLog: WorkLog): Long {
        val id = repository.insertWorkLog(workLog)

        // Generate workflow steps if template exists
        val template = workflowRepository.getTemplateByCategory(workLog.category)
        template?.let { t ->
            // Clear any existing steps for this workLogId (safety against re-runs/retries)
            workflowRepository.deleteStepsForWorkLog(id)

            val steps = t.steps.map { step ->
                WorkLogStep(
                    workLogId = id,
                    title = step.title,
                    description = step.description,
                    order = step.order,
                    isCompleted = false
                )
            }
            if (steps.isNotEmpty()) {
                workflowRepository.insertWorkLogSteps(steps)
            }
        }

        addTimelineEntryUseCase(
            title = "New Work: ${workLog.title}",
            content = "Category: ${workLog.category}${if (workLog.description.isNotBlank()) " - ${workLog.description}" else ""}",
            type = "WORK",
            linkedId = id
        )
        return id
    }
}
