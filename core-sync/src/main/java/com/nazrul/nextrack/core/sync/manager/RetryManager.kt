package com.nazrul.nextrack.core.sync.manager

import com.nazrul.nextrack.core.database.dao.PendingSyncDao
import com.nazrul.nextrack.core.database.entity.PendingSyncActionEntity
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

@Singleton
class RetryManager @Inject constructor(
    private val pendingSyncDao: PendingSyncDao
) {
    companion object {
        private const val BASE_DELAY_MS = 1000L
        private const val MAX_DELAY_MS = 300_000L // 5 minutes cap
        private const val JITTER_FACTOR = 0.3
    }

    fun calculateNextRetryDelay(retryCount: Int): Long {
        val exponentialDelay = BASE_DELAY_MS * 2.0.pow(retryCount).toLong()
        val capped = min(exponentialDelay, MAX_DELAY_MS)
        val jitter = (capped * JITTER_FACTOR * Random.nextDouble()).toLong()
        return capped + jitter
    }

    suspend fun markForRetry(action: PendingSyncActionEntity, error: String): PendingSyncActionEntity? {
        val newRetryCount = action.retryCount + 1
        if (newRetryCount >= action.maxRetries) {
            val dead = action.copy(
                status = PendingSyncActionEntity.STATUS_DEAD_LETTER,
                lastError = error,
                retryCount = newRetryCount
            )
            pendingSyncDao.insert(dead)
            Timber.w("RetryManager: Action ${action.collection}/${action.documentId} moved to dead letter after ${action.maxRetries} retries")
            return null
        }

        val nextDelay = calculateNextRetryDelay(newRetryCount)
        val updated = action.copy(
            retryCount = newRetryCount,
            nextRetryAt = System.currentTimeMillis() + nextDelay,
            lastError = error,
            status = PendingSyncActionEntity.STATUS_PENDING
        )
        pendingSyncDao.insert(updated)
        Timber.d("RetryManager: Scheduled retry #$newRetryCount for ${action.collection}/${action.documentId} in ${nextDelay}ms")
        return updated
    }

    suspend fun getRetryableActions(now: Long = System.currentTimeMillis()): List<PendingSyncActionEntity> {
        return pendingSyncDao.getRetryableActions(now)
    }

    suspend fun markInProgress(action: PendingSyncActionEntity) {
        pendingSyncDao.insert(action.copy(status = PendingSyncActionEntity.STATUS_IN_PROGRESS))
    }

    suspend fun markComplete(action: PendingSyncActionEntity) {
        pendingSyncDao.delete(action)
    }

    suspend fun getDeadLetterCount(): Int {
        return pendingSyncDao.getDeadLetterCount()
    }
}
