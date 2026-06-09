package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getSettings(): Flow<AppSettings>
    suspend fun updateSettings(settings: AppSettings)
    suspend fun clearSmsCache()
    suspend fun resetImportState()
    suspend fun clearAllData()
}
