package com.nazrul.nextrack.core.sync.firestore

import com.google.firebase.firestore.DocumentSnapshot
import com.nazrul.nextrack.core.database.entity.*
import com.nazrul.nextrack.core.domain.money.Money

// --- Entity to Map ---

fun WalletEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "name" to name, "type" to type,
    "accountNumber" to accountNumber, "balance" to balance, "isDefault" to isDefault,
    "initialBalance" to initialBalance, "isRemovable" to isRemovable,
    "createdAt" to createdAt, "updatedAt" to updatedAt, "isDeleted" to isDeleted
)

fun NetworkEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "name" to name, "nickname" to nickname, "phone" to phone,
    "whatsapp" to whatsapp, "email" to email, "photoUrl" to photoUrl,
    "relationshipType" to relationshipType, "companyName" to companyName,
    "jobTitle" to jobTitle, "businessType" to businessType, "serviceNeeded" to serviceNeeded,
    "address" to address, "facebookPage" to facebookPage, "website" to website,
    "currentProject" to currentProject, "projectType" to projectType,
    "eventDate" to eventDate, "equipmentInstalled" to equipmentInstalled,
    "budget" to budget, "paymentStatus" to paymentStatus,
    "creditLimit" to creditLimit, "defaultPaymentMethod" to defaultPaymentMethod,
    "totalBusinessValue" to totalBusinessValue, "lastInteraction" to lastInteraction,
    "trustLevel" to trustLevel, "notes" to notes, "tags" to tags, "createdAt" to createdAt,
    "interactionCount" to interactionCount, "trustScore" to trustScore,
    "responseRate" to responseRate, "paymentSpeedScore" to paymentSpeedScore,
    "lastContactDate" to lastContactDate, "relationshipStrength" to relationshipStrength
)

fun WorkLogEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "networkEntityId" to networkEntityId, "title" to title,
    "description" to description, "category" to category, "location" to location,
    "date" to date, "startTime" to startTime, "endTime" to endTime,
    "income" to income, "advancePaid" to advancePaid, "expense" to expense,
    "workerCost" to workerCost, "equipmentCost" to equipmentCost,
    "transportCost" to transportCost, "paidAmount" to paidAmount,
    "status" to status, "priority" to priority,
    "progress" to progress, "notes" to notes, "updatedAt" to updatedAt,
    "isDeleted" to isDeleted
)

fun WorkLogStepEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "workLogId" to workLogId, "title" to title,
    "description" to description, "stepOrder" to stepOrder,
    "isCompleted" to isCompleted, "completedAt" to completedAt,
    "updatedAt" to updatedAt, "isDeleted" to isDeleted
)

fun TransactionEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "walletId" to walletId, "networkEntityId" to networkEntityId,
    "workLogId" to workLogId, "amount" to amount, "fee" to fee, "date" to date,
    "category" to category, "note" to note, "type" to type, "transactionId" to transactionId,
    "balanceAfter" to balanceAfter, "merchant" to merchant,
    "updatedAt" to updatedAt, "isDeleted" to isDeleted
)

fun DueEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "networkEntityId" to networkEntityId, "type" to type, "subType" to subType,
    "totalAmount" to totalAmount, "dueDate" to dueDate, "status" to status, "notes" to notes,
    "workLogId" to workLogId
)

fun DueItemEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "dueId" to dueId, "name" to name,
    "quantity" to quantity, "unitPrice" to unitPrice, "addedAt" to addedAt, "isPaid" to isPaid
)

fun DuePaymentEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "dueId" to dueId, "walletId" to walletId,
    "amount" to amount, "paidAt" to paidAt, "note" to note
)

fun TimelineEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "title" to title, "content" to content,
    "type" to type, "timestamp" to timestamp, "linkedId" to linkedId,
    "networkEntityId" to networkEntityId
)

fun GoalEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "title" to title, "targetAmount" to targetAmount,
    "currentAmount" to currentAmount, "deadline" to deadline,
    "createdAt" to createdAt, "isCompleted" to isCompleted, "color" to color,
    "updatedAt" to updatedAt, "isDeleted" to isDeleted
)

fun ItemEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "name" to name, "price" to price,
    "category" to category, "createdAt" to createdAt
)

// --- Document to Entity ---

fun DocumentSnapshot.toWalletEntity() = WalletEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    name = getString("name") ?: "",
    type = getString("type") ?: "",
    accountNumber = getString("accountNumber"),
    balance = Money.toCents(getDouble("balance") ?: 0.0),
    isDefault = getBoolean("isDefault") ?: false,
    initialBalance = Money.toCents(getDouble("initialBalance") ?: 0.0),
    isRemovable = getBoolean("isRemovable") ?: true
)

