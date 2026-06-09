package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.database.dao.ItemDao
import com.nazrul.nextrack.core.database.entity.ItemEntity
import com.nazrul.nextrack.core.domain.model.Item
import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.domain.repository.ItemRepository
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ItemRepositoryImpl @Inject constructor(
    private val dao: ItemDao,
    private val syncTrigger: SyncTrigger
) : ItemRepository {

    override fun getAllItems(): Flow<List<Item>> =
        dao.getAllItems().map { list -> list.map { it.toModel() } }

    override suspend fun insertItem(item: Item): Long {
        val id = dao.insertItem(item.toEntity())
        syncTrigger.onDataChanged("items", id.toString(), mapOf(
            "id" to id, "name" to item.name, "price" to Money.toCents(item.price),
            "category" to item.category, "createdAt" to item.createdAt
        ))
        return id
    }

    override suspend fun updateItem(item: Item) {
        dao.updateItem(item.toEntity())
        syncTrigger.onDataChanged("items", item.id.toString(), mapOf(
            "id" to item.id, "name" to item.name, "price" to Money.toCents(item.price),
            "category" to item.category, "createdAt" to item.createdAt
        ))
    }

    override suspend fun deleteItem(item: Item) {
        dao.deleteItem(item.toEntity())
        syncTrigger.onDataDeleted("items", item.id.toString())
    }

    private fun ItemEntity.toModel() = Item(id = id, name = name, price = Money.toAmount(price), category = category, createdAt = createdAt)
    private fun Item.toEntity() = ItemEntity(id = id, name = name, price = Money.toCents(price), category = category, createdAt = createdAt)
}
