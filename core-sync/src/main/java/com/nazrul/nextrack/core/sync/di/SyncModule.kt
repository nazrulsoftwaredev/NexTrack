package com.nazrul.nextrack.core.sync.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nazrul.nextrack.core.domain.connectivity.ConnectivityObserver
import com.nazrul.nextrack.core.domain.repository.AuthRepository
import com.nazrul.nextrack.core.domain.repository.FirestoreSyncRepository
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import com.nazrul.nextrack.core.sync.auth.AuthRepositoryImpl
import com.nazrul.nextrack.core.sync.connectivity.ConnectivityObserverImpl
import com.nazrul.nextrack.core.sync.firestore.FirestoreSyncRepositoryImpl
import com.nazrul.nextrack.core.sync.offline.SyncTriggerImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SyncProvidesModule {
    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance().apply {
        firestoreSettings = com.google.firebase.firestore.FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(
                com.google.firebase.firestore.persistentCacheSettings {
                    setSizeBytes(50L * 1024 * 1024) // 50MB cache
                }
            )
            .build()
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncBindsModule {
    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindFirestoreSyncRepository(impl: FirestoreSyncRepositoryImpl): FirestoreSyncRepository

    @Binds
    @Singleton
    abstract fun bindConnectivityObserver(impl: ConnectivityObserverImpl): ConnectivityObserver

    @Binds
    @Singleton
    abstract fun bindSyncTrigger(impl: SyncTriggerImpl): SyncTrigger
}
