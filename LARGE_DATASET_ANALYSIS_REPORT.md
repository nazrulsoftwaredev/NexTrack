# NexTrack — Enterprise Large Dataset Performance Analysis Report

**Date:** May 12, 2026  
**Scope:** Full codebase analysis for scalability with 100K+ transactions  
**Modules Analyzed:** app, core-domain, core-data, core-database, core-automation, core-notification, core-analytics

---

## Executive Summary

NexTrack has **critical architectural patterns** that will cause crashes, ANR (Application Not Responding), and OOM (Out of Memory) errors when the dataset grows beyond a few thousand records. The primary issue is a pervasive **"load everything, filter in memory"** pattern across all layers.

| Severity | Count | Risk |
|----------|-------|------|
| 🔴 CRITICAL | 11 | App crashes, OOM, ANR — immediate user impact |
| 🟠 HIGH | 18 | Severe performance degradation, battery drain |
| 🟡 MEDIUM | 15 | Inefficiency, data integrity risks |
| 🟢 LOW | 9 | Technical debt, minor inefficiencies |

**Estimated Impact Timeline:**
- **1K records:** Noticeable lag on dashboard/analytics
- **5K records:** Timeline/search becomes sluggish (2-5s delays)
- **10K records:** ANR dialogs appear, workers start failing
- **50K+ records:** OOM crashes, app becomes unusable

---

## Section 1: CRITICAL Issues (Immediate Fix Required)

### C-01: AnalyticsEngine Loads ALL Transactions 4x Simultaneously
**Files:** `core-analytics/.../AnalyticsEngine.kt` (lines 30-148)  
**Impact:** OOM crash on analytics screen

```kotlin
// Each method loads the ENTIRE transaction table:
fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats> {
    return transactionRepository.getAllTransactions().map { all ->
        val filtered = all.filter { it.date in start..end }
        // ...
    }
}
```

AnalyticsViewModel combines 5 such flows simultaneously — meaning the full transaction list is loaded 5 times into memory concurrently.

**Fix:** Use existing date-bounded DAO queries (`getTotalIncome(start, end)`, `getTotalExpense(start, end)`, `getCategoryAnalytics(start, end)`) instead of loading everything.

---

### C-02: DashboardViewModel Loads 7 Unbounded Datasets
**File:** `app/.../dashboard/DashboardViewModel.kt` (lines 38-60)  
**Impact:** Slow app startup, OOM on dashboard

```kotlin
combine(
    getWalletsUseCase(),
    getTransactionsUseCase().map { it.take(5) },  // Loads ALL, takes 5
    getWorkLogsUseCase(),                          // Loads ALL
    getGoalsUseCase().map { ... },
    getNetworkEntitiesUseCase(),                   // Loads ALL
    dueRepository.getAllDues(),                     // Loads ALL with payments
    transactionRepository.getDashboardSummary(...)
) { ... }
```

**Fix:** Use `getRecentTransactions(5)`, `getWorkLogsByDateRange(thisWeekStart, thisWeekEnd)`, and targeted queries for each section.

---

### C-03: TimelineViewModel — Full Dataset In-Memory Filtering
**File:** `app/.../timeline/TimelineViewModel.kt` (lines 33-62)  
**Impact:** OOM + UI freeze on timeline screen

Holds ALL timeline entries in `MutableStateFlow<List<TimelineEntry>>`, then filters client-side on every filter/date change. Timeline grows unboundedly (every transaction, work log, due creates an entry).

**Fix:** Implement Paging 3 with server-side filtering at the DAO level.

---

### C-04: TimelineScreen — groupBy on Entire Dataset Every Recomposition
**File:** `app/.../timeline/TimelineScreen.kt` (lines 62-97)  
**Impact:** UI freeze, frame drops

```kotlin
val groupedEntries = remember(entries) {
    entries.groupBy { it.timestamp.toDateGroup() }
}
```

Re-groups the ENTIRE list every time entries change.

**Fix:** Move grouping to ViewModel with pagination, or use Paging 3 with separators.

---

### C-05: SmartNotificationWorker Loads ALL Transactions
**File:** `core-notification/.../SmartNotificationWorker.kt` (lines 27-35)  
**Impact:** Worker OOM crash (limited memory budget)

