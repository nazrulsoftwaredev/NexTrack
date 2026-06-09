package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.domain.money.Money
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
        income = Money.toAmount(income),
        advancePaid = Money.toAmount(advancePaid),
        expense = Money.toAmount(expense),
        workerCost = Money.toAmount(workerCost),
        equipmentCost = Money.toAmount(equipmentCost),
        transportCost = Money.toAmount(transportCost),
        paidAmount = Money.toAmount(paidAmount),
        status = status,
        priority = priority,
        progress = progress,
        notes = notes,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        confirmedAt = confirmedAt,
        cancelledAt = cancelledAt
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
        income = Money.toCents(income),
        advancePaid = Money.toCents(advancePaid),
        expense = Money.toCents(expense),
        workerCost = Money.toCents(workerCost),
        equipmentCost = Money.toCents(equipmentCost),
        transportCost = Money.toCents(transportCost),
        paidAmount = Money.toCents(paidAmount),
        status = status,
        priority = priority,
        progress = progress,
        notes = notes,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        confirmedAt = confirmedAt,
        cancelledAt = cancelledAt
    )
}
