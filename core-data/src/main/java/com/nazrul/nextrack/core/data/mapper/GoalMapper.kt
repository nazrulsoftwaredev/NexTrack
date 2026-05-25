package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.database.entity.GoalEntity
import com.nazrul.nextrack.core.domain.model.Goal

fun GoalEntity.toExternalModel() = Goal(
    id = id,
    title = title,
    targetAmount = Money.toAmount(targetAmount),
    currentAmount = Money.toAmount(currentAmount),
    deadline = deadline,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isCompleted = isCompleted,
    color = color
)

fun Goal.toEntity() = GoalEntity(
    id = id,
    title = title,
    targetAmount = Money.toCents(targetAmount),
    currentAmount = Money.toCents(currentAmount),
    deadline = deadline,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isCompleted = isCompleted,
    color = color
)