```kotlin
val transactions = transactionRepository.getAllTransactions().first()
val todayTxns = transactions.filter { it.date in startOfDay until endOfDay }
```

**Fix:** Add `getTransactionsByDateRange(start, end)` DAO query.

---

### C-06: SmsInboxReader Reads Unbounded SMS Without Pagination
**File:** `core-automation/.../SmsInboxReader.kt` (lines 22-55)  
**Impact:** OOM on first run (devices can have 100K+ SMS)

No LIMIT clause, no chunking. If `lastDate` is 0, reads the entire SMS inbox into memory.

**Fix:** Add LIMIT to ContentResolver query, process in batches of 200.

---

### C-07: SmsTransactionImporter — Single-Pass Processing Without Chunking
**File:** `core-automation/.../SmsTransactionImporter.kt` (lines 23-67)  
**Impact:** Long-running transaction, potential ANR

All messages loaded, parsed, and bulk-inserted in a single pass. No batch size limit.

**Fix:** Process in chunks of 50-100, commit after each chunk.

---

### C-08: DueDao — N+1 Query Pattern via @Relation
**File:** `core-database/.../DueDao.kt` (lines 10-12)  
**Impact:** 2001 queries for 1000 dues

```kotlin
@Transaction
@Query("SELECT * FROM dues ORDER BY dueDate ASC")
fun getAllDuesWithPayments(): Flow<List<DueWithPayments>>
```

Room's `@Relation` fires separate queries for each due's payments and items.

**Fix:** Use manual JOIN with custom result mapping for list views; keep @Relation only for single-item detail views.

---

### C-09: TransactionDao — getAllTransactions() Loads Entire Table
**File:** `core-database/.../TransactionDao.kt` (line 12)  
**Impact:** OOM — used by 5+ consumers

```kotlin
@Query("SELECT * FROM transactions ORDER BY date DESC")
abstract fun getAllTransactions(): Flow<List<TransactionEntity>>
```

**Fix:** Deprecate this method. Replace all usages with bounded queries or PagingSource.

---

### C-10: NotificationDao — getAllNotifications() Unbounded
**File:** `core-database/.../NotificationDao.kt` (line 10)  
**Impact:** Growing memory usage over time

No LIMIT, no pagination, no archival. Notifications accumulate indefinitely.

**Fix:** Add pagination + auto-cleanup of notifications older than 30 days.

---

### C-11: NetworkDao — getAllEntities() + Expensive Subqueries
**File:** `core-database/.../NetworkDao.kt` (lines 12-124)  
**Impact:** Slow contact screens, repeated full-table scans

`getRelationshipSummaries()` computes expensive JOINs + correlated subqueries for ALL contacts simultaneously.

**Fix:** Add pagination to entity list; compute summaries on-demand per entity.

---

## Section 2: HIGH Issues (Fix Within Sprint)

| ID | File | Issue | Impact |
|----|------|-------|--------|
| H-01 | `OverdueDueWorker.kt:20` | Loads ALL dues to filter overdue | Worker performance |
| H-02 | `SmartNotificationWorker.kt:47,56` | Loads ALL dues twice | Double memory usage |
| H-03 | `BalanceReconciliationWorker.kt:19` | Full-table SUM for every wallet | Expensive periodic query |
| H-04 | `WalletDao.kt:22` | `getComputedBalances()` correlated subquery | O(wallets × transactions) |
| H-05 | `NetworkDao.kt:14-124` | Repeated expensive subquery in 7 methods | Full-table scan per method |
| H-06 | `TransactionDao.kt:30` | LIKE '%query%' without FTS | Full table scan on search |
| H-07 | `TransactionDao.kt:37` | CASE-based ORDER BY prevents index usage | Filesort on large results |
| H-08 | `DueViewModel.kt:26` | Triple memory: all dues + payables + receivables | 3x memory usage |
| H-09 | `WorkViewModel.kt:28` | All work logs in memory + client-side sort | OOM risk |
| H-10 | `CalendarViewModel.kt:50` | All work logs grouped by date | Unbounded map |
| H-11 | `WalletViewModel.kt:37` | No debounce on search — new Pager per keystroke | Excessive DB queries |
| H-12 | `MemberDetailsViewModel.kt:40` | Loads ALL dues to filter for one member | Should use getDuesByClient() |
| H-13 | `DashboardUiState.kt:19` | Holds all networkEntities (unused in UI) | Wasted memory |
| H-14 | `BankSmsParser.kt:79` | 6 regex patterns per message, not precompiled | CPU pressure in batch |
| H-15 | `NotificationHelper.kt:37` | Unbounded dedup map, no synchronization | ConcurrentModificationException |
| H-16 | `NotificationEntity.kt:6` | No indexes (timestamp, isRead) | Full table scan |
| H-17 | `GoalEntity.kt:5` | No indexes (createdAt, isCompleted) | Slow ORDER BY |
| H-18 | `WorkLogDao.kt:16` | getWorkLogsByClient() — no ORDER BY, no LIMIT | Non-deterministic, unbounded |

