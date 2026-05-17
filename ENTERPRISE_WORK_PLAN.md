# Enterprise Work Feature — Implementation Plan

Scale the Work/Projects feature from ~hundreds to 10,000+ records across 5 years.

---

## Phase 1: Database & Query Layer (Week 1)

### 1.1 Add Room Indexes

**File:** `core-database/.../entity/WorkLogEntity.kt`

Add composite indexes for all common query patterns:

```kotlin
@Entity(
    tableName = "work_logs",
    indices = [
        Index("date"),
        Index("status"),
        Index("networkEntityId"),
        Index("category"),
        Index("status", "date"),
        Index("networkEntityId", "date")
    ]
)
```

**Why:** Turns O(n) table scans into O(log n) index lookups. Critical for filtered queries on 10k+ rows.

---

### 1.2 Add FTS (Full Text Search)

**New file:** `core-database/.../entity/WorkLogFtsEntity.kt`

```kotlin
@Fts4(contentEntity = WorkLogEntity::class)
@Entity(tableName = "work_logs_fts")
data class WorkLogFtsEntity(
    val title: String,
    val notes: String,
    val category: String,
    val location: String
)
```

**File:** `core-database/.../dao/WorkLogDao.kt` — add FTS query:

```kotlin
@Query("""
    SELECT work_logs.* FROM work_logs
    JOIN work_logs_fts ON work_logs.rowid = work_logs_fts.rowid
    WHERE work_logs_fts MATCH :query
    ORDER BY work_logs.date DESC
""")
abstract fun searchWorkLogsFts(query: String): PagingSource<Int, WorkLogEntity>
```

**File:** `core-database/.../NexTrackDatabase.kt` — register FTS entity in `@Database(entities = [...])`.

**Why:** Instant search across title, notes, category, location for 50k+ rows.

---

### 1.3 Paged DAO Queries

**File:** `core-database/.../dao/WorkLogDao.kt` — add filtered paging query:

```kotlin
@Query("""
    SELECT * FROM work_logs
    WHERE (:status IS NULL OR status = :status)
    AND (:category IS NULL OR category = :category)
    AND (:clientId IS NULL OR networkEntityId = :clientId)
    AND (:fromDate IS NULL OR date >= :fromDate)
    AND (:toDate IS NULL OR date <= :toDate)
    AND (:minIncome IS NULL OR income >= :minIncome)
    AND (:maxIncome IS NULL OR income <= :maxIncome)
    AND (:search IS NULL OR title LIKE '%' || :search || '%')
    ORDER BY
        CASE WHEN :sortBy = 'DATE_DESC' THEN date END DESC,
        CASE WHEN :sortBy = 'DATE_ASC' THEN date END ASC,
        CASE WHEN :sortBy = 'INCOME_DESC' THEN income END DESC,
        CASE WHEN :sortBy = 'INCOME_ASC' THEN income END ASC,
        date DESC
""")
abstract fun getWorkLogsFilteredPaged(
    status: String? = null,
    category: String? = null,
    clientId: Long? = null,
    fromDate: Long? = null,
    toDate: Long? = null,
    minIncome: Double? = null,
    maxIncome: Double? = null,
    search: String? = null,
    sortBy: String = "DATE_DESC"
): PagingSource<Int, WorkLogEntity>
```

---

### 1.4 DB-Level Stats Queries

**File:** `core-database/.../dao/WorkLogDao.kt`

```kotlin
@Query("SELECT COUNT(*) FROM work_logs WHERE status = :status")
abstract fun getCountByStatus(status: String): Flow<Int>

@Query("SELECT SUM(income) FROM work_logs WHERE date BETWEEN :start AND :end")
abstract fun getTotalIncome(start: Long, end: Long): Flow<Double?>

@Query("SELECT SUM(income - expense) FROM work_logs WHERE status = 'Completed'")
abstract fun getTotalProfit(): Flow<Double?>

@Query("SELECT status, COUNT(*) as count FROM work_logs GROUP BY status")
abstract fun getStatusCounts(): Flow<List<StatusCount>>
```

**Why:** Stats computed in SQLite, not Kotlin. O(1) with indexes vs O(n) in-memory.

---

### 1.5 Repository Layer

