package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.NetworkEntity
import kotlinx.coroutines.flow.Flow

interface NetworkRepository {
    fun getAllEntities(): Flow<List<NetworkEntity>>
    suspend fun getEntityById(id: Long): NetworkEntity?
    suspend fun insertEntity(entity: NetworkEntity)
    suspend fun updateEntity(entity: NetworkEntity)
    suspend fun deleteEntity(entity: NetworkEntity)
}
