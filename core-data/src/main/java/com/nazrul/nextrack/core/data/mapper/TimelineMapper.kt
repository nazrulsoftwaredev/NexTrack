package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.database.entity.TimelineEntity as Entity
import com.nazrul.nextrack.core.domain.model.TimelineEntry as Model

fun Entity.toModel(): Model {
    return Model(
        id = id,
        title = title,
        content = content,
        type = type,
        timestamp = timestamp,
        linkedId = linkedId,
        networkEntityId = networkEntityId
    )
}

fun Model.toEntity(): Entity {
    return Entity(
        id = id,
        title = title,
        content = content,
        type = type,
        timestamp = timestamp,
        linkedId = linkedId,
        networkEntityId = networkEntityId
    )
}
