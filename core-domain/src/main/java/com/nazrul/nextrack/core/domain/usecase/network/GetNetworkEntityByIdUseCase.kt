package com.nazrul.nextrack.core.domain.usecase.network

import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import javax.inject.Inject

class GetNetworkEntityByIdUseCase @Inject constructor(
    private val repository: NetworkRepository
) {
    suspend operator fun invoke(id: Long): NetworkEntity? {
        return repository.getEntityById(id)
    }
}
