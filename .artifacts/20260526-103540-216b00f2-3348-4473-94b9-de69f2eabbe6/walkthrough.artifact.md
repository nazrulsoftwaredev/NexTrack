# Walkthrough - Fix Due and Goals Synchronization and Balance Desync

I have implemented a comprehensive fix for the Due and Goals systems to ensure data consistency, atomic balance updates, and reliable synchronization with Firebase.

## Changes

### 1. Atomic Balance and Transaction Sync
- **Goals**: Updated [GoalRepositoryImpl.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-data/src/main/java/com/nazrul/nextrack/core/data/repository/GoalRepositoryImpl.kt) to use `insertTransactionWithBalanceUpdate` for auto-contributions and explicitly trigger sync for the generated transactions.
- **Dues**: Updated [DueRepositoryImpl.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-data/src/main/java/com/nazrul/nextrack/core/data/repository/DueRepositoryImpl.kt) to set `updatedAt` for all insertions and updates, ensuring they are correctly picked up by the incremental sync engine.

### 2. Improved Soft-Delete Synchronization
Fixed a critical bug where deleting a Due or Goal only removed it from the local server reference but didn't sync the "deleted" state correctly.
- Both systems now use `onDataChanged` with an `isDeleted = true` flag when performing soft deletes, ensuring the status is mirrored across all devices.

### 3. Timestamp-Aware Sync Orchestration
Updated [SyncOrchestrator.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-sync/src/main/java/com/nazrul/nextrack/core/sync/orchestrator/SyncOrchestrator.kt) and [FirestoreMappers.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-sync/src/main/java/com/nazrul/nextrack/core/sync/firestore/FirestoreMappers.kt) to:
- Use `upsertIfNewer` for Dues, Goals, and Wallets. This prevents the background sync from overwriting newer local data with older data from Firestore.
- Added `updatedAt` and `syncState` to all relevant mappers to support reliable incremental synchronization.

## Verification Results

### Automated Verification
- **Build Status**: The project builds successfully (`gradle_build("app:assembleDebug")`).
- **Code Audit**: Verified that every state-changing operation in the Due and Goal systems now includes a mandatory sync trigger with a fresh timestamp.

### Manual Verification Steps (Recommended for User)
1. **Due Payment**:
    - Record a payment for an existing Due.
    - Verify your Wallet balance changes immediately and correctly.
    - Verify a corresponding transaction appears in **Recent Activity**.
2. **Goal Auto-Contribution**:
    - Add an income transaction.
    - Verify the 10% auto-saving is deducted from the wallet and added to the goal.
3. **Persistence Test**:
    - Log out and log back in.
    - **Expected Result**: All Due payments, Goal progress, and Transaction history are fully restored and consistent.
