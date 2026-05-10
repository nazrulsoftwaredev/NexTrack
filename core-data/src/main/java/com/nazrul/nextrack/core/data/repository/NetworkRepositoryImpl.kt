package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.NetworkDao
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class NetworkRepositoryImpl @Inject constructor(
    private val dao: NetworkDao
) : NetworkRepository {
    override fun getAllEntities(): Flow<List<NetworkEntity>> {
        return dao.getAllEntities().map { list -> list.map { it.toModel() } }
    }

    override suspend fun getEntityById(id: Long): NetworkEntity? {
        return dao.getEntityById(id)?.toModel()
    }

    override suspend fun insertEntity(entity: NetworkEntity) {
        dao.insertEntity(entity.toEntity())
    }

    override suspend fun updateEntity(entity: NetworkEntity) {
        dao.updateEntity(entity.toEntity())
    }

    override suspend fun deleteEntity(entity: NetworkEntity) {
        dao.deleteEntity(entity.toEntity())
    }
}
