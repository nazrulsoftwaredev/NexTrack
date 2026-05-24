package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.database.entity.TransactionEntity as Entity
import com.nazrul.nextrack.core.domain.model.Transaction as Model

fun Entity.toModel(): Model {
    return Model(
        id = id,
        walletId = walletId,
        networkEntityId = networkEntityId,
        workLogId = workLogId,
        amount = Money.toAmount(amount),
        fee = Money.toAmount(fee),
        balanceAfter = Money.toAmountOrNull(balanceAfter),
        merchant = merchant,
        date = date,
        category = category,
        note = note,
        type = type,
        transactionId = transactionId
    )
}

fun Model.toEntity(): Entity {
    return Entity(
        id = id,
        walletId = walletId,
        networkEntityId = networkEntityId,
        workLogId = workLogId,
        amount = Money.toCents(amount),
        fee = Money.toCents(fee),
        balanceAfter = Money.toCentsOrNull(balanceAfter),
        merchant = merchant,
        date = date,
        category = category,
        note = note,
        type = type,
        transactionId = transactionId
    )
}
