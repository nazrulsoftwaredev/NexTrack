package com.nazrul.nextrack.core.domain.usecase.goal

import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.repository.GoalRepository
import javax.inject.Inject

class GetGoalUseCase @Inject constructor(
    private val repository: GoalRepository
) {
    suspend operator fun invoke(id: Long): Goal? {
        return repository.getGoalById(id)
    }
}
