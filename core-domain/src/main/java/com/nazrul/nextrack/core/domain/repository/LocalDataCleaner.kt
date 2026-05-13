package com.nazrul.nextrack.core.domain.repository

interface LocalDataCleaner {
    suspend fun clearAll()
}
