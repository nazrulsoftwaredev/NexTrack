package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.database.entity.GoalEntity
import com.nazrul.nextrack.core.domain.model.Goal

fun GoalEntity.toExternalModel() = Goal(
    id = id,
    title = title,
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    deadline = deadline,
    createdAt = createdAt,
    isCompleted = isCompleted,
    color = color
)

fun Goal.toEntity() = GoalEntity(
    id = id,
    title = title,
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    deadline = deadline,
    createdAt = createdAt,
    isCompleted = isCompleted,
    color = color
)
