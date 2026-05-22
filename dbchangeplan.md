# NexTrack — Database & Architecture Rebuild Master Plan

**Date:** 2026-05-22
**Project:** NexTrack
**Scope:** Room Database, Firebase Sync, Repository Layer, UI Data Flow, Offline-First Architecture
**Target:** Production-Grade Stable Offline-First Android Architecture

---

# 1. Executive Summary

The current NexTrack architecture contains multiple synchronization, integrity, and data consistency risks caused by:

* Multiple sources of truth
* Non-atomic writes
* Missing FK constraints
* Destructive Firebase sync patterns
* Direct Firebase → UI coupling
* Inconsistent sync ownership
* Missing conflict resolution
* Mixed balance systems
* Missing transactional guarantees

The database itself is structurally recoverable.

The primary issue is not Room or Firebase individually.
The issue is the synchronization architecture between them.

---

# 2. Current Database Analysis

## 2.1 Existing Tables Detected

### Core Business Tables

* wallets
* transactions
* goals
* items
* dues
* due_items
* due_payments
* network_entities
* work_logs
* work_log_steps
* workflow_templates
* workflow_steps
* activity_timeline
* notifications

### System Tables

* analytics_cache
* pending_sync_actions

### Full Text Search Tables

* transactions_fts
* network_entities_fts
* work_logs_fts

---

# 3. Root Architectural Problems

# 3.1 Multiple Sources of Truth

## Current Problem

The app currently allows:

```text
Room ←→ Firebase ←→ UI
```

This creates:

* race conditions
* stale UI state
* overwritten data
* missing recomposition updates
* merge corruption
* duplicate writes
* sync loops

---

## Required Architecture

```text
Compose UI
    ↓
ViewModel
    ↓
Repository
    ↓
ROOM DATABASE ← SINGLE SOURCE OF TRUTH
    ↑
Sync Queue
    ↑
WorkManager
    ↑
Firestore
```

---

# 3.2 Direct Firebase UI Updates

## Current Risk

Realtime listeners appear to update UI state directly.

Example anti-pattern:

```kotlin
firebase.addSnapshotListener {
    uiState = remoteData
}
```

This bypasses Room entirely.

---

## Required Rule

### Firebase must NEVER update UI directly.

Correct flow:

```text
Firestore Listener
    ↓
Conflict Resolver
    ↓
Room DAO
    ↓
Flow
    ↓
ViewModel
    ↓
UI
```

---

# 3.3 Destructive Backup Architecture

## Current Risk

Current backup strategy:

```text
DELETE ALL REMOTE DATA
→ REUPLOAD EVERYTHING
```

This creates catastrophic failure risk:

* app killed during upload
* network disconnect
* battery optimization
* timeout
* process death

Result:

```text
REMOTE DATA LOSS
```

---

## Required Replacement

### Replace with incremental sync engine.

Rules:

* Never delete all remote data
* Never reupload everything blindly
* Use differential sync only
* Use merge writes only
* Use version timestamps
* Use batch writes

---

# 4. Target Production Architecture

# 4.1 Core Principles

## Principle 1 — Room Is The Single Source Of Truth

UI observes ONLY Room.

Never Firebase.

---

## Principle 2 — Firebase Is Sync/Backup Only

Firebase should:

* backup
* sync
* restore
* multi-device sync

Firebase should NOT:

* control UI state
* bypass Room
* directly mutate ViewModels

---

## Principle 3 — All Writes Are Local First

Correct flow:

```text
User Action
→ Room Insert
→ UI Updates Instantly
→ Queue Sync Job
→ Background Upload
```

---

## Principle 4 — Sync Must Never Block Local Writes

Local save success must NEVER depend on Firebase success.

Incorrect:

```kotlin
insert()
sync()
throw if sync fails
```

Correct:

```kotlin
insert locally
mark pending sync
retry later
```

---

## Principle 5 — Every Entity Must Be Versioned

All syncable entities must contain:

```kotlin
updatedAt: Long
createdAt: Long
version: Int
syncState: SyncState
isDeleted: Boolean
```

---

# 5. Database Rebuild Plan

# 5.1 Add Base Sync Columns To All Tables

## Required Fields

### Every syncable table must include:

```kotlin
id: String
createdAt: Long
updatedAt: Long
version: Int
syncState: String
isDeleted: Boolean
lastSyncedAt: Long?
```

---

# 5.2 Foreign Key Enforcement

## Current Status

Almost all relationships lack FK constraints.

This allows:

* orphaned transactions
* orphaned due items
* orphaned work logs
* broken joins
* invalid timeline references

---

## Required FK Relationships

