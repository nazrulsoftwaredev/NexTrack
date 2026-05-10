package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.database.entity.NetworkEntity as Entity
import com.nazrul.nextrack.core.domain.model.NetworkEntity as Model

fun Entity.toModel(): Model {
    return Model(
        id = id,
        name = name,
        type = type,
        phone = phone,
        address = address,
        notes = notes,
        tags = if (tags.isEmpty()) emptyList() else tags.split(","),
        photoUrl = photoUrl
    )
}

fun Model.toEntity(): Entity {
    return Entity(
        id = id,
        name = name,
        type = type,
        phone = phone,
        address = address,
        notes = notes,
        tags = tags.joinToString(","),
        photoUrl = photoUrl
    )
}
