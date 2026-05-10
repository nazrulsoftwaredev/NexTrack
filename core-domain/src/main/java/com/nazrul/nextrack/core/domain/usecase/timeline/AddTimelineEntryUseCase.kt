package com.nazrul.nextrack.core.domain.usecase.timeline

import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.repository.TimelineRepository
import javax.inject.Inject

class AddTimelineEntryUseCase @Inject constructor(
    private val repository: TimelineRepository
) {
    suspend operator fun invoke(entry: TimelineEntry) {
        repository.insertTimelineEntry(entry)
    }

    suspend operator fun invoke(
        title: String,
        content: String,
        type: String,
        linkedId: Long? = null
    ) {
        repository.insertTimelineEntry(
            TimelineEntry(
                title = title,
                content = content,
                type = type,
                timestamp = System.currentTimeMillis(),
                linkedId = linkedId
            )
        )
    }
}
