package com.nazrul.nextrack.core.domain.usecase.due

import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.repository.DueRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetDuesUseCase @Inject constructor(
    private val repository: DueRepository
) {
    operator fun invoke(): Flow<List<Due>> {
        return repository.getAllDues()
    }
}
