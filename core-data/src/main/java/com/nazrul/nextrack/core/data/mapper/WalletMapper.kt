package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.database.entity.WalletEntity as Entity
import com.nazrul.nextrack.core.domain.model.Wallet as Model

fun Entity.toModel(): Model {
    return Model(
        id = id,
        name = name,
        type = type,
        accountNumber = accountNumber,
        balance = balance,
        isDefault = isDefault
    )
}

fun Model.toEntity(): Entity {
    return Entity(
        id = id,
        name = name,
        type = type,
        accountNumber = accountNumber,
        balance = balance,
        isDefault = isDefault
    )
}
