package com.nazrul.nextrack.core.domain.usecase.due

import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import javax.inject.Inject

class AddDueUseCase @Inject constructor(
    private val repository: DueRepository,
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase
) {
    suspend operator fun invoke(due: Due): Long {
        val id = repository.insertDue(due)

        addTimelineEntryUseCase(
            title = "New Due Entry",
            content = "Amount: ৳${due.totalAmount - due.paidAmount}",
            type = "DUE"
        )

        return id
    }
}
