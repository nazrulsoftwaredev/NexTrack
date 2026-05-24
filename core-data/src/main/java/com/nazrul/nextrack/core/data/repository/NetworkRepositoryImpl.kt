package com.nazrul.nextrack.core.data.repository

import androidx.paging.PagingSource
import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.data.mapper.toUiModel
import com.nazrul.nextrack.core.database.dao.NetworkDao
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.NetworkMemberUiModel
import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class NetworkRepositoryImpl @Inject constructor(
    private val dao: NetworkDao,
    private val syncTrigger: SyncTrigger
) : NetworkRepository {
    override fun getAllEntities(): Flow<List<NetworkEntity>> {
        return dao.getAllEntities().map { list -> list.map { it.toModel() } }
    }

    override fun getEntitiesWithSummariesPaged(query: String?, category: String?): PagingSource<Int, NetworkMemberUiModel> {
        return object : PagingSource<Int, NetworkMemberUiModel>() {
            private val delegate = dao.getEntitiesWithSummariesPagedFiltered(query, category)

            init {
                delegate.registerInvalidatedCallback { invalidate() }
            }

            override fun getRefreshKey(state: androidx.paging.PagingState<Int, NetworkMemberUiModel>): Int? = 
                state.anchorPosition

            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, NetworkMemberUiModel> {
                return try {
                    val result = delegate.load(params)
                    when (result) {
                        is LoadResult.Page -> LoadResult.Page(
                            data = result.data.map { it.toUiModel() },
                            prevKey = result.prevKey,
                            nextKey = result.nextKey
                        )
                        is LoadResult.Error -> LoadResult.Error(result.throwable)
                        is LoadResult.Invalid -> LoadResult.Invalid()
                    }
                } catch (e: Exception) {
                    LoadResult.Error(e)
                }
            }
        }
    }

    override fun getRecentEntitiesWithSummaries(): Flow<List<NetworkMemberUiModel>> {
        return dao.getRecentEntitiesWithSummaries().map { list -> list.map { it.toUiModel() } }
    }

    override fun getActiveEntitiesWithSummaries(): Flow<List<NetworkMemberUiModel>> {
        return dao.getActiveEntitiesWithSummaries().map { list -> list.map { it.toUiModel() } }
    }

    override fun getTopEntitiesWithSummaries(): Flow<List<NetworkMemberUiModel>> {
        return dao.getTopEntitiesWithSummaries().map { list -> list.map { it.toUiModel() } }
    }

    override fun getTotalNetworkBalance(): Flow<Double> {
        return dao.getTotalNetworkBalance().map { value: Long? -> Money.toAmount(value ?: 0) }
    }

    override fun getTotalReceivable(): Flow<Double> {
        return dao.getTotalReceivable().map { value: Long? -> Money.toAmount(value ?: 0) }
    }

    override fun getTotalPayable(): Flow<Double> {
        return dao.getTotalPayable().map { value: Long? -> Money.toAmount(value ?: 0) }
    }

    override fun getTotalContactCount(): Flow<Int> {
        return dao.getTotalContactCount()
    }

    override fun getActiveDueCount(): Flow<Int> {
        return dao.getActiveDueCount()
    }

    override suspend fun getEntityById(id: Long): NetworkEntity? {
        return dao.getEntityById(id)?.toModel()
    }

    override fun getEntityFlow(id: Long): Flow<NetworkEntity?> {
        return dao.getEntityFlow(id).map { it?.toModel() }
    }

    override suspend fun insertEntity(entity: NetworkEntity) {
        val id = dao.insertEntity(entity.toEntity())
        syncTrigger.onDataChanged("network_entities", id.toString(), entity.copy(id = id).toSyncMap())
    }

    override suspend fun updateEntity(entity: NetworkEntity) {
        dao.updateEntity(entity.toEntity())
        syncTrigger.onDataChanged("network_entities", entity.id.toString(), entity.toSyncMap())
    }

    override suspend fun deleteEntity(entity: NetworkEntity) {
        dao.deleteEntity(entity.toEntity())
        syncTrigger.onDataDeleted("network_entities", entity.id.toString())
    }

    private fun NetworkEntity.toSyncMap(): Map<String, Any?> = mapOf(
        "id" to id, "name" to name, "nickname" to nickname, "phone" to phone,
        "whatsapp" to whatsapp, "email" to email, "photoUrl" to photoUrl,
        "relationshipType" to relationshipType, "companyName" to companyName,
        "jobTitle" to jobTitle, "businessType" to businessType, "serviceNeeded" to serviceNeeded,
        "address" to address, "facebookPage" to facebookPage, "website" to website,
        "currentProject" to currentProject, "projectType" to projectType,
        "eventDate" to eventDate, "equipmentInstalled" to equipmentInstalled,
        "budget" to budget, "paymentStatus" to paymentStatus,
        "creditLimit" to creditLimit, "defaultPaymentMethod" to defaultPaymentMethod,
        "totalBusinessValue" to totalBusinessValue, "lastInteraction" to lastInteraction,
        "trustLevel" to trustLevel, "notes" to notes, "tags" to tags.joinToString(","), "createdAt" to createdAt
    )
}