fun DocumentSnapshot.toNetworkEntity() = NetworkEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    name = getString("name") ?: "",
    nickname = getString("nickname"),
    phone = getString("phone") ?: "",
    whatsapp = getString("whatsapp"),
    email = getString("email"),
    photoUrl = getString("photoUrl"),
    relationshipType = getString("relationshipType") ?: "",
    companyName = getString("companyName"),
    jobTitle = getString("jobTitle"),
    businessType = getString("businessType"),
    serviceNeeded = getString("serviceNeeded"),
    address = getString("address") ?: "",
    facebookPage = getString("facebookPage"),
    website = getString("website"),
    currentProject = getString("currentProject"),
    projectType = getString("projectType"),
    eventDate = getLong("eventDate"),
    equipmentInstalled = getString("equipmentInstalled"),
    budget = getDouble("budget")?.let { Money.toCents(it) },
    paymentStatus = getString("paymentStatus"),
    creditLimit = getDouble("creditLimit")?.let { Money.toCents(it) },
    defaultPaymentMethod = getString("defaultPaymentMethod"),
    totalBusinessValue = Money.toCents(getDouble("totalBusinessValue") ?: 0.0),
    lastInteraction = getLong("lastInteraction") ?: System.currentTimeMillis(),
    trustLevel = getLong("trustLevel")?.toInt() ?: 0,
    notes = getString("notes") ?: "",
    tags = getString("tags") ?: "",
    createdAt = getLong("createdAt") ?: System.currentTimeMillis(),
    interactionCount = getLong("interactionCount")?.toInt() ?: 0,
    trustScore = getDouble("trustScore")?.toFloat() ?: 0f,
    responseRate = getDouble("responseRate")?.toFloat() ?: 0f,
    paymentSpeedScore = getDouble("paymentSpeedScore")?.toFloat() ?: 0f,
    lastContactDate = getLong("lastContactDate"),
    relationshipStrength = getDouble("relationshipStrength")?.toFloat() ?: 0f
)

fun DocumentSnapshot.toWorkLogEntity() = WorkLogEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    networkEntityId = getLong("networkEntityId") ?: get("networkEntityId")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    title = getString("title") ?: "",
    description = getString("description") ?: "",
    category = getString("category") ?: "",
    location = getString("location") ?: "",
    date = getLong("date") ?: get("date")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    startTime = getLong("startTime"),
    endTime = getLong("endTime"),
    income = Money.toCents(getDouble("income") ?: 0.0),
    advancePaid = Money.toCents(getDouble("advancePaid") ?: 0.0),
    expense = Money.toCents(getDouble("expense") ?: 0.0),
    workerCost = Money.toCents(getDouble("workerCost") ?: 0.0),
    equipmentCost = Money.toCents(getDouble("equipmentCost") ?: 0.0),
    transportCost = Money.toCents(getDouble("transportCost") ?: 0.0),
    paidAmount = Money.toCents(getDouble("paidAmount") ?: 0.0),
    status = getString("status") ?: "",
    priority = getString("priority") ?: "Medium",
    progress = getLong("progress")?.toInt() ?: 0,
    notes = getString("notes") ?: "",
    updatedAt = getLong("updatedAt") ?: get("updatedAt")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    isDeleted = getBoolean("isDeleted") ?: false
)

fun DocumentSnapshot.toWorkLogStepEntity() = WorkLogStepEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    workLogId = getLong("workLogId") ?: get("workLogId")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    title = getString("title") ?: "",
    description = getString("description") ?: "",
    stepOrder = (getLong("stepOrder") ?: getLong("order") ?: get("stepOrder")?.toString()?.toDoubleOrNull()?.toLong() ?: get("order")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L).toInt(),
    isCompleted = getBoolean("isCompleted") ?: false,
    completedAt = getLong("completedAt") ?: get("completedAt")?.toString()?.toDoubleOrNull()?.toLong()
)

fun DocumentSnapshot.toTransactionEntity() = TransactionEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    walletId = getLong("walletId") ?: get("walletId")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    networkEntityId = getLong("networkEntityId") ?: get("networkEntityId")?.toString()?.toDoubleOrNull()?.toLong(),
    workLogId = getLong("workLogId") ?: get("workLogId")?.toString()?.toDoubleOrNull()?.toLong(),
    amount = Money.toCents(getDouble("amount") ?: 0.0),
    fee = Money.toCents(getDouble("fee") ?: 0.0),
    date = getLong("date") ?: get("date")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    category = getString("category") ?: "",
    note = getString("note") ?: "",
    type = getString("type") ?: "",
    transactionId = getString("transactionId"),
    balanceAfter = getDouble("balanceAfter")?.let { Money.toCents(it) },
    merchant = getString("merchant")
)

