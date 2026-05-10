package com.nazrul.nextrack.core.domain.usecase.goal

import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.repository.GoalRepository
import javax.inject.Inject

class AddGoalUseCase @Inject constructor(
    private val repository: GoalRepository
) {
    suspend operator fun invoke(goal: Goal): Long = repository.insertGoal(goal)
}
