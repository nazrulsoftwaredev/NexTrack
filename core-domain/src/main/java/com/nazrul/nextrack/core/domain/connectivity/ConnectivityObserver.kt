package com.nazrul.nextrack.core.domain.connectivity

import kotlinx.coroutines.flow.Flow

interface ConnectivityObserver {
    val isOnline: Flow<Boolean>
    fun getCurrentStatus(): Boolean
}
