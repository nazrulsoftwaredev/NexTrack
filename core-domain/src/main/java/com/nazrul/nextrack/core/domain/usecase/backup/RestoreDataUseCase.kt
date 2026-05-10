package com.nazrul.nextrack.core.domain.usecase.backup

import com.nazrul.nextrack.core.domain.model.BackupData
import com.nazrul.nextrack.core.domain.repository.BackupRepository
import javax.inject.Inject

class RestoreDataUseCase @Inject constructor(
    private val repository: BackupRepository
) {
    suspend operator fun invoke(backupData: BackupData) {
        repository.restoreData(backupData)
    }
}
