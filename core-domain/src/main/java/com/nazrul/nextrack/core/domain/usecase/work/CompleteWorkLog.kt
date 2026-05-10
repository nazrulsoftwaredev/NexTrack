package com.nazrul.nextrack.core.domain.usecase.work

import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.TimelineRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.service.AutomationService
import javax.inject.Inject

class CompleteWorkLog @Inject constructor(
    private val workLogRepository: WorkLogRepository,
    private val timelineRepository: TimelineRepository,
    private val automationService: AutomationService
) {
    suspend operator fun invoke(workLog: WorkLog) {
        // 1. Update status
        val completedWork = workLog.copy(status = "Completed")
        workLogRepository.updateWorkLog(completedWork)

        // 2. Add to timeline
        timelineRepository.insertTimelineEntry(
            TimelineEntry(
                title = "Work Completed: ${workLog.title}",
                content = "Income: ${workLog.income}৳",
                type = "WORK",
                timestamp = System.currentTimeMillis(),
                linkedId = workLog.id
            )
        )

        // 3. Trigger Automation
        automationService.onWorkCompleted(completedWork)
    }
}