fun DocumentSnapshot.toDueEntity() = DueEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    networkEntityId = getLong("networkEntityId") ?: get("networkEntityId")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    type = getString("type") ?: "",
    subType = getString("subType"),
    totalAmount = Money.toCents(getDouble("totalAmount") ?: 0.0),
    dueDate = getLong("dueDate") ?: 0L,
    status = getString("status") ?: "",
    notes = getString("notes") ?: "",
    workLogId = getLong("workLogId") ?: get("workLogId")?.toString()?.toDoubleOrNull()?.toLong()
)

fun DocumentSnapshot.toDueItemEntity() = DueItemEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    dueId = getLong("dueId") ?: get("dueId")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    name = getString("name") ?: "",
    quantity = getDouble("quantity") ?: 1.0,
    unitPrice = Money.toCents(getDouble("unitPrice") ?: 0.0),
    addedAt = getLong("addedAt") ?: System.currentTimeMillis(),
    isPaid = getBoolean("isPaid") ?: false
)

fun DocumentSnapshot.toDuePaymentEntity() = DuePaymentEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    dueId = getLong("dueId") ?: get("dueId")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    walletId = getLong("walletId") ?: get("walletId")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    amount = Money.toCents(getDouble("amount") ?: 0.0),
    paidAt = getLong("paidAt") ?: 0L,
    note = getString("note")
)

fun DocumentSnapshot.toTimelineEntity() = TimelineEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    title = getString("title") ?: "",
    content = getString("content") ?: "",
    type = getString("type") ?: "",
    timestamp = getLong("timestamp") ?: get("timestamp")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    linkedId = getLong("linkedId"),
    networkEntityId = getLong("networkEntityId")
)

fun DocumentSnapshot.toGoalEntity() = GoalEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    title = getString("title") ?: "",
    targetAmount = Money.toCents(getDouble("targetAmount") ?: 0.0),
    currentAmount = Money.toCents(getDouble("currentAmount") ?: 0.0),
    deadline = getLong("deadline"),
    createdAt = getLong("createdAt") ?: System.currentTimeMillis(),
    isCompleted = getBoolean("isCompleted") ?: false,
    color = getLong("color")?.toInt() ?: 0xFF00E676.toInt()
)

fun DocumentSnapshot.toItemEntity() = ItemEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    name = getString("name") ?: "",
    price = Money.toCents(getDouble("price") ?: 0.0),
    category = getString("category") ?: "",
    createdAt = getLong("createdAt") ?: System.currentTimeMillis()
)

// --- Notification ---

fun NotificationEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "title" to title, "content" to content,
    "type" to type, "timestamp" to timestamp, "isRead" to isRead
)

fun DocumentSnapshot.toNotificationEntity() = NotificationEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    title = getString("title") ?: "",
    content = getString("content") ?: "",
    type = getString("type") ?: "",
    timestamp = getLong("timestamp") ?: get("timestamp")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    isRead = getBoolean("isRead") ?: false
)

// --- Analytics ---

fun AnalyticsEntity.toMap(): Map<String, Any?> = mapOf(
    "key" to key, "value" to value, "lastUpdated" to lastUpdated
)

fun DocumentSnapshot.toAnalyticsEntity() = AnalyticsEntity(
    key = getString("key") ?: id,
    value = getString("value") ?: "",
    lastUpdated = getLong("lastUpdated") ?: 0L
)

// --- Workflow Templates ---

fun WorkflowTemplateEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "name" to name, "category" to category
)

fun DocumentSnapshot.toWorkflowTemplateEntity() = WorkflowTemplateEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    name = getString("name") ?: "",
    category = getString("category") ?: ""
)

// --- Workflow Steps ---

fun WorkflowStepEntity.toMap(): Map<String, Any?> = mapOf(
    "id" to id, "templateId" to templateId, "title" to title,
    "description" to description, "stepOrder" to stepOrder
)

fun DocumentSnapshot.toWorkflowStepEntity() = WorkflowStepEntity(
    id = getLong("id") ?: get("id")?.toString()?.toDoubleOrNull()?.toLong() ?: id.toLongOrNull() ?: 0L,
    templateId = getLong("templateId") ?: get("templateId")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L,
    title = getString("title") ?: "",
    description = getString("description") ?: "",
    stepOrder = (getLong("stepOrder") ?: get("stepOrder")?.toString()?.toDoubleOrNull()?.toLong() ?: 0L).toInt()
)
