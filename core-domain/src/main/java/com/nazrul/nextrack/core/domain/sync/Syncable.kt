package com.nazrul.nextrack.core.domain.sync

interface Syncable {
    val id: Long
    val updatedAt: Long
    val syncVersion: Long
    val updatedBy: String
    val isDeleted: Boolean
}
