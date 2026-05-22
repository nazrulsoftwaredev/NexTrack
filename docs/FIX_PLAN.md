# NexTrack — Prioritized Fix Plan

Each fix is a single focused commit. Work through them in order — later fixes depend on earlier ones.

---

## Phase 1: P0 — Critical (Data Loss & Security)

### Fix 1: Add Missing Migration 26→27
**Branch:** `fix/migration-26-27`  
**Files:** `core-database/src/main/java/.../AppDatabase.kt`  
**What:** Add `MIGRATION_26_27` to the migration chain. Check what schema change happened between v26 and v27 by examining MIGRATION_27_28's assumptions.  
**Best Practice:**
- Enable `exportSchema = true` going forward to catch gaps
- Add a migration test using `MigrationTestHelper`
- Never rely on `fallbackToDestructiveMigration()` in production

**Verification:** Write an instrumented test that opens a v26 database and migrates to v30 without data loss.

---

### Fix 2: Deploy Firestore Security Rules
**Branch:** `fix/firestore-security-rules`  
**Files:** New `firestore.rules`, new `firebase.json`  
**What:** Create rules that restrict each user to their own data:
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```
**Best Practice:**
- Add field-level validation (e.g., `amount` must be number > 0)
- Add `request.resource.data.size()` limits to prevent abuse
- Test rules with Firebase Emulator Suite before deploying
- Add `firebase.json` with rules path for CI deployment

**Verification:** Use Firebase Emulator to test that user A cannot read user B's data.

---

### Fix 3: Replace Destructive Backup with Safe Incremental Sync
**Branch:** `fix/safe-firebase-backup`  
**Files:** `core-sync/.../FirestoreSyncRepositoryImpl.kt`  
**What:** Replace the delete-all-then-reupload pattern with:
1. Use `WriteBatch` with `set(doc, data, SetOptions.merge())` for upserts
2. Track deleted items locally and batch-delete only those specific documents
3. Add `updatedAt` timestamp to all entities for conflict detection
4. Never delete remote data without confirmation that new data is fully uploaded

**Best Practice:**
- Use Firestore WriteBatch (max 500 ops per batch)
- Implement optimistic locking: compare `updatedAt` before overwriting
- Add a `syncVersion` field to detect stale writes
- Keep a local "deleted IDs" set instead of wiping remote collections

**Verification:** Simulate network interruption mid-sync — verify no data loss on either side.

---

### Fix 4: Make Goal Contribution Atomic
**Branch:** `fix/atomic-goal-contribution`  
**Files:** `core-data/.../GoalRepositoryImpl.kt`, `core-database/.../GoalDao.kt`  
**What:** Wrap the 4-step goal contribution (update goal, insert transaction, update wallet, trigger automation) in a single Room `@Transaction` method.

**Best Practice:**
- Move the multi-step logic into a DAO `@Transaction` method or use `withTransaction` on the database
- Separate the sync trigger call OUTSIDE the transaction (it's a network call)
- Pattern: local DB transaction first → then fire-and-forget sync trigger

**Verification:** Unit test that simulates exception on step 3 and verifies steps 1-2 are rolled back.

---

### Fix 5: Fix Silent Transaction Insert Failure
**Branch:** `fix/transaction-insert-error-handling`  
**Files:** `core-data/.../TransactionRepositoryImpl.kt`, `core-database/.../TransactionDao.kt`  
**What:** When `insertTransactionWithBalanceUpdate` can't find the wallet (returns -1), throw a clear exception or return a sealed Result type instead of silently inserting without balance update.

**Best Practice:**
- Use a sealed `Result<T>` type (already exists as `NexResult` in core-common)
- Return `NexResult.Error("Wallet not found")` instead of silent fallback
- Let the caller (use case/ViewModel) decide how to handle the error
- Log the failure with Timber

**Verification:** Unit test that verifies error is propagated when wallet doesn't exist.

---

## Phase 2: P1 — High Priority (Data Integrity)

### Fix 6: Add Foreign Key Constraints
**Branch:** `fix/add-foreign-keys`  
**Files:** Entity files in `core-database`, new migration  
**What:** Add `@ForeignKey` annotations to: transactions→wallets, dues→network_entities, due_payments→dues, due_items→dues, work_logs→network_entities, timeline→network_entities.  
**Best Practice:**
- Use `onDelete = ForeignKey.SET_NULL` for nullable references (networkEntityId)
- Use `onDelete = ForeignKey.CASCADE` for owned children (due_payments, due_items)
- Add this as a new migration (v30→v31) that recreates tables with FK constraints
- Run a cleanup query first to delete orphaned records before adding constraints

---

### Fix 7: Resolve Dual Wallet Balance Source of Truth
**Branch:** `fix/single-balance-source`  
**Files:** `WalletDao.kt`, `WalletRepositoryImpl.kt`, `TransactionDao.kt`  
**What:** Pick computed balance as the single source of truth. Remove the `balance` field updates from `insertTransactionWithBalanceUpdate` and `GoalRepositoryImpl`. Always use `getComputedBalances()` for reads.  
**Best Practice:**
- Keep `WalletEntity.balance` as a denormalized cache only
- Update it via a single `refreshWalletBalance(walletId)` method that recalculates from transactions
- Call this method after any transaction insert/delete
- This eliminates race conditions on balance updates

---

### Fix 8: Add FTS Sync Triggers
**Branch:** `fix/fts-sync-triggers`  
**Files:** New migration in `AppDatabase.kt`  
**What:** Add SQLite triggers to keep FTS tables in sync:
```sql
CREATE TRIGGER transactions_ai AFTER INSERT ON transactions BEGIN
  INSERT INTO transactions_fts(rowid, note, category, merchant) VALUES (new.id, new.note, new.category, new.merchant);
