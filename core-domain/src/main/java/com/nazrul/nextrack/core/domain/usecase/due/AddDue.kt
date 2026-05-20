package com.nazrul.nextrack.core.domain.usecase.due

import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.TimelineRepository
import javax.inject.Inject

class AddDue @Inject constructor(
    private val dueRepository: DueRepository,
    private val timelineRepository: TimelineRepository
) {
    suspend operator fun invoke(due: Due): Long {
        val id = dueRepository.insertDue(due)
        
        timelineRepository.insertTimelineEntry(
            TimelineEntry(
                title = "New Due Added",
                content = "Amount: ${due.totalAmount}৳",
                type = "DUE",
                timestamp = System.currentTimeMillis()
            )
        )
        
        return id
    }
}
