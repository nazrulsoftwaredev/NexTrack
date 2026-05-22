package com.nazrul.nextrack.core.sync.firestore

object FirestoreConstants {
    const val USERS_COLLECTION = "users"

    // Sub-collections under users/{uid}/
    const val WALLETS = "wallets"
    const val TRANSACTIONS = "transactions"
    const val NETWORK_ENTITIES = "network_entities"
    const val WORK_LOGS = "work_logs"
    const val DUES = "dues"
    const val DUE_ITEMS = "due_items"
    const val DUE_PAYMENTS = "due_payments"
    const val TIMELINE = "timeline"
    const val GOALS = "goals"
    const val ITEMS = "items"
    const val NOTIFICATIONS = "notifications"
    const val ANALYTICS = "analytics"
    const val WORKFLOW_TEMPLATES = "workflow_templates"
    const val WORKFLOW_STEPS = "workflow_steps"
    const val WORK_LOG_STEPS = "work_log_steps"

    // Metadata
    const val METADATA = "metadata"
    const val SYNC_INFO_DOC = "sync_info"
}