**File:** `core-data/.../repository/WorkLogRepositoryImpl.kt`

Add paged query method that wraps the DAO PagingSource with entity→model mapping (same pattern as `TransactionRepositoryImpl.getTransactionsFilteredPaged`).

**File:** `core-domain/.../repository/WorkLogRepository.kt`

Add interface method:

```kotlin
fun getWorkLogsFilteredPaged(filter: WorkFilter): PagingSource<Int, WorkLog>
fun searchWorkLogsFts(query: String): PagingSource<Int, WorkLog>
```

---

## Phase 2: ViewModel & Filter Engine (Week 1-2)

### 2.1 WorkFilter Data Class

**New file:** `app/.../features/work/data/WorkFilter.kt`

```kotlin
data class WorkFilter(
    val status: String? = null,
    val category: String? = null,
    val clientId: Long? = null,
    val fromDate: Long? = null,
    val toDate: Long? = null,
    val minIncome: Double? = null,
    val maxIncome: Double? = null,
    val search: String? = null,
    val sortBy: WorkSortType = WorkSortType.DATE_DESC
)

enum class WorkSortType {
    DATE_DESC, DATE_ASC, INCOME_DESC, INCOME_ASC, TITLE_ASC
}
```

---

### 2.2 Rewrite WorkViewModel

**File:** `app/.../features/work/WorkViewModel.kt`

Replace in-memory filtering with Paging 3:

```kotlin
private val _filter = MutableStateFlow(WorkFilter())
val filter = _filter.asStateFlow()

val workPaging: Flow<PagingData<WorkLog>> = _filter
    .flatMapLatest { filter ->
        if (!filter.search.isNullOrBlank() && filter.search.length >= 2) {
            Pager(PagingConfig(pageSize = 50, prefetchDistance = 10)) {
                workLogRepository.searchWorkLogsFts(filter.search)
            }.flow
        } else {
            Pager(PagingConfig(pageSize = 50, prefetchDistance = 10)) {
                workLogRepository.getWorkLogsFilteredPaged(filter)
            }.flow
        }
    }.cachedIn(viewModelScope)

// Stats from DB queries (not in-memory)
val statusCounts: StateFlow<Map<String, Int>> = ...
val totalProfit: StateFlow<Double> = ...
```

Remove: `_allWorkLogs`, in-memory filter/sort, `take(visibleCount)`.

---

### 2.3 Debounced Search

Search input debounced at 300ms before hitting DB:

```kotlin
fun updateSearch(query: String) {
    viewModelScope.launch {
        delay(300)
        _filter.update { it.copy(search = query) }
    }
}
```

---

## Phase 3: Enterprise UI (Week 2)

### 3.1 Table View Toggle

**File:** `app/.../features/work/WorkScreen.kt`

Add a view mode toggle:

```kotlin
enum class WorkViewMode { CARD, TABLE }

var viewMode by rememberSaveable { mutableStateOf(WorkViewMode.CARD) }
```

Card view = current `ProjectRow`.
Table view = dense row with columns: Title | Client | Status | Budget | Date | Progress.

---

### 3.2 Filter Bottom Sheet

**New file:** `app/.../features/work/components/WorkFilterSheet.kt`

Bottom sheet with:
- Status chips (multi-select)
- Date range (quick presets + custom picker)
- Category dropdown (dynamic from DB)
- Client searchable dropdown
- Revenue range slider
- Progress range slider
- Sort options

---

### 3.3 Saved Views

**File:** `app/.../features/work/data/SavedWorkView.kt`

```kotlin
data class SavedWorkView(
    val id: String,
    val name: String,
    val filter: WorkFilter
)
```

Persist with DataStore. Presets:
- "My Pending Jobs"
- "Unpaid Projects"
- "This Month"
- "High Revenue"

UI: horizontal chip row below search bar.

---

### 3.4 Multi-Select & Bulk Actions

Long-press enters selection mode:
- Floating action bar: "23 selected"
- Actions: Mark Complete, Archive, Delete, Export

```kotlin
var selectionMode by remember { mutableStateOf(false) }
val selectedIds = remember { mutableStateListOf<Long>() }
```

---

### 3.5 Sticky Header (Table View)

Column headers remain visible during scroll using `stickyHeader {}` in LazyColumn.

