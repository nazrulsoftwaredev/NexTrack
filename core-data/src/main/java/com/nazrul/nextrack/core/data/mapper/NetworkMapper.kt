package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.database.entity.NetworkEntityWithSummary
import com.nazrul.nextrack.core.domain.model.NetworkMemberUiModel
import com.nazrul.nextrack.core.database.entity.NetworkEntity as Entity
import com.nazrul.nextrack.core.domain.model.NetworkEntity as Model

fun NetworkEntityWithSummary.toUiModel(): NetworkMemberUiModel {
    return NetworkMemberUiModel(
        entity = entity.toModel(),
        balance = Money.toAmount(totalReceivable - totalPayable),
        lastActivity = lastActivity,
        totalReceivable = Money.toAmount(totalReceivable),
        totalPayable = Money.toAmount(totalPayable),
        transactionCount = transactionCount
    )
}

fun Entity.toModel(): Model {
    return Model(
        id = id,
        name = name,
        nickname = nickname,
        phone = phone,
        whatsapp = whatsapp,
        email = email,
        photoUrl = photoUrl,
        relationshipType = relationshipType,
        companyName = companyName,
        jobTitle = jobTitle,
        businessType = businessType,
        serviceNeeded = serviceNeeded,
        address = address,
        facebookPage = facebookPage,
        website = website,
        currentProject = currentProject,
        projectType = projectType,
        eventDate = eventDate,
        equipmentInstalled = equipmentInstalled,
        budget = Money.toAmountOrNull(budget),
        paymentStatus = paymentStatus,
        creditLimit = Money.toAmountOrNull(creditLimit),
        defaultPaymentMethod = defaultPaymentMethod,
        totalBusinessValue = Money.toAmount(totalBusinessValue),
        lastInteraction = lastInteraction,
        trustLevel = trustLevel,
        interactionCount = interactionCount,
        trustScore = trustScore,
        responseRate = responseRate,
        paymentSpeedScore = paymentSpeedScore,
        lastContactDate = lastContactDate,
        relationshipStrength = relationshipStrength,
        notes = notes,
        tags = if (tags.isEmpty()) emptyList() else tags.split(","),
        createdAt = createdAt
    )
}

fun Model.toEntity(): Entity {
    return Entity(
        id = id,
        name = name,
        nickname = nickname,
        phone = phone,
        whatsapp = whatsapp,
        email = email,
        photoUrl = photoUrl,
        relationshipType = relationshipType,
        companyName = companyName,
        jobTitle = jobTitle,
        businessType = businessType,
        serviceNeeded = serviceNeeded,
        address = address,
        facebookPage = facebookPage,
        website = website,
        currentProject = currentProject,
        projectType = projectType,
        eventDate = eventDate,
        equipmentInstalled = equipmentInstalled,
        budget = Money.toCentsOrNull(budget),
        paymentStatus = paymentStatus,
        creditLimit = Money.toCentsOrNull(creditLimit),
        defaultPaymentMethod = defaultPaymentMethod,
        totalBusinessValue = Money.toCents(totalBusinessValue),
        lastInteraction = lastInteraction,
        trustLevel = trustLevel,
        interactionCount = interactionCount,
        trustScore = trustScore,
        responseRate = responseRate,
        paymentSpeedScore = paymentSpeedScore,
        lastContactDate = lastContactDate,
        relationshipStrength = relationshipStrength,
        notes = notes,
        tags = tags.joinToString(","),
        createdAt = createdAt
    )
}
