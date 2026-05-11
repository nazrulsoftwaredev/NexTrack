package com.nazrul.nextrack.core.database.entity

import androidx.room.Embedded
import androidx.room.Relation

data class DueWithPayments(
    @Embedded
    val due: DueEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "dueId"
    )
    val payments: List<DuePaymentEntity>,

    @Relation(
        parentColumn = "id",
        entityColumn = "dueId"
    )
    val items: List<DueItemEntity> = emptyList()
)
