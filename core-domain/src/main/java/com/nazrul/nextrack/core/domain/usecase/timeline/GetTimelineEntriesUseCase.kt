package com.nazrul.nextrack.core.domain.usecase.timeline

import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.repository.TimelineRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetTimelineEntriesUseCase @Inject constructor(
    private val repository: TimelineRepository
) {
    operator fun invoke(): Flow<List<TimelineEntry>> {
        return repository.getAllTimelineEntries()
    }
}
