# Fix Goals Synchronization and Balance Desync Issues

The goal is to fix the bug where goal contributions are not correctly persisted to Firebase and cause local wallet balance desync.

## Analysis of the Problem
1. **Sync Miss**: `GoalRepositoryImpl.addGoalContribution` updates the goal and inserts a transaction but forgets to trigger a sync for the newly created `TransactionEntity`.
2. **Balance Desync**: It uses a manual `wallet.balance` calculation instead of the repository's atomic `insertTransactionWithBalanceUpdate`, which can lead to race conditions and incorrect balances.
3. **Sync Logic Mismatch**: `SyncOrchestrator` uses `insertGoal` (which overwrites) instead of `upsertIfNewer` (which respects timestamps).
4. **Missing Sync Metadata**: `GoalEntity` in Firestore is missing the `updatedAt` field in some paths, which breaks incremental sync.

## Proposed Changes

### [Core Data Component]

#### [GoalRepositoryImpl.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-data/src/main/java/com/nazrul/nextrack/core/data/repository/GoalRepositoryImpl.kt)

- Refactor `addGoalContribution` to use `transactionDao.insertTransactionWithBalanceUpdate`. This ensures the wallet balance is updated atomically.
- Add the missing `syncTrigger.onDataChanged` call for the newly created transaction.
- Ensure `Goal.toSyncMap()` is used consistently.

```kotlin
// In addGoalContribution
database.withTransaction {
    goalDao.updateGoal(updatedGoal)
    val transaction = TransactionEntity(...)
    val txnId = transactionDao.insertTransactionWithBalanceUpdate(transaction)
    // Trigger sync for the transaction
    val savedTxn = transactionDao.getTransactionByIdRaw(txnId)
    savedTxn?.let {
        syncTrigger.onDataChanged("transactions", it.id.toString(), it.toSyncMap())
    }
}
```

#### [FirestoreMappers.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-sync/src/main/java/com/nazrul/nextrack/core/sync/firestore/FirestoreMappers.kt)

- Update `GoalEntity.toMap()` to include all necessary fields for a full sync.
- Update `DocumentSnapshot.toGoalEntity()` to ensure `updatedAt` is correctly mapped.

---

### [Sync Component]

#### [SyncOrchestrator.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-sync/src/main/java/com/nazrul/nextrack/core/sync/orchestrator/SyncOrchestrator.kt)

- Update `DownloadConfig` for `GOALS` to use `upsertIfNewer` instead of `insertGoal`.
- Update other configs (WALLETS, NETWORK_ENTITIES) to use their respective `upsertIfNewer` methods for safety.

## Verification Plan

### Automated Tests
- `gradle_build("app:assembleDebug")` to verify compilation.
- I will add a unit test in `GoalRepositoryImplTest` (if it exists or create one) to verify that `addGoalContribution` calls `syncTrigger` for both the goal and the transaction.

### Manual Verification
1. Create a Goal.
2. Add an Income transaction (verify 10% auto-contribution).
3. Check "Recent Activity" to see the "Goal Contribution" transaction.
4. Verify the Wallet balance decreased by the contribution amount.
5. Log out and Log in.
6. Verify the Goal progress and the Contribution transaction are still present (meaning they synced to Firestore and restored correctly).
