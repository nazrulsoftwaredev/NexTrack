package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.database.entity.NotificationEntity as Entity
import com.nazrul.nextrack.core.domain.model.AppNotification as Model

fun Entity.toModel(): Model {
    return Model(
        id = id,
        title = title,
        content = content,
        type = type,
        timestamp = timestamp,
        isRead = isRead
    )
}

fun Model.toEntity(): Entity {
    return Entity(
        id = id,
        title = title,
        content = content,
        type = type,
        timestamp = timestamp,
        isRead = isRead
    )
}
