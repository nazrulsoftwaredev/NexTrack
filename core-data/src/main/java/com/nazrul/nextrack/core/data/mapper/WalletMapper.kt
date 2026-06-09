package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.database.entity.WalletEntity as Entity
import com.nazrul.nextrack.core.domain.model.Wallet as Model

fun Entity.toModel(): Model {
    return Model(
        id = id,
        name = name,
        type = type,
        accountNumber = accountNumber,
        initialBalance = Money.toAmount(initialBalance),
        balance = Money.toAmount(balance),
        isDefault = isDefault,
        isRemovable = isRemovable,
        createdAt = createdAt
    )
}

fun Model.toEntity(): Entity {
    return Entity(
        id = id,
        name = name,
        type = type,
        accountNumber = accountNumber,
        initialBalance = Money.toCents(initialBalance),
        balance = Money.toCents(balance),
        isDefault = isDefault,
        isRemovable = isRemovable,
        createdAt = createdAt
    )
}

fun Entity.toSyncMap(): Map<String, Any?> {
    return mapOf(
        "id" to id,
        "name" to name,
        "type" to type,
        "accountNumber" to accountNumber,
        "balance" to balance,
        "initialBalance" to initialBalance,
        "isDefault" to isDefault,
        "isRemovable" to isRemovable,
        "updatedAt" to updatedAt
    )
}
