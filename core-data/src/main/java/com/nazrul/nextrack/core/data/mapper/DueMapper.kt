package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.PayableSubType
import com.nazrul.nextrack.core.database.entity.DueEntity
import com.nazrul.nextrack.core.database.entity.DueItemEntity
import com.nazrul.nextrack.core.database.entity.DuePaymentEntity
import com.nazrul.nextrack.core.database.entity.DueWithPayments
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DueItem
import com.nazrul.nextrack.core.domain.model.DuePayment

fun DueEntity.toModel(payments: List<DuePayment> = emptyList(), items: List<DueItem> = emptyList()): Due {
    return Due(
        id = id,
        networkEntityId = networkEntityId,
        type = DueType.valueOf(type),
        subType = subType?.let { PayableSubType.valueOf(it) },
        totalAmount = Money.toAmount(totalAmount),
        dueDate = dueDate,
        status = status,
        notes = notes,
        workLogId = workLogId,
        paymentHistory = payments,
        items = items
    )
}

fun Due.toEntity(updatedAt: Long = System.currentTimeMillis()): DueEntity {
    return DueEntity(
        id = id,
        networkEntityId = networkEntityId,
        type = type.name,
        subType = subType?.name,
        totalAmount = Money.toCents(totalAmount),
        dueDate = dueDate,
        status = status,
        notes = notes,
        workLogId = workLogId,
        updatedAt = updatedAt
    )
}

fun DuePaymentEntity.toModel(): DuePayment {
    return DuePayment(
        id = id,
        dueId = dueId,
        walletId = walletId,
        walletName = "",
        amount = Money.toAmount(amount),
        paidAt = paidAt,
        note = note
    )
}

fun DuePayment.toEntity(): DuePaymentEntity {
    return DuePaymentEntity(
        id = id,
        dueId = dueId,
        walletId = walletId,
        amount = Money.toCents(amount),
        paidAt = paidAt,
        note = note
    )
}

fun DueItemEntity.toModel(): DueItem {
    return DueItem(
        id = id,
        dueId = dueId,
        name = name,
        quantity = quantity,
        unitPrice = Money.toAmount(unitPrice),
        addedAt = addedAt,
        isPaid = isPaid
    )
}

fun DueItem.toEntity(): DueItemEntity {
    return DueItemEntity(
        id = id,
        dueId = dueId,
        name = name,
        quantity = quantity,
        unitPrice = Money.toCents(unitPrice),
        addedAt = addedAt,
        isPaid = isPaid
    )
}

fun DueWithPayments.toModel(): Due {
    return due.toModel(
        payments = payments.map { it.toModel() },
        items = items.map { it.toModel() }
    )
}
