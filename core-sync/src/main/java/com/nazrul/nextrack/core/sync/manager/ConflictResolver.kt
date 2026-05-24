package com.nazrul.nextrack.core.sync.manager

import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

enum class ConflictResolution {
    USE_LOCAL,
    USE_REMOTE,
    CONFLICT_UNRESOLVED
}

@Singleton
class ConflictResolver @Inject constructor() {

    /**
     * Last-write-wins with version comparison.
     * If versions differ, higher version wins.
     * If versions are equal, later updatedAt wins.
     * If both are equal, remote wins (server is source of truth).
     */
    fun resolve(
        localUpdatedAt: Long,
        localVersion: Long,
        remoteUpdatedAt: Long,
        remoteVersion: Long
    ): ConflictResolution {
        // Higher version always wins
        if (remoteVersion > localVersion) return ConflictResolution.USE_REMOTE
        if (localVersion > remoteVersion) return ConflictResolution.USE_LOCAL

        // Same version: later timestamp wins
        if (remoteUpdatedAt > localUpdatedAt) return ConflictResolution.USE_REMOTE
        if (localUpdatedAt > remoteUpdatedAt) return ConflictResolution.USE_LOCAL

        // Tie: remote wins (server as source of truth)
        return ConflictResolution.USE_REMOTE
    }

    /**
     * Determines if a remote document should overwrite local data.
     * For entities that don't yet have full Syncable fields,
     * falls back to simple updatedAt comparison.
     */
    fun shouldAcceptRemote(
        localUpdatedAt: Long?,
        remoteUpdatedAt: Long
    ): Boolean {
        if (localUpdatedAt == null) return true
        return remoteUpdatedAt >= localUpdatedAt
    }
}
