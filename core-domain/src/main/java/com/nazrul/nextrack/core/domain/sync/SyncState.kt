package com.nazrul.nextrack.core.domain.sync

enum class SyncState {
    LOCAL_ONLY,
    SYNCED,
    PENDING_UPLOAD,
    PENDING_DELETE,
    CONFLICT,
    FAILED
}
