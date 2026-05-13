package com.nazrul.nextrack.di

import android.content.Context
import androidx.work.WorkManager
import com.nazrul.nextrack.core.automation.sms.SmsImportStateStore
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.domain.repository.FirestoreSyncRepository
import com.nazrul.nextrack.core.domain.repository.LocalDataCleaner
import com.nazrul.nextrack.core.sync.offline.OfflineSyncManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalDataCleanerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val offlineSyncManager: OfflineSyncManager,
    private val smsImportStateStore: SmsImportStateStore,
    private val firestoreSyncRepository: FirestoreSyncRepository
) : LocalDataCleaner {

    override suspend fun clearAll() = withContext(Dispatchers.IO) {
        offlineSyncManager.stopAutoSync()
        firestoreSyncRepository.stopRealtimeSync()
        WorkManager.getInstance(context).cancelAllWork()
        database.clearAllTables()
        smsImportStateStore.clear()
    }
}
