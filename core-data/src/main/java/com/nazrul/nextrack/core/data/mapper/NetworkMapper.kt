package com.nazrul.nextrack.core.data.mapper

import com.nazrul.nextrack.core.database.entity.NetworkEntity as Entity
import com.nazrul.nextrack.core.domain.model.NetworkEntity as Model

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
        budget = budget,
        paymentStatus = paymentStatus,
        creditLimit = creditLimit,
        defaultPaymentMethod = defaultPaymentMethod,
        totalBusinessValue = totalBusinessValue,
        lastInteraction = lastInteraction,
        trustLevel = trustLevel,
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
        budget = budget,
        paymentStatus = paymentStatus,
        creditLimit = creditLimit,
        defaultPaymentMethod = defaultPaymentMethod,
        totalBusinessValue = totalBusinessValue,
        lastInteraction = lastInteraction,
        trustLevel = trustLevel,
        notes = notes,
        tags = tags.joinToString(","),
        createdAt = createdAt
    )
}
