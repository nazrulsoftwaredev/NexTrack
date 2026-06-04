package com.nazrul.nextrack.core.domain.usecase.network

import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import javax.inject.Inject

class AddNetworkEntityUseCase @Inject constructor(
    private val repository: NetworkRepository
) {
    suspend operator fun invoke(entity: NetworkEntity): com.nazrul.nextrack.core.common.result.NexResult<Unit> = try {
        repository.insertEntity(entity)
        com.nazrul.nextrack.core.common.result.NexResult.Success(Unit)
    } catch (e: android.database.sqlite.SQLiteFullException) {
        com.nazrul.nextrack.core.common.result.NexResult.Error(com.nazrul.nextrack.core.common.result.NexException.DatabaseException("Device storage is full. Please free up space and try again.", e))
    } catch (e: Exception) {
        com.nazrul.nextrack.core.common.result.NexResult.Error(com.nazrul.nextrack.core.common.result.NexException.DatabaseException("Failed to add contact", e))
    }
}
