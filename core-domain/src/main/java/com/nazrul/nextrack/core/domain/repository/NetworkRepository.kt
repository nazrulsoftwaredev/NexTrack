package com.nazrul.nextrack.core.domain.repository

import androidx.paging.PagingSource
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.NetworkMemberUiModel
import kotlinx.coroutines.flow.Flow

interface NetworkRepository {
    fun getAllEntities(): Flow<List<NetworkEntity>>
    fun getEntitiesWithSummariesPaged(query: String? = null, category: String? = null): PagingSource<Int, NetworkMemberUiModel>
    fun getRecentEntitiesWithSummaries(): Flow<List<NetworkMemberUiModel>>
    fun getActiveEntitiesWithSummaries(): Flow<List<NetworkMemberUiModel>>
    fun getTopEntitiesWithSummaries(): Flow<List<NetworkMemberUiModel>>
    fun getTotalNetworkBalance(): Flow<Double>
    fun getTotalReceivable(): Flow<Double>
    fun getTotalPayable(): Flow<Double>
    fun getTotalContactCount(): Flow<Int>
    fun getActiveDueCount(): Flow<Int>
    suspend fun getEntityById(id: Long): NetworkEntity?
    fun getEntityFlow(id: Long): Flow<NetworkEntity?>
    suspend fun insertEntity(entity: NetworkEntity)
    suspend fun updateEntity(entity: NetworkEntity)
    suspend fun deleteEntity(entity: NetworkEntity)
}