---

## Phase 4: Analytics Dashboard (Week 3)

### 4.1 Work Analytics Screen

**New file:** `app/.../features/work/analytics/WorkAnalyticsScreen.kt`

Sections:
- Monthly revenue trend (line chart, reuse InteractiveTrendChart pattern)
- Profit trend
- Completion rate (% completed vs total)
- Category heatmap (which categories earn most)
- Top clients ranking (by revenue)
- Simple forecast ("Estimated income this month" based on confirmed pipeline)

Data from DB aggregate queries — no in-memory computation.

---

## Phase 5: Archive System (Week 3-4)

### 5.1 Archive Flag

Add `isArchived: Boolean = false` to `WorkLogEntity`.

Index: `Index("isArchived", "date")`

Default queries exclude archived. Separate "Archive" tab shows only archived.

---

### 5.2 Auto-Archive Rule

WorkManager job: archive projects older than 2 years that are Completed/Cancelled.

```kotlin
@Query("UPDATE work_logs SET isArchived = 1 WHERE status IN ('Completed','Cancelled') AND date < :cutoff")
abstract suspend fun archiveOldProjects(cutoff: Long)
```

---

### 5.3 UI Tabs

```
Active | History | Archive
```

- Active = status IN (Pending, Confirmed, In Progress, Scheduled)
- History = Completed + Cancelled (last 2 years)
- Archive = isArchived = true

---

## Phase 6: Performance & Polish (Week 4)

### 6.1 Export

CSV/PDF export of filtered results. Use WorkManager for large exports.

### 6.2 Offline Caching

Already using Room — queries are offline-first. Add `lastSyncedAt` for future cloud sync readiness.

### 6.3 Performance Profiling

- Baseline profile for Compose screens
- Verify no jank with 10k rows + Paging 3
- Memory profiling with LeakCanary

---

## Migration Strategy

### Step 1: Add indexes + FTS (non-breaking, DB migration)
### Step 2: Add paged DAO queries alongside existing ones
### Step 3: Create new WorkViewModel v2 with Paging
### Step 4: Build new WorkScreen behind feature flag
### Step 5: Swap old screen for new when stable
### Step 6: Remove old in-memory code

This ensures zero regression — old code works until new code is validated.

---

## File Change Summary

| File | Change |
|------|--------|
| `core-database/.../entity/WorkLogEntity.kt` | Add indexes, isArchived field |
| `core-database/.../entity/WorkLogFtsEntity.kt` | **New** — FTS entity |
| `core-database/.../dao/WorkLogDao.kt` | Add paged queries, FTS query, stats queries |
| `core-database/.../NexTrackDatabase.kt` | Register FTS entity, bump version, migration |
| `core-domain/.../repository/WorkLogRepository.kt` | Add paged/FTS interface methods |
| `core-data/.../repository/WorkLogRepositoryImpl.kt` | Implement paged/FTS methods |
| `app/.../features/work/data/WorkFilter.kt` | **New** — filter model |
| `app/.../features/work/data/SavedWorkView.kt` | **New** — saved views model |
| `app/.../features/work/WorkViewModel.kt` | Rewrite with Paging 3 + filter flow |
| `app/.../features/work/WorkScreen.kt` | Table view, filter sheet, saved views, bulk actions |
| `app/.../features/work/components/WorkFilterSheet.kt` | **New** — filter bottom sheet |
| `app/.../features/work/components/WorkTableRow.kt` | **New** — dense table row |
| `app/.../features/work/analytics/WorkAnalyticsScreen.kt` | **New** — work analytics |

---

## Priority Order

1. **DB indexes** — instant win, 5 minutes of work
2. **Paged DAO query** — eliminates memory problem
3. **FTS search** — instant enterprise search
4. **WorkViewModel rewrite with Paging 3** — removes all in-memory filtering
5. **Filter bottom sheet** — replaces status-only tabs
6. **Table view** — enterprise density
7. **Saved views** — power user feature
8. **DB-level stats** — fast dashboard
9. **Bulk actions** — productivity
10. **Archive system** — long-term data management
11. **Work analytics** — business intelligence
12. **Export** — reporting

Items 1-4 are the critical path. Without them, 10k+ records will lag regardless of UI.
