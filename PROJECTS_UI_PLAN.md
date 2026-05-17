# Projects Command Center — UI Improvement Plan

Transform the Work screen from a "project list" into an **operations cockpit**.

---

## Phase 1: Command Center Core (Priority)

### 1.1 Smart Attention Chips

**Location:** Top of screen, below search  
**Purpose:** Answer "What needs attention NOW?"

```
[⚠ Overdue 4] [📅 Today 12] [💰 Unpaid ৳58k] [🔥 Emergency 3]
```

**Implementation:**
- File: `app/.../features/work/components/SmartChips.kt` (new)
- Data: DB queries for overdue count, today count, unpaid sum, high-priority count
- DAO queries needed:
  ```kotlin
  @Query("SELECT COUNT(*) FROM work_logs WHERE status NOT IN ('Completed','Cancelled') AND date < :today")
  fun getOverdueCount(today: Long): Flow<Int>
  
  @Query("SELECT COUNT(*) FROM work_logs WHERE date BETWEEN :todayStart AND :todayEnd")
  fun getTodayCount(todayStart: Long, todayEnd: Long): Flow<Int>
  
  @Query("SELECT SUM(income - paidAmount) FROM work_logs WHERE income > paidAmount AND status = 'Completed'")
  fun getUnpaidTotal(): Flow<Double?>
  
  @Query("SELECT COUNT(*) FROM work_logs WHERE priority = 'High' AND status NOT IN ('Completed','Cancelled')")
  fun getEmergencyCount(): Flow<Int>
  ```
- Tap chip → sets filter in WorkViewModel

---

### 1.2 Upcoming Work Radar

**Location:** Below smart chips  
**Purpose:** Show what's coming (today, tomorrow, this week)

```
TODAY                    TOMORROW              THIS WEEK
┌──────────┐           ┌──────────┐          ┌──────────┐
│ 09:00    │           │ CCTV     │          │ 14 jobs  │
│ Router   │           │ Office   │          │ ৳120k    │
│ 70% ████ │           │ Survey   │          │          │
└──────────┘           └──────────┘          └──────────┘
```

**Implementation:**
- File: `app/.../features/work/components/UpcomingRadar.kt` (new)
- Horizontal `LazyRow` with day-grouped cards
- Query: `WHERE date >= :today AND status NOT IN ('Completed','Cancelled') ORDER BY date ASC LIMIT 20`
- Each card: title, time, progress bar, status color indicator
- Collapsible (user can hide when not needed)

---

### 1.3 Compact Project Rows

**Replace current `ProjectRow`** with a denser 2-line format:

Current (3+ lines, spacious):
```
● CCTV Office
  Rahim Enterprise · CCTV
  ৳40,000        Today
```

New compact (2 lines max):
```
● CCTV Office                    ৳40k
  Rahim · Tomorrow · 70% ████
```

**Implementation:**
- File: `app/.../features/work/WorkScreen.kt` — update `ProjectRow`
- Reduce padding from 10dp to 6dp vertical
- Single row: title + amount on line 1, metadata on line 2
- Progress as inline mini bar (not separate line)
- Shows 2x more projects on screen

---

### 1.4 Quick Analytics Snapshot

**Location:** Between radar and project list  
**Purpose:** At-a-glance business health

```
┌─────────┬─────────┬─────────┐
│ Revenue │ Profit  │ Active  │
│ ৳4.2M   │ ৳1.8M   │ 23      │
│ +12%    │ +8%     │ -2      │
└─────────┴─────────┴─────────┘
```

**Implementation:**
- File: `app/.../features/work/components/QuickAnalytics.kt` (new)
- 3 mini cards in a Row
- Data from existing `WorkStats` (already in ViewModel)
- Collapsible

---

## Phase 2: Workspace Modes

### 2.1 View Mode Toggle

Add toggle below analytics:

```
[Cards] [Compact] [Table]
```

**Implementation:**
- `WorkViewMode` enum: `CARDS`, `COMPACT`, `TABLE`
- `rememberSaveable` for persistence across navigation
- Each mode renders different composable for project items

---

### 2.2 Table View

Dense enterprise table with horizontal scroll:

```
Title        │ Client  │ Status │ Budget │ Paid │ Due
─────────────┼─────────┼────────┼────────┼──────┼────
CCTV Office  │ Rahim   │ Active │ ৳40k   │ 40%  │ May 20
Router Setup │ ABC     │ Done   │ ৳10k   │ 100% │ —
```

**Implementation:**
- File: `app/.../features/work/components/WorkTableView.kt` (new)
- `LazyColumn` with sticky header row
- Horizontal scroll for columns that don't fit
- Columns: Title, Client, Status, Budget, Paid%, Profit, Due Date, Priority
- Tap row → navigate to details

---

### 2.3 Timeline View

Vertical timeline grouped by date:

```
── Today ──────────────
  ● 09:00 CCTV Install (70%)
  ● 14:00 Router Setup (pending)

── Tomorrow ───────────
  ● Office Survey
  ● Client Meeting
```

**Implementation:**
- File: `app/.../features/work/components/WorkTimelineView.kt` (new)
- Group paged items by date
- Show time if `startTime` exists
- Status-colored dot indicator

---

## Phase 3: Enterprise Filters & Saved Views

### 3.1 Filter Bottom Sheet Redesign

Replace status-only tabs with full filter sheet:

```
┌─────────────────────────┐
│ Filters                 │
├─────────────────────────┤
│ Status    [chips]       │
│ Priority  [chips]       │
│ Date      [presets]     │
│ Client    [dropdown]    │
│ Revenue   [slider]     │
│ Sort      [options]     │
├─────────────────────────┤
│ [Clear All] [Apply]    │
└─────────────────────────┘
```