END;
-- Similar for UPDATE and DELETE
```
**Best Practice:**
- Add triggers for INSERT, UPDATE, DELETE on each content table
- Rebuild FTS index in the migration for existing data
- Test with a query after insert to verify FTS returns the new record

---

### Fix 9: Isolate SyncTrigger Failures from Local Operations
**Branch:** `fix/sync-trigger-isolation`  
**Files:** All repository implementations in `core-data`  
**What:** Wrap all `syncTrigger.onDataChanged()` calls in try-catch. Log failures but don't propagate them. The local operation already succeeded.

**Best Practice:**
```kotlin
// Pattern for all repos:
dao.insert(entity)
try { syncTrigger.onDataChanged(...) } catch (e: Exception) { Timber.w(e, "Sync failed") }
```
- Consider using a fire-and-forget coroutine for sync: `scope.launch { syncTrigger.onDataChanged() }`
- Queue failed syncs for retry (OfflineSyncManager already handles this)

---

### Fix 10: Add Conflict Resolution for Multi-Device Sync
**Branch:** `fix/sync-conflict-resolution`  
**Files:** All entities, mappers, `FirestoreSyncRepositoryImpl.kt`  
**What:** Add `updatedAt: Long` field to all entities. On sync:
- Compare local vs remote `updatedAt`
- Last-write-wins with the higher timestamp
- Log conflicts for debugging

**Best Practice:**
- Use server timestamp for Firestore writes: `FieldValue.serverTimestamp()`
- On conflict, keep the newer version
- Consider a `conflictResolution` strategy enum for future flexibility (last-write-wins, manual merge, etc.)

---

### Fix 11: Fix SharedPreferences Race Condition in Notification Policy
**Branch:** `fix/notification-policy-thread-safety`  
**Files:** `core-notification/.../NotificationPolicy.kt`  
**What:** Replace SharedPreferences read-modify-write with `AtomicInteger` or `synchronized` block.

**Best Practice:**
- Use `AtomicInteger` for counters
- Or use `synchronized(lock)` around the read-increment-write block
- Or migrate to DataStore which is coroutine-safe

---

### Fix 12: Add Error States to All ViewModels
**Branch:** `fix/viewmodel-error-states`  
**Files:** All ViewModel UiState classes  
**What:** Add `error: String?` or `sealed Error` state to: DashboardUiState, CalendarUiState, AnalyticsUiState, AddWorkUiState. Set error state in catch blocks.

**Best Practice:**
- Use a consistent pattern across all ViewModels:
```kotlin
data class UiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val data: T? = null
)
```
- Clear error on retry/dismiss
- Show a Snackbar or inline error in the UI

---

### Fix 13: Use rememberSaveable for Form Fields
**Branch:** `fix/form-state-preservation`  
**Files:** `AddTransactionScreen.kt`, `TransferScreen.kt`, `AddWorkScreen.kt`  
**What:** Replace `remember { mutableStateOf() }` with `rememberSaveable { mutableStateOf() }` for all user-input form fields.

**Best Practice:**
- `rememberSaveable` survives configuration changes and process death
- For complex objects, provide a custom `Saver` or use `SavedStateHandle` in ViewModel
- Keep transient UI state (modals, animations) in plain `remember`

---

### Fix 14: Add Per-Transaction Error Isolation in SMS Import
**Branch:** `fix/sms-import-error-isolation`  
**Files:** `core-automation/.../SmsTransactionImporter.kt`  
**What:** Wrap individual `insertTransactionWithBalanceUpdate()` calls in try-catch. Log failures, skip the bad transaction, continue with the rest.

**Best Practice:**
```kotlin
for (txn in parsedTransactions) {
    try {
        repository.insertTransactionWithBalanceUpdate(txn)
        successCount++
    } catch (e: Exception) {
        Timber.e(e, "Failed to import transaction: ${txn.transactionId}")
        failCount++
    }
}
```
- Report both success and failure counts in the ImportResult
- Don't let one bad SMS block the entire batch

---

### Fix 15: Configure Release Signing
**Branch:** `fix/release-signing`  
**Files:** `app/build.gradle.kts`  
**What:** Remove `signingConfig = signingConfigs.getByName("debug")` from release build type. Set up a proper release keystore (referenced via environment variables or `local.properties`).

**Best Practice:**
- Store keystore path/password in `local.properties` (gitignored)
- Reference via `project.properties["RELEASE_STORE_FILE"]`
- Enable `isMinifyEnabled = true` with R8 for release
- Add ProGuard rules for Room, Hilt, Gson, Firebase

---

## Phase 3: P2 — Performance & Maintenance

### Fix 16: Replace GetRecentCategories with DAO Query
**Branch:** `fix/recent-categories-query`  
**Files:** `TransactionDao.kt`, `GetRecentCategories.kt`  
**What:** Add `@Query("SELECT DISTINCT category FROM transactions ORDER BY date DESC LIMIT 10")` to TransactionDao. Use it in the use case instead of loading all transactions.

---

### Fix 17: Remove Duplicate Use Cases
**Branch:** `fix/remove-duplicate-usecases`  
**Files:** 6 duplicate use case files in `core-domain`  
**What:** Keep the `*UseCase` naming convention, delete the short-named duplicates. Update all ViewModel imports.

---

### Fix 18: Add Pagination to Firestore Reads
**Branch:** `fix/firestore-pagination`  
**Files:** `FirestoreSyncRepositoryImpl.kt`  
**What:** Use `.limit(500).startAfter(lastDoc)` for collection reads. Process in pages.

---

### Fix 19: Use WriteBatch for Firestore Uploads
**Branch:** `fix/firestore-batch-uploads`  
**Files:** `FirestoreSyncRepositoryImpl.kt`  
**What:** Replace sequential `set().await()` calls with `WriteBatch` chunks of 450 (below 500 limit).

---

### Fix 20: Add Network Timeout to Firestore Operations
**Branch:** `fix/firestore-timeouts`  
**Files:** `FirestoreSyncRepositoryImpl.kt`, `OfflineSyncManager.kt`  
**What:** Wrap all `.await()` calls in `withTimeout(30_000)`.

---

### Fix 21: Use Differential Snapshot Processing
**Branch:** `fix/differential-snapshots`  
**Files:** `FirestoreSyncRepositoryImpl.kt` (listener section)  
**What:** Replace full-snapshot processing with `snapshot.documentChanges` handling ADDED/MODIFIED/REMOVED individually.

---

### Fix 22: Fix DuePayment.walletName
**Branch:** `fix/due-payment-wallet-name`  
**Files:** `DueMapper.kt`, `DueDao.kt`  
**What:** Join wallet table in the due payment query to resolve wallet name, or add `walletName` to `DuePaymentEntity`.

---

### Fix 23: Add goAsync() to SmsBroadcastReceiver
**Branch:** `fix/sms-receiver-goasync`  
**Files:** `SmsBroadcastReceiver.kt`  
**What:** Call `goAsync()`, enqueue work, then `pendingResult.finish()`.

---

### Fix 24: Add Retry Limit to SmsImportWorker
**Branch:** `fix/sms-worker-retry-limit`  
**Files:** `SmsImportScheduler.kt`  
**What:** Add `.setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)` and check `runAttemptCount` in the worker (return `Result.failure()` after 5 attempts).

---

### Fix 25: Enable ProGuard/R8 for Release
**Branch:** `fix/enable-r8`  
**Files:** `app/build.gradle.kts`, `proguard-rules.pro`  
**What:** Set `isMinifyEnabled = true`, add keep rules for Room entities, Hilt, Gson, Firebase models.

---

## Phase 4: P3 — Code Quality

### Fix 26: Remove Dead Code
- Delete `DailyReminderWorker`, `OverdueDueWorker`
- Delete unused DAO methods (`searchTransactionsFts`, `getRelationshipSummaries`, `updateGoalProgress`, `upsertWorkLog`, etc.)
- Delete `AnalyticsDao` if unused

### Fix 27: Remove Compose Dependency from core-domain
- Move `@Immutable` annotation to core-ui or use `@Stable` from a non-Compose source
- Remove `compose-bom` from core-domain's `build.gradle.kts`

### Fix 28: Add Comprehensive Error Logging
- Add `Timber.e()` in all catch blocks that currently swallow exceptions
- Add request/response logging for Firestore operations
- Add state change logging in ViewModels

### Fix 29: Complete Backup/Restore
- Add goals, notifications, items, workflow templates, workflow steps, work log steps to `BackupData`
- Update `RestoreDataUseCase` to restore all entity types

### Fix 30: Add Input Validation
- Validate amounts > 0 and < MAX_SAFE_AMOUNT in use cases
- Validate string lengths before DB insert
- Sanitize FTS search queries (escape special characters)

### Fix 31: Clear Pending Sync Queue on Sign-Out
- Add `pendingSyncDao.clearAll()` to the sign-out flow in `AuthRepositoryImpl`

### Fix 32: Add CI/CD Pipeline
- Create `.github/workflows/build.yml` with: lint, unit tests, build debug APK
- Add schema export validation for Room migrations

---

## Execution Strategy

**Work in order.** Each fix is one branch, one PR, one focused commit.

| Week | Fixes | Focus |
|------|-------|-------|
| Week 1 | 1–5 | Critical data loss & security |
| Week 2 | 6–10 | Data integrity foundations |
| Week 3 | 11–15 | Error handling & reliability |
| Week 4 | 16–21 | Firebase performance |
| Week 5 | 22–25 | Polish & release readiness |
| Week 6 | 26–32 | Code quality & maintenance |

**Testing approach per fix:**
1. Write the failing test first (if applicable)
2. Implement the fix
3. Verify the test passes
4. Run full `./gradlew assembleDebug` to ensure no regressions
5. Commit with descriptive message referencing the audit issue number
