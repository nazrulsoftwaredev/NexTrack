# Fix Due System Synchronization and Data Flow Issues

The goal is to fix bugs in the Due system where payments and updates are not correctly synced to Firebase and can cause local wallet balance inconsistencies.

## Analysis of the Problem
1. **Sync Miss**: `DueDetailsViewModel.recordPayment` triggers `addTransactionUseCase`, but if `SyncTrigger` is missing for the transaction in any path, it won't sync. More importantly, `recordPayment` in `DueRepositoryImpl` doesn't update the wallet balance, it only inserts a payment record.
2. **Atomic Inconsistency**: The wallet balance is updated via `addTransactionUseCase` in the ViewModel, but the Due payment record is inserted separately in the Repository. These should be linked more robustly.
3. **Sync Engine Logic**: `SyncOrchestrator` uses `insertDue`, which can overwrite newer local changes during a background sync.
4. **Missing Timestamps**: `DueEntity` needs consistent `updatedAt` handling in mappers for incremental sync.

## Proposed Changes

### [Core Data Component]

#### [DueRepositoryImpl.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-data/src/main/java/com/nazrul/nextrack/core/data/repository/DueRepositoryImpl.kt)

- Update `insertDue` and `updateDue` to ensure `updatedAt` is always set.
- Add `recordPaymentWithBalanceUpdate` (optional, or ensure the current flow is atomic).
- Ensure all sync triggers include `updatedAt`.

#### [DueMapper.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-data/src/main/java/com/nazrul/nextrack/core/data/mapper/DueMapper.kt)

- Update `toEntity` to preserve/set `updatedAt`.

### [Sync Component]

#### [FirestoreMappers.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-sync/src/main/java/com/nazrul/nextrack/core/sync/firestore/FirestoreMappers.kt)

- Update `DueEntity.toMap()` and `toDueEntity()` to include `updatedAt`, `syncState`, and `isDeleted`.

#### [SyncOrchestrator.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/core-sync/src/main/java/com/nazrul/nextrack/core/sync/orchestrator/SyncOrchestrator.kt)

- Update `DownloadConfig` for `DUES` to use `database.dueDao().upsertIfNewer(it as DueEntity)`.

### [Features Component]

#### [DueDetailsViewModel.kt](file:///home/nazrulislam/AndroidStudioProjects/NexTrack/app/src/main/java/com/nazrul/nextrack/features/due/DueDetailsViewModel.kt)

- Ensure `addTransactionUseCase` is called correctly and that the `TransactionRepository` it uses has the fixed `SyncTrigger` logic (verified in previous task).
- Improve error handling to ensure if one part of the payment recording fails (DB vs Sync), the user is notified.

## Verification Plan

### Automated Tests
- `gradle_build("app:assembleDebug")` to verify compilation.

### Manual Verification
1. Create a Due (Receivable).
2. Record a partial payment.
3. Verify:
    - Wallet balance increased.
    - Due "Paid Amount" updated.
    - A transaction record exists in "Recent Activity".
4. Log out and Log back in.
5. Verify the Due status, Payment history, and Transaction record are all restored from Firebase.