**Implementation:**
- File: `app/.../features/work/components/WorkFilterSheet.kt` (new)
- Multi-select status chips
- Date presets: Today, This Week, This Month, Last 90 Days, This Year, Custom
- Client searchable dropdown (from `clients` state)
- Revenue range slider
- All map to `WorkFilter` fields

---

### 3.2 Active Filter Pills

Show active filters below search:

```
[Pending ×] [This Month ×] [High Priority ×] [Clear All]
```

**Implementation:**
- Derive from `WorkFilter` state
- Each pill is removable (resets that filter field)
- "Clear All" calls `viewModel.clearFilters()`

---

### 3.3 Saved Views

Horizontal chip row:

```
[All] [Upcoming] [Unpaid] [High Revenue] [Emergency] [+]
```

**Implementation:**
- File: `app/.../features/work/data/SavedWorkView.kt` (new)
- Persist with DataStore
- Each view = a `WorkFilter` preset
- Default presets:
  - "Upcoming" → `fromDate = today, sortBy = DATE_ASC`
  - "Unpaid" → `status = Completed, custom: income > paidAmount`
  - "High Revenue" → `sortBy = INCOME_DESC`
  - "Emergency" → `priority = High`

---

## Phase 4: Smart Actions & Health

### 4.1 Project Health Score

Calculate per-project:

```kotlin
fun WorkLog.healthScore(): Int {
    var score = 100
    if (isOverdue) score -= 30
    if (paymentProgress < 0.5f && status == "Completed") score -= 20
    if (progress < 50 && isOlderThan(7.days)) score -= 15
    if (expense > income * 0.8) score -= 15
    return score.coerceIn(0, 100)
}
```

Display: 🟢 (80+) 🟡 (50-79) 🔴 (<50)

Show as colored dot in compact/table views.

---

### 4.2 Smart Action Cards (Rule-Based)

```
⚠ Ask payment from ABC Corp — unpaid 14 days
🔥 Emergency project delayed — CCTV Office
📅 Tomorrow: 3 projects missing workflow steps
💰 High expense alert — Router Setup (margin < 10%)
```

**Implementation:**
- File: `app/.../features/work/components/SmartActions.kt` (new)
- Rules engine in ViewModel:
  - Unpaid > 7 days after completion
  - High priority + overdue
  - Tomorrow's work with incomplete milestones
  - Expense > 80% of income
- Show top 3 actions, expandable

---

## Phase 5: Historical Analytics

### 5.1 Work Analytics Section

Accessible via "Analytics" tab or scroll section:

- Monthly revenue trend (reuse chart pattern from AnalyticsScreen)
- Completion rate over time
- Top 5 clients by revenue
- Best/worst categories by profit margin
- Average project duration

**Implementation:**
- File: `app/.../features/work/analytics/WorkAnalyticsSection.kt` (new)
- DB aggregate queries (already have some in DAO)
- Collapsible section at bottom of command center

---

## New Screen Structure

```kotlin
LazyColumn {
    // Layer 1: Attention
    item { SearchBar(...) }
    item { SmartChips(overdue, today, unpaid, emergency) }
    
    // Layer 2: Upcoming
    item { UpcomingRadar(upcomingWork) }
    
    // Layer 3: Analytics snapshot
    item { QuickAnalytics(stats) }
    
    // Layer 4: Workspace
    item { ViewModeToggle(mode) }
    item { ActiveFilterPills(filter) }
    item { SavedViewsRow(views) }
    
    // Project items (paged)
    when (viewMode) {
        COMPACT -> items(pagedItems) { CompactProjectRow(it) }
        TABLE -> item { WorkTableView(pagedItems) }
        TIMELINE -> items(grouped) { TimelineGroup(it) }
    }
}
```

---

## File Summary

| File | Type | Purpose |
|------|------|---------|
| `work/components/SmartChips.kt` | New | Attention chips (overdue, today, unpaid) |
| `work/components/UpcomingRadar.kt` | New | Horizontal upcoming work carousel |
| `work/components/QuickAnalytics.kt` | New | 3-card analytics snapshot |
| `work/components/WorkTableView.kt` | New | Enterprise table view |
| `work/components/WorkTimelineView.kt` | New | Timeline grouped by date |
| `work/components/WorkFilterSheet.kt` | New | Full filter bottom sheet |
| `work/components/SmartActions.kt` | New | Rule-based action recommendations |
| `work/components/CompactProjectRow.kt` | New | Dense 2-line project row |
| `work/data/SavedWorkView.kt` | New | Saved view model + DataStore |
| `work/WorkScreen.kt` | Update | Compose all layers together |
| `work/WorkViewModel.kt` | Update | Add upcoming, smart chip, health queries |
| `core-database/.../WorkLogDao.kt` | Update | Add overdue/today/unpaid queries |

---

## Implementation Priority

1. **Compact rows** — instant density improvement, 30 min
2. **Smart chips** — "what needs attention" at a glance, 1 hr
3. **Upcoming radar** — operational view, 1.5 hr
4. **View mode toggle** — user choice, 30 min
5. **Filter sheet** — replace basic tabs, 2 hr
6. **Active filter pills** — visibility, 30 min
7. **Quick analytics** — business snapshot, 1 hr
8. **Table view** — enterprise density, 2 hr
9. **Saved views** — power user, 1.5 hr
10. **Smart actions** — intelligence layer, 2 hr
11. **Timeline view** — operational planning, 1.5 hr
12. **Health score** — instant project assessment, 1 hr

Total: ~15 hours of focused implementation.

Items 1-6 transform the screen from "list" to "command center".
Items 7-12 add enterprise depth.