### transactions

```text
walletId → wallets.id
networkEntityId → network_entities.id
workLogId → work_logs.id
```

### dues

```text
networkEntityId → network_entities.id
```

### due_payments

```text
dueId → dues.id
walletId → wallets.id
```

### due_items

```text
dueId → dues.id
```

### work_logs

```text
networkEntityId → network_entities.id
```

---

## FK Strategy

Recommended:

```text
ON DELETE CASCADE
ON UPDATE CASCADE
```

For audit-critical tables:

```text
ON DELETE SET NULL
```

---

# 5.3 Remove Dual Wallet Balance System

## Current Problem

Two balance systems exist:

```text
wallet.balance
AND
computed transaction sums
```

These will always drift.

---

## Required Fix

### Transactions become the financial source of truth.

Wallet balances should be:

```text
computed OR cached deterministically
```

Recommended:

```text
wallet.initialBalance
+ SUM(transactions)
```

---

## Remove:

```text
manual wallet balance mutations
```

---

# 5.4 Add Soft Delete System

## Current Risk

Hard deletes destroy sync consistency.

---

## Required Pattern

Instead of:

```text
DELETE FROM transactions
```

Use:

```kotlin
isDeleted = true
updatedAt = now()
syncState = PENDING_DELETE
```

Remote cleanup happens later.

---

# 5.5 Rebuild FTS Synchronization

## Current Problem

FTS tables are not auto-synchronized.

Search results become stale.

---

## Required Fix

Option A (recommended):

### Rebuild FTS after writes.

Option B:

### Add SQLite triggers.

---

# 6. Sync Engine Rebuild

# 6.1 Replace Current Sync With Queue-Based Engine

## Current Problem

Current sync appears repository-driven and immediate.

This creates:

* race conditions
* duplicate syncs
* inconsistent retries
* UI coupling
* merge corruption

---

## Required Architecture

```text
Local Write
    ↓
Pending Sync Queue
    ↓
WorkManager
    ↓
Firestore Upload
    ↓
Mark Synced
```

---

# 6.2 Pending Sync Queue

## Table Structure

### pending_sync_actions

```kotlin
id
entityType
entityId
actionType
payload
retryCount
createdAt
lastAttemptAt
status
```

---

## Action Types

```text
CREATE
UPDATE
DELETE
```

---

## Status Types

```text
PENDING
SYNCING
SYNCED
FAILED
```

---

# 6.3 WorkManager Ownership

## Required Rule

Repositories must NEVER sync directly.

Repositories should ONLY:

```text
write locally
enqueue sync action
```

---

## WorkManager Responsibilities

* batching
* retries
* exponential backoff
* connectivity checks
* timeout handling
* queue cleanup
* conflict resolution

---

# 6.4 Firestore Upload Strategy

## Replace Sequential Uploads

Current:

```text
1000 records = 1000 network calls
```

---

## Required Fix

Use:

```text
Firestore WriteBatch
```

Rules:

* max 500 writes per batch
* retry failed batches
* exponential retry
* partial failure handling

---

# 6.5 Conflict Resolution System

## Current Problem

No version tracking exists.

Result:

```text
last device randomly wins
```

---

## Required Conflict Resolver

### Minimum Strategy

```text
updatedAt newest wins
```

---

## Advanced Strategy

For financial records:

```text
immutable transaction ledger
```

Avoid mutating financial history.

---

# 6.6 Differential Snapshot Processing

## Current Problem

Entire collections reprocessed on every snapshot.

---

## Required Fix

Use:

```text
snapshot.documentChanges
```

Handle:

```text
ADDED
MODIFIED
REMOVED
```

only.

---

# 7. Repository Layer Rebuild

# 7.1 Repository Responsibilities

Repositories should:

* coordinate DAOs
* map entities
* expose Flows
* enqueue sync jobs
* perform local transactions

Repositories should NOT:

* own Firebase listeners
* directly update UI
* perform long-running sync
* control retry systems

---

# 7.2 Transaction Safety

## Current Risk

Financial operations are non-atomic.

---

## Required Rule

All financial operations must use:

```kotlin
@Transaction
```

Examples:

* transfers
* goal contributions
* due payments
* reconciliation

---

# 7.3 Error Handling Standards

## Current Problem

Many repositories swallow exceptions.

---

## Required Pattern

Use:

```kotlin
Result.Success
Result.Error
```

Never silent failure.

---

# 8. UI Architecture Rebuild

# 8.1 UI Must Observe ONLY Room Flows

Correct:

```kotlin
val items by vm.items.collectAsStateWithLifecycle()
```

---

Incorrect:

