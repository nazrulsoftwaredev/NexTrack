package com.nazrul.nextrack.core.domain.usecase.work

import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import javax.inject.Inject

class UpdateWorkLogUseCase @Inject constructor(
    private val repository: WorkLogRepository
) {
    suspend operator fun invoke(workLog: WorkLog) {
        repository.updateWorkLog(workLog)
    }
}
