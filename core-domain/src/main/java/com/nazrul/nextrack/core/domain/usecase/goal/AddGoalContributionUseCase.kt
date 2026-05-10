package com.nazrul.nextrack.core.domain.usecase.goal

import com.nazrul.nextrack.core.domain.repository.GoalRepository
import javax.inject.Inject

class AddGoalContributionUseCase @Inject constructor(
    private val repository: GoalRepository
) {
    suspend operator fun invoke(goalId: Long, amount: Double, walletId: Long) {
        repository.addGoalContribution(goalId, amount, walletId)
    }
}
