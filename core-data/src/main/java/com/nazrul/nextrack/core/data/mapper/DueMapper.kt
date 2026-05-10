package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.database.entity.DueEntity
import com.nazrul.nextrack.core.database.entity.DuePaymentEntity
import com.nazrul.nextrack.core.database.entity.DueWithPayments
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DuePayment

fun DueEntity.toModel(payments: List<DuePayment> = emptyList()): Due {
    return Due(
        id = id,
        networkEntityId = networkEntityId,
        type = DueType.valueOf(type),
        totalAmount = totalAmount,
        dueDate = dueDate,
        status = status,
        notes = notes,
        paymentHistory = payments
    )
}

fun Due.toEntity(): DueEntity {
    return DueEntity(
        id = id,
        networkEntityId = networkEntityId,
        type = type.name,
        totalAmount = totalAmount,
        dueDate = dueDate,
        status = status,
        notes = notes
    )
}

fun DuePaymentEntity.toModel(): DuePayment {
    return DuePayment(
        id = id,
        dueId = dueId,
        walletId = walletId,
        walletName = "", // Resolved later or through join
        amount = amount,
        paidAt = paidAt,
        note = note
    )
}

fun DuePayment.toEntity(): DuePaymentEntity {
    return DuePaymentEntity(
        id = id,
        dueId = dueId,
        walletId = walletId,
        amount = amount,
        paidAt = paidAt,
        note = note
    )
}

fun DueWithPayments.toModel(): Due {
    return due.toModel(payments = payments.map { it.toModel() })
}
