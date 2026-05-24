package com.nazrul.nextrack.core.sync.manager

import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

data class CollectionListener<T>(
    val collection: String,
    val mapper: (DocumentSnapshot) -> T,
    val onUpsert: suspend (T) -> Unit,
    val onDelete: (suspend (String) -> Unit)? = null,
    val shouldProcess: ((T) -> Boolean)? = null // filter self-originated updates
)

@Singleton
class ListenerManager @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val listeners = mutableListOf<ListenerRegistration>()
    var activeSessionUid: String? = null
        private set

    val isActive: Boolean get() = listeners.isNotEmpty()

    fun <T> startListeners(
        uid: String,
        scope: CoroutineScope,
        configs: List<CollectionListener<T>>
    ) {
        stopAll()
        activeSessionUid = uid

        configs.forEach { config ->
            val registration = firestore
                .collection("users").document(uid)
                .collection(config.collection)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Timber.e(error, "Listener error for ${config.collection}")
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener
                    // Abort if auth changed
                    if (activeSessionUid != uid) return@addSnapshotListener

                    scope.launch {
                        snapshot.documentChanges.forEach { change ->
                            processChange(config, change)
                        }
                    }
                }
            listeners.add(registration)
        }
        Timber.d("ListenerManager: Started ${configs.size} listeners for $uid")
    }

    private suspend fun <T> processChange(config: CollectionListener<T>, change: DocumentChange) {
        try {
            when (change.type) {
                DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                    val entity = config.mapper(change.document)
                    if (config.shouldProcess?.invoke(entity) != false) {
                        config.onUpsert(entity)
                    }
                }
                DocumentChange.Type.REMOVED -> {
                    config.onDelete?.invoke(change.document.id)
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "ListenerManager: Failed to process ${change.type} in ${config.collection}/${change.document.id}")
        }
    }

    fun stopAll() {
        listeners.forEach { it.remove() }
        listeners.clear()
        activeSessionUid = null
        Timber.d("ListenerManager: Stopped all listeners")
    }
}
