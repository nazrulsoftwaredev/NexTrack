package com.nazrul.nextrack.core.domain.usecase.work

import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.repository.WorkflowRepository
import com.nazrul.nextrack.core.domain.usecase.timeline.AddTimelineEntryUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class AddWorkLogUseCaseTest {

    private lateinit var useCase: AddWorkLogUseCase
    private val repository: WorkLogRepository = mockk()
    private val workflowRepository: WorkflowRepository = mockk()
    private val addTimelineEntryUseCase: AddTimelineEntryUseCase = mockk()

    @Before
    fun setUp() {
        useCase = AddWorkLogUseCase(repository, workflowRepository, addTimelineEntryUseCase)
    }

    @Test
    fun `invoke should insert work log and add timeline entry`() = runTest {
        // Given
        val workLog = WorkLog(
            id = 0,
            networkEntityId = 1L,
            title = "Test Work",
            category = "Repair",
            date = 123456789L,
            status = "Scheduled"
        )
        coEvery { repository.insertWorkLog(any()) } returns 1L
        coEvery { workflowRepository.getTemplateByCategory(any()) } returns null
        coEvery { addTimelineEntryUseCase(any(), any(), any(), any()) } returns Unit

        // When
        useCase(workLog)

        // Then
        coVerify { repository.insertWorkLog(workLog) }
        coVerify { 
            addTimelineEntryUseCase(
                title = "New Work: Test Work",
                content = "Category: Repair",
                type = "WORK",
                linkedId = 1L
            ) 
        }
    }
}
