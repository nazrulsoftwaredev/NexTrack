package com.nazrul.nextrack.core.domain.usecase.goal

import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetGoalsUseCase @Inject constructor(
    private val repository: GoalRepository
) {
    operator fun invoke(): Flow<List<Goal>> = repository.getAllGoals()
}