```kotlin
Firebase callbacks inside UI
```

---

# 8.2 Standard ViewModel State Pattern

All ViewModels should expose:

```kotlin
isLoading
error
content
emptyState
syncState
```

---

# 8.3 Form Persistence

Replace:

```kotlin
remember {}
```

With:

```kotlin
rememberSaveable {}
```

---

# 8.4 Global Error Boundary

Add:

```text
GlobalErrorHandler
```

Responsibilities:

* sync failures
* database failures
* auth expiration
* network issues
* permission denial

---

# 9. Security Rebuild

# 9.1 Firestore Rules

## Required Minimum Rules

```text
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId}/{document=**} {
      allow read, write:
        if request.auth != null
        && request.auth.uid == userId;
    }
  }
}
```

---

# 9.2 Multi-User Isolation

All collections must exist under:

```text
users/{uid}/
```

Never global root collections.

---

# 9.3 Secure Release Builds

Replace:

```text
debug signing config
```

with proper production keystore.

---

# 10. Migration Strategy

# 10.1 Mandatory Immediate Fix

Add:

```text
MIGRATION_26_27
```

immediately.

---

# 10.2 Enable Schema Export

Set:

```kotlin
exportSchema = true
```

---

# 10.3 Migration Testing

Add automated migration tests:

```text
1 → latest
5 → latest
10 → latest
26 → latest
29 → latest
```

---

# 11. Recommended Final Architecture

# 11.1 Final Data Flow

```text
Compose UI
    ↓
ViewModel
    ↓
Use Cases
    ↓
Repository
    ↓
Room Database
    ↑
Flow / StateFlow

Background:

Room Changes
    ↓
Pending Sync Queue
    ↓
WorkManager
    ↓
Firestore
    ↓
Remote Snapshot
    ↓
Conflict Resolver
    ↓
Room Upsert
```

---

# 11.2 Recommended Technology Ownership

| Layer             | Responsibility    |
| ----------------- | ----------------- |
| Compose           | Rendering only    |
| ViewModel         | UI state only     |
| Use Cases         | Business rules    |
| Repository        | Data coordination |
| Room              | Source of truth   |
| WorkManager       | Sync execution    |
| Firestore         | Cloud backup/sync |
| Conflict Resolver | Merge handling    |

---

# 12. Production Readiness Phases

# Phase 1 — Emergency Stabilization

Priority:

1. Fix migration 26→27
2. Deploy Firestore rules
3. Remove destructive backup
4. Remove Firebase → UI direct updates
5. Add sync states
6. Add updatedAt/version fields

---

# Phase 2 — Integrity Stabilization

Priority:

7. Add FK constraints
8. Remove dual balance system
9. Add transaction safety
10. Add retry-safe sync queue
11. Add conflict resolution
12. Add global error handling

---

# Phase 3 — Performance Stabilization

Priority:

13. Differential snapshots
14. Batched uploads
15. FTS synchronization
16. Pagination
17. Query optimization
18. Index optimization

---

# Phase 4 — Production Hardening

Priority:

19. CI/CD
20. Migration testing
21. Sync telemetry
22. Crash analytics
23. Monitoring dashboards
24. Sync diagnostics screen

---

# 13. Final Architecture Principles

# Mandatory Rules Going Forward

## Rule 1

Room is ALWAYS the source of truth.

---

## Rule 2

Firebase NEVER updates UI directly.

---

## Rule 3

All writes are local-first.

---

## Rule 4

Sync failures NEVER block local success.

---

## Rule 5

Every syncable entity must be versioned.

---

## Rule 6

Financial operations must be atomic.

---

## Rule 7

Hard deletes should be avoided.

---

## Rule 8

Repositories never own long-running sync.

---

## Rule 9

Background workers own sync lifecycle.

---

## Rule 10

UI only observes reactive Room flows.

---

# 14. Expected Results After Rebuild

After implementing this architecture:

* disappearing data issues stop
* merge corruption stops
* stale UI reduces dramatically
* offline support becomes stable
* sync retries become reliable
* multi-device sync becomes safe
* Firebase costs reduce
* recomposition issues reduce
* orphan data disappears
* app becomes production-scalable

---

# 15. Final Conclusion

NexTrack already has:

* strong modularization
* modern Compose architecture
* Room integration
* WorkManager foundation
* clean architecture separation
* scalable feature structure

The project does NOT require a complete rewrite.

The project requires:

* sync architecture stabilization
* data integrity enforcement
* transactional guarantees
* conflict resolution
* source-of-truth simplification

Once these architectural corrections are implemented, NexTrack can become a highly stable production-grade offline-first Android platform.
