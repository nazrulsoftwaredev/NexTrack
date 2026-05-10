package com.nazrul.nextrack.core.domain.usecase.work

import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import javax.inject.Inject

class AddWorkLogUseCase @Inject constructor(
    private val repository: WorkLogRepository,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase
) {
    suspend operator fun invoke(workLog: WorkLog) {
        val id = repository.insertWorkLog(workLog)

        addTimelineEntryUseCase(
            title = "New Work: ${workLog.title}",
            content = "Category: ${workLog.category}${if (workLog.description.isNotBlank()) " - ${workLog.description}" else ""}",
            type = "WORK",
            linkedId = id
        )
    }
}
