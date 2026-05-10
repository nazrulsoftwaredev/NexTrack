package com.nazrul.nextrack.core.domain.usecase.work

import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetWorkLogsUseCase @Inject constructor(
    private val repository: WorkLogRepository
) {
    operator fun invoke(): Flow<List<WorkLog>> {
        return repository.getAllWorkLogs()
    }
}
