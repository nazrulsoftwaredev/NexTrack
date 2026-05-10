package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.BackupData

interface BackupRepository {
    suspend fun restoreData(backupData: BackupData)
    suspend fun clearAllData()
}
