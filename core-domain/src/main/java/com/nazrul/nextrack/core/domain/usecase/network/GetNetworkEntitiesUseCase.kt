package com.nazrul.nextrack.core.domain.usecase.network

import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetNetworkEntitiesUseCase @Inject constructor(
    private val repository: NetworkRepository
) {
    operator fun invoke(): Flow<List<NetworkEntity>> {
        return repository.getAllEntities()
    }
}