---

## Section 3: MEDIUM Issues

| ID | File | Issue |
|----|------|-------|
| M-01 | `SmsImportScheduler.kt:27` | No battery/storage constraints on worker |
| M-02 | `NotificationScheduler.kt:38` | No battery constraint for heavy computation |
| M-03 | `AppDatabase.kt:16` | `exportSchema = false` — no migration testing |
| M-04 | `DatabaseModule.kt:107` | No fallback migration strategy (crash on old versions) |
| M-05 | `AnalyticsEngine.kt:95` | Unbounded loop with O(500 × N) filtering |
| M-06 | `AutomationManager.kt:82` | checkLowBalance() loads all wallets on every expense |
| M-07 | `SmsBroadcastReceiver.kt:27` | Each SMS enqueues full import worker (no coalescing) |
| M-08 | `TransactionEntity.kt:37` | `Double` for financial amounts (precision errors) |
| M-09 | `DueEntity.kt:20` | `Double` for totalAmount (precision drift) |
| M-10 | `NetworkEntity.kt:55` | Tags as comma-separated string (can't index) |
| M-11 | `BackupRepositoryImpl.kt:17` | forEach insert pattern (no batch insert) |
| M-12 | `TransactionRepositoryImpl.kt:28` | `Int.MAX_VALUE` as default limit |
| M-13 | `DueDetailsViewModel.kt:27` | Loads ALL entities to find one by ID |
| M-14 | `DueScreen.kt:72` | Client-side filtering without debounce |
| M-15 | `WalletScreen.kt:155` | LazyColumn items without keys |

---

## Section 4: LOW Issues

| ID | File | Issue |
|----|------|-------|
| L-01 | No archival strategy | Database grows unboundedly forever |
| L-02 | `AnalyticsViewModel.kt:50` | 5 concurrent flows may saturate IO dispatcher |
| L-03 | Navigation `saveState = true` | All ViewModel states retained in memory |
| L-04 | `BankSmsParser.kt:55` | Regex objects recreated per invocation |
| L-05 | `AutomationViewModel.kt:7` | Exposes singleton AutomationManager |
| L-06 | `TransactionEntity.kt:22` | 12 indexes — write performance penalty |
| L-07 | `TransactionDao.kt:56` | Double equality comparison (fingerprint) |
| L-08 | `NetworkEntity.kt:48` | System.currentTimeMillis() as default |
| L-09 | `WalletDao.kt:10` | getAllWallets() no ORDER BY |

---

## Section 5: Improvement Recommendations

### 5.1 Database Layer Improvements

1. **Add Paging 3 to all list queries**
   - `getAllTransactions()` → already has `getAllTransactionsPaged()`, deprecate the unbounded version
   - Add `PagingSource` variants for: timeline, notifications, work logs, dues, network entities

2. **Add missing indexes**
   ```kotlin
   // NotificationEntity
   @Entity(tableName = "notifications", indices = [Index("timestamp"), Index("isRead")])
   
   // GoalEntity  
   @Entity(tableName = "goals", indices = [Index("createdAt"), Index("isCompleted")])
   ```

3. **Add FTS5 for transaction search**
   ```kotlin
   @Fts4(contentEntity = TransactionEntity::class)
   @Entity(tableName = "transactions_fts")
   data class TransactionFts(val note: String, val category: String, val merchant: String)
   ```

4. **Replace Double with Long (cents) for money**
   - Store amounts as `Long` (e.g., 1050 = ৳10.50)
   - Eliminates floating-point precision errors in SUM operations

5. **Add targeted queries for workers**
   ```kotlin
   @Query("SELECT * FROM transactions WHERE date BETWEEN :start AND :end")
   abstract fun getTransactionsByDateRange(start: Long, end: Long): Flow<List<TransactionEntity>>
   
   @Query("SELECT * FROM dues WHERE status != 'Paid' AND dueDate < :now")
   abstract fun getOverdueDues(now: Long): Flow<List<DueEntity>>
   
   @Query("SELECT * FROM goals WHERE isCompleted = 0 LIMIT 1")
   abstract suspend fun getFirstActiveGoal(): GoalEntity?
   ```

6. **Remove redundant single-column indexes** on TransactionEntity (covered by composites)

### 5.2 Repository Layer Improvements

1. **Deprecate `getAllX()` methods** — replace with paginated or bounded alternatives
2. **Add batch insert methods** for backup restore
3. **Add caching layer** for expensive analytics computations (use `analytics_cache` table that already exists)

### 5.3 ViewModel/UI Layer Improvements

1. **Add debounce (300ms)** to all search/filter inputs
2. **Use Paging 3 `LazyPagingItems`** for timeline, notifications, work logs
3. **Add `key` parameter** to all `items()` calls in LazyColumn
4. **Remove unused data** from DashboardUiState (networkEntities)
5. **Use `getEntityById()`** instead of loading all entities to find one

### 5.4 Worker/Automation Improvements

1. **Add WorkManager constraints**: `setRequiresBatteryNotLow(true)`, `setRequiresStorageNotLow(true)`
2. **Chunk SMS processing**: Process 100 messages per batch, update state between batches
3. **Coalesce broadcast-triggered work**: Use `ExistingWorkPolicy.KEEP` with unique work name
4. **Add data archival**: Auto-archive transactions older than 2 years, clean notifications older than 30 days

---

## Section 6: Implementation Plan

### Phase 1: Critical Fixes (Week 1-2) — Prevent Crashes

| Task | Priority | Effort | Files |
|------|----------|--------|-------|
| Replace `getAllTransactions()` in AnalyticsEngine with bounded queries | P0 | 4h | AnalyticsEngine.kt |
| Fix DashboardViewModel to use bounded queries | P0 | 3h | DashboardViewModel.kt |
| Add Paging 3 to TimelineDao/Repository/ViewModel | P0 | 8h | TimelineDao, TimelineRepositoryImpl, TimelineViewModel, TimelineScreen |
| Add LIMIT to SmsInboxReader + chunk processing | P0 | 4h | SmsInboxReader.kt, SmsTransactionImporter.kt |
| Fix SmartNotificationWorker with date-bounded query | P0 | 2h | SmartNotificationWorker.kt |
| Fix OverdueDueWorker with targeted query | P0 | 2h | OverdueDueWorker.kt |
| Add missing indexes (Notification, Goal, Wallet) | P0 | 1h | Entity files |

**Estimated Total: 24 hours**

### Phase 2: Performance Optimization (Week 3-4)

| Task | Priority | Effort | Files |
|------|----------|--------|-------|
| Add debounce to WalletViewModel search | P1 | 1h | WalletViewModel.kt |
| Fix MemberDetailsViewModel to use getDuesByClient() | P1 | 1h | MemberDetailsViewModel.kt |
| Add FTS5 for transaction search | P1 | 6h | TransactionDao, entities, migration |
| Precompile regex patterns in BankSmsParser | P1 | 2h | BankSmsParser.kt |
| Add batch insert for backup restore | P1 | 3h | BackupRepositoryImpl.kt |
| Add WorkManager constraints | P1 | 1h | SmsImportScheduler, NotificationScheduler |
| Coalesce SMS broadcast work requests | P1 | 2h | SmsBroadcastReceiver.kt |
| Fix DueViewModel triple memory issue | P1 | 3h | DueViewModel.kt |
| Add keys to all LazyColumn items | P1 | 2h | Multiple screens |
| Fix CalendarViewModel to use date-range query | P1 | 3h | CalendarViewModel.kt, WorkLogDao.kt |

**Estimated Total: 24 hours**

### Phase 3: Architecture Improvements (Week 5-6)

| Task | Priority | Effort | Files |
|------|----------|--------|-------|
| Migrate Double → Long (cents) for money | P2 | 16h | All entities, DAOs, mappers, UI formatters |
| Add data archival strategy | P2 | 8h | New ArchivalWorker, DAO methods |
| Implement analytics caching layer | P2 | 8h | AnalyticsEngine, AnalyticsDao |
| Add Paging 3 to notifications | P2 | 4h | NotificationDao, Repository, ViewModel |
| Add Paging 3 to work logs | P2 | 4h | WorkLogDao, Repository, ViewModel |
| Replace N+1 DueWithPayments with manual JOIN | P2 | 6h | DueDao, DueRepositoryImpl |
| Enable schema export + migration tests | P2 | 4h | AppDatabase, test files |
| Add fallback migration strategy | P2 | 2h | DatabaseModule.kt |

**Estimated Total: 52 hours**

### Phase 4: Hardening (Week 7-8)

| Task | Priority | Effort | Files |
|------|----------|--------|-------|
| Remove redundant indexes on TransactionEntity | P3 | 1h | TransactionEntity.kt |
| Add synchronization to NotificationHelper dedup map | P3 | 1h | NotificationHelper.kt |
| Normalize tags (junction table) | P3 | 6h | New entity, migration, DAO |
| Add performance monitoring/logging | P3 | 4h | New interceptor |
| Load testing with 100K synthetic records | P3 | 8h | Test infrastructure |
| Profile and optimize remaining bottlenecks | P3 | 8h | Various |

**Estimated Total: 28 hours**

---

## Section 7: Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|-----------|--------|------------|
| OOM crash on analytics screen | HIGH (>5K txns) | App crash | Phase 1 fix |
| ANR on dashboard startup | HIGH (>10K txns) | User abandonment | Phase 1 fix |
| Worker failure from OOM | MEDIUM (>50K txns) | Silent data loss | Phase 1 fix |
| SMS import failure on first run | HIGH (large inbox) | Missing transactions | Phase 1 fix |
| Financial precision errors | LOW (accumulates) | Incorrect balances | Phase 3 fix |
| Database migration crash | LOW (old users) | Data loss | Phase 3 fix |
| Battery drain from workers | MEDIUM | User complaints | Phase 2 fix |

---

## Section 8: Architecture Diagram — Current vs Target

### Current Flow (Problematic)
```
DAO (SELECT * FROM table) 
  → Repository (Flow<List<ALL>>)
    → ViewModel (collect ALL, filter in memory)
      → UI (render ALL items)
```

### Target Flow (Scalable)
```
DAO (SELECT * WHERE conditions LIMIT/OFFSET or PagingSource)
  → Repository (Flow<PagingData<T>> or Flow<List<bounded>>)
    → ViewModel (Paging3 cachedIn or bounded StateFlow)
      → UI (LazyColumn with LazyPagingItems, proper keys)
```

---

## Section 9: Quick Wins (< 1 Hour Each)

1. ✅ Add `key` parameter to all `items()` in LazyColumn
2. ✅ Add `.debounce(300)` to WalletViewModel `_filter` flow
3. ✅ Fix MemberDetailsViewModel: use `getDuesByClient(memberId)` 
4. ✅ Fix DueDetailsViewModel: use `getEntityById(id)`
5. ✅ Add `setRequiresBatteryNotLow(true)` to worker constraints
6. ✅ Precompile regex patterns as companion object constants in BankSmsParser
7. ✅ Remove `networkEntities` from DashboardUiState
8. ✅ Add `ORDER BY date DESC` to `getWorkLogsByClient()`

---

## Conclusion

NexTrack's current architecture follows a **"load all, filter locally"** anti-pattern that works fine for small datasets but will catastrophically fail at scale. The good news is that many of the DAO-level bounded queries already exist (e.g., `getRecentTransactions(limit)`, `getDashboardSummary(start, end)`) — they're just not being used by the consumers that need them.

**Phase 1 alone (24 hours of work) will prevent all crash scenarios** and make the app viable for 100K+ records. The remaining phases improve efficiency, data integrity, and long-term maintainability.

**Total Estimated Effort:** ~128 hours across 8 weeks  
**Critical Path:** Phase 1 must be completed before any production release targeting users with >1 year of financial history.
