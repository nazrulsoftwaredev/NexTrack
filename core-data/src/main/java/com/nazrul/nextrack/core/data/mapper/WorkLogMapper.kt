package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.database.entity.WorkLogEntity as Entity
import com.nazrul.nextrack.core.domain.model.WorkLog as Model

fun Entity.toModel(): Model {
    return Model(
        id = id,
        networkEntityId = networkEntityId,
        title = title,
        description = description,
        category = category,
        location = location,
        date = date,
        startTime = startTime,
        endTime = endTime,
        income = income,
        expense = expense,
        status = status,
        notes = notes
    )
}

fun Model.toEntity(): Entity {
    return Entity(
        id = id,
        networkEntityId = networkEntityId,
        title = title,
        description = description,
        category = category,
        location = location,
        date = date,
        startTime = startTime,
        endTime = endTime,
        income = income,
        expense = expense,
        status = status,
        notes = notes
    )
}
