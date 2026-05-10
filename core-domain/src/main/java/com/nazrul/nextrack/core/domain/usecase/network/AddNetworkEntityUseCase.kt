package com.nazrul.nextrack.core.domain.usecase.network

import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import javax.inject.Inject

class AddNetworkEntityUseCase @Inject constructor(
    private val repository: NetworkRepository
) {
    suspend operator fun invoke(entity: NetworkEntity) {
        repository.insertEntity(entity)
    }
}
