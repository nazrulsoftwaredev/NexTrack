package com.nazrul.nextrack.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.nazrul.nextrack.core.database.entity.NetworkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NetworkDao {
    @Query("SELECT * FROM network_entities")
    fun getAllEntities(): Flow<List<NetworkEntity>>

    @Query("SELECT * FROM network_entities WHERE id = :id")
    suspend fun getEntityById(id: Long): NetworkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntity(entity: NetworkEntity)

    @Update
    suspend fun updateEntity(entity: NetworkEntity)

    @Delete
    suspend fun deleteEntity(entity: NetworkEntity)
}
