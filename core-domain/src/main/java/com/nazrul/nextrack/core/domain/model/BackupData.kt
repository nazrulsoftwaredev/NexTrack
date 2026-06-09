package com.nazrul.nextrack.core.domain.model

data class BackupData(
    val networkEntities: List<NetworkEntity> = emptyList(),
    val workLogs: List<WorkLog> = emptyList(),
    val wallets: List<Wallet> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val dues: List<Due> = emptyList(),
    val timelineEntries: List<TimelineEntry> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val exportTimestamp: Long = System.currentTimeMillis(),
    val appVersion: String = "1.0"
)
