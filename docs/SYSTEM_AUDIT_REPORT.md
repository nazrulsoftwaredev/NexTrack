# NexTrack — Complete System Audit Report

**Date:** 2026-05-22  
**Auditor:** System Engineer / Backend Developer  
**Scope:** Backend, Database, Firebase Integration, UI Data Flow, Automation  

---

## Executive Summary

NexTrack is a 10-module Android application with **47 critical, moderate, and minor issues** identified across all layers. The most severe risks are:

1. **Data loss on database upgrade** (missing migration 26→27)
2. **Data loss during Firebase backup** (destructive delete-then-reupload pattern)
3. **No Firestore security rules** (any authenticated user can access any user's data)
4. **Non-atomic financial operations** (goal contributions, balance updates)
5. **Silent data corruption** (transaction inserted without balance update on wallet-not-found)

**Risk Assessment:** The app has significant data integrity and security vulnerabilities that must be addressed before production deployment.

---

## 1. System Overview

### 1.1 Architecture

| Component | Technology |
|-----------|-----------|
| Language | Kotlin 2.1.10 |
| Build System | Gradle 9.4.1, AGP 8.8.1 |
| UI Framework | Jetpack Compose (BOM 2025.02.00), Material 3 |
| DI | Hilt 2.55 + KSP 2.1.10-1.0.30 |
| Database | Room 2.6.1 (SQLite), version 30, 19 entities |
| Cloud | Firebase Auth + Cloud Firestore (BOM 33.7.0) |
| Background | WorkManager 2.10.0 |
| State | StateFlow/SharedFlow (no LiveData) |
| Navigation | Navigation Compose 2.8.7 |
| Paging | Paging 3 (3.3.2) |

### 1.2 Module Structure (10 modules)

```
app                → Entry point, 22+ ViewModels, navigation, screens
core-domain        → 24+ domain models, 16 repository interfaces, 28 use cases
core-data          → 13 repository implementations, 8 mapper files
core-database      → Room DB (19 entities, 13 DAOs, 17 migrations)
core-sync          → Firebase Auth + Firestore sync (backup/restore/realtime)
core-automation    → SMS import (BroadcastReceiver + Worker), reconciliation
core-notification  → Smart notification engine (7 rules, 4 channels)
core-analytics     → Analytics engine, models
core-ui            → Shared Compose components, theme
core-common        → Shared utilities
```

### 1.3 Data Flow Map

```
UI (Compose) → ViewModel (StateFlow) → Use Case → Repository Interface
    ↕                                                      ↓
Navigation                                    Repository Implementation
                                                     ↓            ↓
                                              Room DAO      SyncTrigger
                                                 ↓               ↓
                                            SQLite DB     Firestore (Cloud)
                                                 ↑               ↓
                                          Realtime Listeners → Room DAO
```

---

## 2. Database Layer Issues

### 2.1 CRITICAL — Missing Migration 26→27

**Impact:** Complete data loss for users upgrading from DB version 26 to 27.

The migration chain defines: ...24→25, 25→26, [GAP], 27→28, 28→29, 29→30. Room's `fallbackToDestructiveMigration()` will wipe the entire database when this gap is hit.

**Fix:** Add `MIGRATION_26_27` with the appropriate schema changes, or if the schema didn't change, add an empty migration.

### 2.2 CRITICAL — No Foreign Key Constraints on Core Tables

Affected relationships (no FK enforcement):
- `transactions.walletId` → `wallets.id`
- `transactions.networkEntityId` → `network_entities.id`
- `transactions.workLogId` → `work_logs.id`
- `dues.networkEntityId` → `network_entities.id`
- `due_payments.dueId` → `dues.id`
- `due_payments.walletId` → `wallets.id`
- `due_items.dueId` → `dues.id`
- `timeline.networkEntityId` → `network_entities.id`
- `work_logs.networkEntityId` → `network_entities.id`

**Impact:** Orphaned records accumulate silently. Deleting a wallet leaves dangling transaction references. Deleting a network entity leaves orphaned dues and work logs.

### 2.3 CRITICAL — Dual Source of Truth for Wallet Balances

Two balance systems exist simultaneously:
1. `WalletEntity.balance` — manually updated on each transaction
2. `WalletDao.getComputedBalances()` — calculates from `initialBalance + SUM(transactions)`

The repository uses computed balances for reads but some write paths (GoalRepositoryImpl, TransactionDao) update the stored `balance` field directly. These can drift apart.

### 2.4 HIGH — FTS Tables Not Auto-Synced

FTS4 tables (`transactions_fts`, `network_entities_fts`, `work_logs_fts`) use `content=` mode but no SQLite triggers are defined to keep them synchronized. After inserts/updates/deletes, FTS search results become stale.

### 2.5 HIGH — Race Condition on Balance Updates

`insertTransactionWithBalanceUpdate` and `executeTransfer` read wallet balance then write updated balance. Room's `@Transaction` guarantees SQLite-level isolation, but concurrent coroutines on the same dispatcher can interleave reads before writes complete.

### 2.6 MODERATE — Missing Indices on WalletEntity

No indices on `wallets` table despite frequent joins on `walletId` and WHERE clauses on `type`.

### 2.7 MODERATE — OnConflictStrategy.REPLACE Cascading Deletes

Most DAOs use REPLACE which silently deletes and re-inserts on PK conflict. For entities with FK CASCADE children (WorkflowStepEntity, WorkLogStepEntity), this destroys child records unexpectedly.

### 2.8 MODERATE — exportSchema = false

No schema history exported. Cannot validate migrations or use Room's auto-migration features. Makes it impossible to detect schema drift.

### 2.9 LOW — Type Inconsistency in Queries

Queries filter by `t.type IN ('Income', 'income')` — mixed case. No normalization constraint exists. Data stored as "INCOME" would be silently excluded from calculations.

### 2.10 LOW — FTS Special Character Crashes

FTS MATCH queries crash on special characters (*, ", -, OR, AND, NEAR) without escaping.

---

## 3. Data Layer Issues

### 3.1 CRITICAL — Silent Data Corruption in Transaction Insert

`TransactionRepositoryImpl.insertTransactionWithBalanceUpdate()`: If the DAO returns -1 (wallet not found), the implementation silently falls back to inserting the transaction WITHOUT updating the balance. This creates a transaction record with no corresponding balance change — a data integrity violation never reported to the caller.

### 3.2 CRITICAL — Non-Atomic Goal Contribution

`GoalRepositoryImpl.addGoalContribution()` performs 4 separate operations (update goal, insert transaction, update wallet, trigger automation) without a Room `@Transaction`. App crash between steps creates inconsistent state.

### 3.3 HIGH — 3 Repository Interfaces Have No Implementation

| Interface | Status |
|-----------|--------|
| `AuthRepository` | No impl in core-data (provided by core-sync) |
| `FirestoreSyncRepository` | No impl in core-data (provided by core-sync) |
| `LocalDataCleaner` | No impl in core-data (provided by core-sync) |

If DI binding is misconfigured, these will cause runtime crashes.

### 3.4 HIGH — SyncTrigger Failures Mask Local Success

Every repository calls `syncTrigger.onDataChanged()` after local DB operations. If sync fails (network error, auth expired), the exception propagates and makes the local operation appear to fail even though it succeeded locally.

### 3.5 HIGH — DuePayment.walletName Always Empty

`DueMapper.kt` hardcodes `walletName = ""`. The entity doesn't store wallet name, and the mapper never resolves it. UI showing payment wallet names displays blank.

### 3.6 MODERATE — Backup/Restore Incomplete

`BackupData` does NOT include: goals, notifications, items, workflow templates, workflow steps, work log steps, analytics cache, pending sync actions. Restore loses this data.

### 3.7 MODERATE — GetRecentCategories Loads All Transactions Into Memory

Loads entire transaction table to extract 10 distinct category strings. Should use a dedicated DAO query (`SELECT DISTINCT category FROM transactions ORDER BY date DESC LIMIT 10`).

### 3.8 MODERATE — 6 Duplicate Use Case Pairs

| Duplicate A | Duplicate B |
|-------------|-------------|
| GetNetworkEntitiesUseCase | GetNetworkEntities |
| GetWalletsUseCase | GetWallets |
| GetWorkLogsUseCase | GetWorkLogs |
| GetDuesUseCase | GetDues |
| GetTimelineEntriesUseCase | GetTimeline |
| AddDueUseCase | AddDue |

Maintenance burden and confusion about which to use.

### 3.9 MODERATE — No Error Handling in Most Repositories

Almost all repository methods have NO try-catch. Room exceptions (constraint violations, disk full) propagate uncaught to ViewModels.

### 3.10 MODERATE — ~10 Dead DAO Methods

Never called from any repository: `searchTransactionsFts`, `getRelationshipSummaries`, `getEntitiesWithSummariesPaged` (single-param), `getUnpaidDueSummaries`, `updateGoalProgress`, `upsertWorkLog`, `getTotalIncome/Expense` (TransactionDao), `getCategoryAnalytics` (WorkLogDao), entire `AnalyticsDao`.

### 3.11 LOW — Domain Layer Has Compose Dependency

`NetworkMemberUiModel.kt` imports `androidx.compose.runtime.Immutable`. UI framework dependency in domain layer violates clean architecture.

### 3.12 LOW — WalletRepositoryImpl.deleteWallet() Silently Ignores Non-Removable

No feedback to caller when delete is skipped.

---

## 4. Firebase Integration Issues

### 4.1 CRITICAL — No Firestore Security Rules

**No `firestore.rules` file exists anywhere in the project.** Without rules, any authenticated user can read/write ANY other user's data at path `users/{anyUserId}/*`.

**Required minimum:**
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

### 4.2 CRITICAL — Destructive Backup Pattern (Data Loss Risk)

`backupToFirestore()` for each collection:
1. **Deletes ALL remote documents** first
2. Then re-uploads every entity one-by-one

If the app crashes, loses connectivity, or is killed mid-upload, remote data is partially or fully deleted with no recovery path. No transaction/batch wrapping around the delete+re-upload cycle.

### 4.3 CRITICAL — No Conflict Resolution for Multi-Device

- No `updatedAt` timestamp comparison
- No vector clocks or version fields
- Last device to backup wins, silently overwriting changes from other devices
- The 5-second post-sync backup can overwrite changes made on another device during that window

### 4.4 HIGH — FK Constraint Violations in Realtime Sync

Realtime listeners fire independently per collection. A transaction may arrive before its referenced wallet. The `pendingInserts` retry mechanism (max 3 retries, 2s delay) may not be sufficient. After max retries, data is **silently dropped** with only a Timber warning.

### 4.5 HIGH — Full Snapshot Processing (Not Differential)

Every `addSnapshotListener` callback processes ALL documents in the snapshot, not just changes. Should use `snapshot.documentChanges` to handle only ADDED/MODIFIED/REMOVED. Current approach re-inserts every document on any change, causing unnecessary Room writes.

### 4.6 HIGH — Silent Error Swallowing in Listeners

Most listener callbacks catch exceptions with empty `catch (_: Exception) {}`. Errors are completely invisible. Failed inserts for wallets, network_entities, timeline, goals, items, notifications, and analytics are silently dropped.

### 4.7 HIGH — Unbounded Collection Reads

`userCollection(X).get().await()` fetches ALL documents with no pagination. For users with thousands of transactions, this could hit Firestore read limits, cause OOM, or timeout.

### 4.8 MODERATE — Sequential Uploads Without Batching

Each entity uploaded with individual `set().await()` calls. For 1000 transactions = 1000 sequential network calls. Should use WriteBatch (max 500 per batch).

### 4.9 MODERATE — Serialization Inconsistency

- Full backup writes null values to Firestore
- Incremental sync (OfflineSyncManager) strips nulls via `cleanForFirestore()`
- Same entity stored differently depending on sync path
- `cleanForFirestore()` converts whole-number doubles to longs, but `toMap()` doesn't

### 4.10 MODERATE — No Network Timeout Configuration

All `.await()` calls have no timeout. Slow network could hang indefinitely. Should use `withTimeout()`.

### 4.11 MODERATE — Pending Queue Not Cleared on Sign-Out

`signOut()` calls `localDataCleaner.clearAll()` but unclear if `PendingSyncActionEntity` table is cleared. Pending changes from user A could be pushed when user B signs in.

### 4.12 MODERATE — Authentication State Not Checked in Active Listeners

Listeners use `firebaseAuth.currentUser?.uid` at registration time. If user signs out while listeners are active, they continue receiving data but `userCollection()` would throw.

### 4.13 LOW — CoroutineScope Leaks

`FirestoreSyncRepositoryImpl` and `OfflineSyncManager` create `CoroutineScope(SupervisorJob() + Dispatchers.IO)` that are never cancelled.

### 4.14 LOW — Firestore Offline Persistence Duplication

Custom `OfflineSyncManager` with `PendingSyncDao` duplicates Firestore's built-in offline capability. Potential for conflicts between Firestore's cache and the custom queue.

---

## 5. UI Data Flow Issues

### 5.1 HIGH — Missing Error States in Key ViewModels

| ViewModel | Error Handling |
|-----------|---------------|
| DashboardViewModel | No error field in UiState |
| WalletViewModel | Has `error: String?` but NEVER set |
| CalendarViewModel | No error field |
| AnalyticsViewModel | No error field |
| AddWorkViewModel | No error field |
| NetworkViewModel | Has Error state but never emits it |

### 5.2 HIGH — Silent Failures in ViewModels

- `WorkViewModel.loadClients()`: catches Exception, only `e.printStackTrace()` — no UI feedback
- `WorkViewModel.updateStatus()`: catches Exception, only prints stack trace
- `WorkViewModel.deleteWorkLog()`: catches Exception, only prints stack trace
- `GoalDetailsViewModel.loadGoalDetails()`: if goal is null, sets `isLoading = false` with no error
- `WalletViewModel.addWallet()`: no try-catch at all

### 5.3 HIGH — Form Data Loss on Configuration Change

| Screen | Issue |
|--------|-------|
| AddTransactionScreen | All fields use `remember {}` — lost on config change |
| TransferScreen | All fields use `remember {}` — lost on config change |
| AddWorkScreen | Most fields in composable with `remember {}` |

Should use `rememberSaveable` for form fields.

### 5.4 MODERATE — SharedFlow Event Loss

- `TransferViewModel.events`: `MutableSharedFlow<TransferUiEvent>()` with no replay. Event emitted during config change is lost.
- `DueViewModel.navigateToDue`: buffer of 1 helps but doesn't guarantee delivery
- `ProjectDetailsViewModel.showFinishModal`: same issue

### 5.5 MODERATE — Stale Data in Detail Screens

- `MemberDetailsViewModel`: loads entity once in init (one-shot). If entity updated elsewhere, screen won't reflect changes.
- `GoalDetailsViewModel`: `getGoalUseCase(goalId)` is suspend (one-shot), not a Flow. External modifications not reflected.

### 5.6 MODERATE — DashboardViewModel Uses SharingStarted.Eagerly

Combines 8 database flows that start immediately and never stop, even when dashboard is not visible. Unnecessary database load.

### 5.7 MODERATE — No Global Error Boundary

No top-level error handling composable. Individual screens don't show error states for data loading failures. Network errors from Firestore sync are not surfaced to the user.

### 5.8 LOW — Web Client ID Hardcoded

Fallback web client ID hardcoded in `AuthScreen.getWebClientId()`. Should be in BuildConfig or resource.

### 5.9 LOW — No Input Validation on Amounts

Only `amount <= 0` checks exist. No validation for maximum values, decimal precision, or overflow.

---

## 6. Automation Layer Issues

### 6.1 HIGH — Race Condition: SharedPreferences Concurrent Writes

`NotificationPolicy` uses `SharedPreferences.edit().apply()` (async) for rate limiting counters. `SmsImportWorker` and `SmartNotificationWorker` can run concurrently. The read-then-write pattern is NOT atomic. Rate limit counter could be lower than actual.

### 6.2 HIGH — Two SmsImportWorkers Can Run Simultaneously

Periodic work uses name `"sms_import"`, broadcast-triggered uses `"sms_broadcast_import"`. Both can run at the same time, processing the same messages. Dedup prevents duplicates but wastes resources and could cause race conditions on balance updates.

### 6.3 HIGH — No Per-Transaction Error Isolation in SMS Import

If one `insertTransactionWithBalanceUpdate()` fails in the batch loop, the exception propagates and the entire batch retries. Previous pages' state was already updated, so only current page is at risk, but a single bad transaction blocks all remaining ones.

### 6.4 MODERATE — SmsBroadcastReceiver Missing goAsync()

If the system is slow to enqueue the work request, the receiver could be killed before `enqueueUniqueWork` completes.

### 6.5 MODERATE — No Retry Limit on SmsImportWorker

Returns `Result.retry()` on exception with no max retry count. A persistent failure (corrupted SMS database) retries indefinitely.

### 6.6 MODERATE — dispatchImmediate() Bypasses ALL Notification Policy

No rate limiting, no cooldown. A burst of SMS messages could flood the user with notifications.

### 6.7 MODERATE — DataArchivalWorker Has No Error Handling

If `deleteOldReadNotifications()` or `deleteOldEntries()` throws, the worker crashes with no logging.

### 6.8 MODERATE — No Graceful Degradation Feedback for Denied Permissions

If SMS permission is denied, `SmsImportWorker` runs every 15 minutes, gets empty results, reports success. No user feedback that automation is disabled.

### 6.9 LOW — Dead Code Workers

`DailyReminderWorker` and `OverdueDueWorker` exist but are never scheduled.

### 6.10 LOW — BalanceReconciliationWorker Bypasses Repository Layer

Accesses `WalletDao` directly, breaking clean architecture boundaries.

### 6.11 LOW — Notification ID Hash Collision

Uses `notification.id.hashCode()` as Android notification ID. Hash collisions could cause one notification to overwrite another.

---

## 7. Build & Release Issues

| Issue | Severity | Details |
|-------|----------|---------|
| Release signing uses debug keystore | HIGH | `signingConfig = signingConfigs.getByName("debug")` |
| ProGuard/R8 disabled for release | MODERATE | `isMinifyEnabled = false` — no code shrinking or obfuscation |
| No CI/CD configuration | LOW | No GitHub Actions, no automated testing pipeline |
| No lint configuration | LOW | No custom lint rules or baseline |

---

## 8. End-to-End Failure Scenarios

### Scenario A: Transaction Not Saved to Database

| Failure Point | Cause | Detection |
|---------------|-------|-----------|
| ViewModel | No try-catch in `addWallet()` | App crash (unhandled exception) |
| Repository | Wallet not found → silent -1 return | Transaction created without balance update |
| DAO | Constraint violation | Uncaught exception propagates |
| Room | Disk full | Uncaught IOException |

### Scenario B: Data Not Synced to Firebase

| Failure Point | Cause | Detection |
|---------------|-------|-----------|
| SyncTrigger | Auth expired | Exception masks local success |
| OfflineSyncManager | Network offline | Queued (correct), but queue not cleared on sign-out |
| backupToFirestore | Crash mid-upload | Remote data partially deleted, unrecoverable |
| Security rules | Missing rules | Currently no rules = no blocking, but once added could block |

### Scenario C: Firebase Data Not Reaching UI

| Failure Point | Cause | Detection |
|---------------|-------|-----------|
| Listener | Silent exception catch | Data silently dropped |
| FK violation | Parent entity not yet synced | Retry 3x then drop silently |
| Full snapshot | Re-inserts all docs on any change | Performance degradation, not data loss |
| Auth state | User signed out during sync | IllegalStateException in userCollection() |

### Scenario D: UI Not Displaying Data

| Failure Point | Cause | Detection |
|---------------|-------|-----------|
| ViewModel | Error state never set | User sees loading forever |
| StateFlow | Initial value is loading, no timeout | Infinite loading spinner |
| Detail screen | One-shot load, no reactive updates | Stale data displayed |
| Form | `remember {}` instead of `rememberSaveable` | Data lost on rotation |

---

## 9. Priority Fix Recommendations

### P0 — Fix Immediately (Data Loss / Security)

1. **Add MIGRATION_26_27** — Prevent destructive migration data loss
2. **Deploy Firestore security rules** — Prevent unauthorized data access
3. **Replace destructive backup with incremental sync** — Use WriteBatch with merge, not delete-all-then-reupload
4. **Wrap GoalRepositoryImpl.addGoalContribution() in @Transaction** — Prevent partial writes
5. **Fix silent transaction insert fallback** — Throw or return error when wallet not found

### P1 — Fix Before Release (Data Integrity)

6. **Add FK constraints** on core tables (requires migration)
7. **Resolve dual wallet balance source of truth** — Pick one: stored or computed
8. **Add FTS sync triggers** or rebuild FTS on each write
9. **Wrap SyncTrigger calls in try-catch** — Don't let sync failures mask local success
10. **Add conflict resolution** (updatedAt timestamps) for multi-device sync
11. **Fix SharedPreferences race condition** — Use AtomicInteger or synchronized access
12. **Add error states to all ViewModels** — Surface failures to users
13. **Use rememberSaveable for form fields** — Prevent data loss on config change
14. **Add per-transaction error isolation** in SMS import loop
15. **Configure release signing** with proper keystore

### P2 — Fix Soon (Performance / Maintenance)

16. **Replace GetRecentCategories** with dedicated DAO query
17. **Remove duplicate use cases** — Keep one naming convention
18. **Add pagination to Firestore reads** — Prevent OOM on large collections
19. **Use WriteBatch for uploads** — Reduce network calls from N to N/500
20. **Add network timeout** (`withTimeout()`) to all Firestore operations
21. **Use differential snapshot processing** — `snapshot.documentChanges` instead of full re-insert
22. **Fix DuePayment.walletName** — Resolve wallet name in mapper or add to entity
23. **Add goAsync() to SmsBroadcastReceiver**
24. **Add retry limit to SmsImportWorker**
25. **Enable ProGuard/R8 for release builds**

### P3 — Improve Later (Code Quality)

26. Remove dead DAO methods and unused workers
27. Remove Compose dependency from core-domain
28. Add comprehensive error logging throughout
29. Complete backup/restore (include goals, notifications, items, workflows)
30. Add input validation for financial amounts
31. Clear pending sync queue on sign-out
32. Add CI/CD pipeline with automated tests

---

## 10. Final Checklist

| Check | Status | Notes |
|-------|--------|-------|
| Data successfully reaches backend (Room) | ⚠️ PARTIAL | Silent failures on wallet-not-found |
| Backend correctly processes request | ⚠️ PARTIAL | Non-atomic operations, no error handling |
| Database stores data properly | ❌ FAIL | Missing migration, no FK constraints, FTS stale |
| Firebase sync works correctly | ❌ FAIL | Destructive backup, no conflict resolution, no security rules |
| UI receives and displays updated data | ⚠️ PARTIAL | Missing error states, stale detail screens |
| Error handling implemented everywhere | ❌ FAIL | Most layers have no error handling |
| Logging enabled for all layers | ⚠️ PARTIAL | Timber used but many silent catches |

---

## 11. Conclusion

NexTrack has a well-structured modular architecture with good separation of concerns at the package level. However, the implementation has significant gaps in:

1. **Data integrity** — Non-atomic operations, dual balance tracking, missing FK constraints
2. **Security** — No Firestore rules, debug signing in release
3. **Reliability** — Destructive backup pattern, silent error swallowing, race conditions
4. **User experience** — Missing error states, form data loss, stale screens

The most urgent fixes are the missing migration (P0 #1), Firestore security rules (P0 #2), and the destructive backup pattern (P0 #3). These represent immediate data loss and security risks for any user of the application.

The codebase is well-organized for a solo developer project and the architectural patterns (clean architecture, use cases, repository pattern) are sound. The issues are primarily in implementation details rather than fundamental design flaws, making them fixable without major refactoring.
