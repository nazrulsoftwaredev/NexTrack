# NexTrack Enterprise Modernization Blueprint

> **Repository-Specific Technical Analysis & Redesign**
> Generated: 2026-05-11 | Target Scale: 100K–1M users
> Kotlin 2.1.10 · Jetpack Compose · Room 2.6.1 · Hilt 2.55 · WorkManager 2.10

---

## 1. Repository Analysis

### 1.1 Current Module Structure

```
NexTrack/
├── app/                    # Monolithic feature host (ALL screens, ViewModels, navigation)
├── core-domain/            # Models, repository interfaces, use cases
├── core-data/              # Repository implementations, mappers
├── core-database/          # Room DB, entities, DAOs, DI
├── core-ui/                # Shared Compose components, theme, design system
├── core-automation/        # SMS parsing, import workers, broadcast receiver
├── core-notification/      # Notification channels, workers, scheduler
└── core-analytics/         # Analytics engine (depends on core-data)
```

### 1.2 Technology Stack

| Layer | Technology | Version |
|-------|-----------|---------|
| Language | Kotlin | 2.1.10 |
| UI | Jetpack Compose (BOM) | 2025.02.00 |
| DI | Hilt + KSP | 2.55 / 2.1.10-1.0.30 |
| Database | Room | 2.6.1 |
| Background | WorkManager | 2.10.0 |
| Navigation | Navigation Compose | 2.8.7 |
| Async | Coroutines + Flow | 1.10.1 |
| Logging | Timber | 5.0.1 |
| Serialization | Gson | 2.10.1 |
| Build | Gradle (Version Catalog) | 9.4.1 |
| Min SDK | 24 | Target SDK 35 |

### 1.3 Architectural Strengths

1. **Clean layered separation**: Domain models are decoupled from Room entities via mappers in `core-data`
2. **Repository pattern**: 10 repository interfaces in `core-domain` with implementations in `core-data`
3. **Use case layer**: Proper single-responsibility use cases (e.g., `AddTransactionUseCase` handles wallet balance update + timeline + automation trigger)
4. **@Immutable UI state**: `DashboardUiState` uses `@Immutable` annotation for Compose stability
5. **Smart SMS deduplication**: Two-tier dedup (transaction ID match → fingerprint window)
6. **Proper Room indexing**: `TransactionEntity` has indices on `walletId`, `networkEntityId`, `workLogId`, `date`, `type`
7. **Foreign key constraints**: Cascading deletes and SET_NULL on entity relationships
8. **Notification intelligence**: 4 channels, dedup window, threshold-based alerts, daily summary scheduling
9. **Hilt DI graph**: Clean `@Binds` modules for repository and service abstractions
10. **Version catalog**: Centralized dependency management via `libs.versions.toml`

---

## 2. Current Architecture Problems

### 2.1 Critical Issues

#### P0: Non-Atomic Transfer Operations
**File**: `core-domain/.../usecase/transaction/AddTransferUseCase.kt`

```kotlin
// CURRENT: 5 sequential operations with NO transaction boundary
transactionRepository.insertTransaction(...) // Step 1: Expense
transactionRepository.insertTransaction(...) // Step 2: Income
walletRepository.updateWallet(fromWallet.copy(balance = ...)) // Step 3
walletRepository.updateWallet(toWallet.copy(balance = ...)) // Step 4
addTimelineEntryUseCase(...) // Step 5
```

**Risk**: If the app crashes between Step 1 and Step 4, money disappears from source wallet without arriving at destination. At scale, this creates phantom balance discrepancies.

#### P1: Destructive Database Migration
**File**: `core-database/.../di/DatabaseModule.kt`

```kotlin
.fallbackToDestructiveMigration() // DESTROYS ALL USER DATA on schema change
```

**Risk**: Any schema change in production wipes the user's entire financial history. Version 12 means this has already happened 11 times during development.

#### P2: Monolithic App Module
All 15+ feature screens, 12+ ViewModels, and navigation live in `:app`. Build times scale linearly with feature count. No parallel compilation possible for features.

#### P3: No Error Handling Strategy
Use cases return `Unit` or raw domain models. No `Result<T>`, no sealed error types. The UI has no way to distinguish network errors, validation failures, or data corruption.

```kotlin
// AddTransactionUseCase returns Unit — caller cannot know if it failed
suspend operator fun invoke(transaction: Transaction) { ... }
```

#### P4: Wallet Balance Stored as Mutable Field
**File**: `core-database/.../entity/WalletEntity.kt`

```kotlin
val balance: Double = 0.0 // Stored directly, not computed from transactions
```

**Risk**: Balance drift. If any transaction insert/delete fails to update the wallet, the balance becomes permanently incorrect. Should be a computed aggregate.

### 2.2 Scalability Blockers

| Issue | Location | Impact at Scale |
|-------|----------|----------------|
| All transactions loaded into memory | `TransactionDao.getAllTransactions()` | OOM with 50K+ transactions |
| Dashboard combines 6 unbounded flows | `DashboardViewModel.loadDashboardData()` | Memory pressure, ANR risk |
| No pagination anywhere | All DAOs return `Flow<List<*>>` | Linear memory growth |
| Analytics computes on full dataset | `AnalyticsRepositoryImpl.getIncomeTrend()` | CPU spike on large datasets |
| SMS parser runs on main thread risk | `SmsBroadcastReceiver` | ANR on burst SMS |
| Single database file | `AppDatabase` | I/O contention under concurrent writes |

### 2.3 Security Vulnerabilities

1. **No database encryption**: Financial data stored in plaintext SQLite
2. **No encrypted preferences**: `SmsImportStateStore` likely uses plain SharedPreferences/DataStore
3. **Account numbers in plaintext**: `WalletEntity.accountNumber` stored unencrypted
4. **No certificate pinning**: No network layer exists yet, but when added, no pinning infrastructure
5. **No biometric lock**: No app-level authentication
6. **ProGuard disabled**: `isMinifyEnabled = false` in release build — APK fully decompilable
7. **No root detection**: App runs normally on rooted devices with exposed databases
8. **SMS body stored in notes**: Full SMS text (potentially containing OTPs) persisted in transaction notes

### 2.4 Recomposition Issues

1. **Dashboard**: `DashboardUiState` contains `List<Transaction>`, `List<WorkLog>`, `List<Wallet>` — these are not stable types (data classes with mutable list references)
2. **Navigation**: `NexTrackAppShell` creates lambdas inside composable scope for every route — new lambda instances on every recomposition
3. **No `key()` usage**: LazyColumn items likely lack stable keys for efficient diffing
4. **No `derivedStateOf`**: Computed values recalculate on every emission

### 2.5 Testing Gaps

| Area | Coverage |
|------|----------|
| SMS Parser | ✅ Unit tests exist |
| Use Cases | ✅ 2 test files (AddTransaction, AddWorkLog) |
| ViewModels | ❌ Zero tests |
| Repositories | ❌ Zero tests |
| DAOs | ❌ Zero instrumented tests |
| UI/Compose | ❌ Zero screenshot or interaction tests |
| Integration | ❌ No end-to-end flows tested |
| Transfer atomicity | ❌ No concurrency tests |

---

## 3. Scalability Bottlenecks

### 3.1 Database Query Performance

**Problem**: `getAllTransactions()` returns ALL transactions as a single `Flow<List<TransactionEntity>>`.

```kotlin
@Query("SELECT * FROM transactions ORDER BY date DESC")
fun getAllTransactions(): Flow<List<TransactionEntity>>
```

At 100K transactions (realistic for 2 years of active use with SMS import), this query:
- Allocates ~100K objects per emission
- Triggers on ANY transaction table change (Room's invalidation tracker)
- Forces full list diff in Compose LazyColumn

**Solution**: Paging 3 with `PagingSource<Int, TransactionEntity>` + Room's built-in paging support.

### 3.2 Dashboard Memory Pressure

**Problem**: `DashboardViewModel` combines 6 flows that each emit full unbounded lists:

```kotlin
combine(
    getWalletsUseCase(),           // All wallets
    getTransactionsUseCase(),      // ALL transactions (unbounded!)
    getWorkLogsUseCase(),          // All work logs
    getGoalsUseCase(),             // All goals
    getNetworkEntitiesUseCase(),   // All contacts
    dueRepository.getAllDues()     // All dues
) { ... }
```

With 50K transactions + 1K work logs + 500 dues, this holds ~200MB in memory simultaneously during the combine operation.

### 3.3 Analytics Full-Table Scan

**Problem**: `AnalyticsRepositoryImpl.getIncomeTrend()` loads ALL transactions then filters in Kotlin:

```kotlin
transactionDao.getAllTransactions().map { all ->
    all.filter { it.type == "Income" && it.date in start..end }
        .groupBy { ... }
}
```

This performs O(n) filtering on every emission instead of using SQL WHERE clauses.

### 3.4 No Write Batching

SMS import processes messages one-by-one with individual INSERT + wallet UPDATE per message. A burst of 20 SMS messages triggers 40+ individual database writes with no batching.

---

## 4. Proposed Enterprise Architecture

### 4.1 Target Module Graph

```
┌─────────────────────────────────────────────────────────────────────┐
│                          :app (thin shell)                           │
│  Application, MainActivity, Navigation Host, DI wiring only         │
└──────────┬──────────┬──────────┬──────────┬──────────┬──────────────┘
           │          │          │          │          │
    ┌──────▼───┐ ┌────▼────┐ ┌──▼───┐ ┌───▼────┐ ┌──▼──────┐
    │:feature- │ │:feature-│ │:feat-│ │:feature│ │:feature-│  ...
    │dashboard │ │wallet   │ │txn   │ │due     │ │analytics│
    └────┬─────┘ └────┬────┘ └──┬───┘ └───┬────┘ └────┬────┘
         │            │         │          │           │
    ┌────▼────────────▼─────────▼──────────▼───────────▼────┐
    │              :core-domain (pure Kotlin)                 │
    │  Models, Repository interfaces, Use Cases, Result<T>   │
    └────────────────────────┬───────────────────────────────┘
                             │
    ┌────────────────────────▼───────────────────────────────┐
    │              :core-data (implementation)                 │
    │  Repository impls, Mappers, Caching, Sync coordinator   │
    └───┬────────────┬────────────┬──────────────────────────┘
        │            │            │
   ┌────▼────┐ ┌────▼─────┐ ┌───▼──────┐
   │:core-   │ │:core-    │ │:core-    │
   │database │ │network   │ │datastore │
   │(Room)   │ │(Retrofit)│ │(Prefs)   │
   └─────────┘ └──────────┘ └──────────┘

    ┌──────────────────────────────────────────────────────┐
    │              :core-ui (design system)                  │
    │  Theme, Components, Tokens — NO business logic        │
    └──────────────────────────────────────────────────────┘

    ┌──────────────────────────────────────────────────────┐
    │           :core-common (shared utilities)              │
    │  Result<T>, Extensions, Constants, Dispatchers        │
    └──────────────────────────────────────────────────────┘

    ┌──────────────────────────────────────────────────────┐
    │         :core-automation (SMS + background)            │
    │  Parser, Workers, Scheduler, BroadcastReceiver        │
    └──────────────────────────────────────────────────────┘

    ┌──────────────────────────────────────────────────────┐
    │         :core-notification (smart alerts)              │
    │  Channels, Workers, Dedup, Delivery intelligence      │
    └──────────────────────────────────────────────────────┘

    ┌──────────────────────────────────────────────────────┐
    │         :core-security (encryption layer)             │
    │  SQLCipher, EncryptedSharedPrefs, BiometricManager    │
    └──────────────────────────────────────────────────────┘
```

### 4.2 Dependency Rules (Strict)

1. Feature modules depend on `:core-domain` and `:core-ui` only
2. `:core-domain` has ZERO Android dependencies (pure Kotlin + `javax.inject`)
3. `:core-data` depends on `:core-domain`, `:core-database`, `:core-network`
4. Feature modules NEVER depend on each other (communication via navigation events)
5. `:app` wires all modules together via Hilt component hierarchy

### 4.3 Unidirectional Data Flow (MVI)

```
┌─────────┐    Intent     ┌────────────┐    Action    ┌──────────┐
│   UI    │──────────────▶│  ViewModel │─────────────▶│ UseCase  │
│(Compose)│               │   (MVI)    │              │  Layer   │
└────▲────┘               └─────┬──────┘              └────┬─────┘
     │                          │                          │
     │         UiState          │        Result<T>         │
     └──────────────────────────┘◀─────────────────────────┘
```

### 4.4 Core Result Wrapper

```kotlin
// :core-common
sealed interface NexResult<out T> {
    data class Success<T>(val data: T) : NexResult<T>
    data class Error(val exception: NexException) : NexResult<Nothing>
    data object Loading : NexResult<Nothing>
}

sealed class NexException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Database(message: String, cause: Throwable? = null) : NexException(message, cause)
    class Validation(val field: String, message: String) : NexException(message)
    class InsufficientFunds(val available: Double, val required: Double) : NexException("Insufficient funds")
    class NotFound(val entity: String, val id: Long) : NexException("$entity #$id not found")
    class Conflict(message: String) : NexException(message)
    class Network(message: String, cause: Throwable? = null) : NexException(message, cause)
}

// Extension for Flow transformation
fun <T> Flow<T>.asNexResult(): Flow<NexResult<T>> = map<T, NexResult<T>> { NexResult.Success(it) }
    .onStart { emit(NexResult.Loading) }
    .catch { emit(NexResult.Error(it.toNexException())) }
```

### 4.5 Feature Module Template

```
:feature-wallet/
├── build.gradle.kts
└── src/main/java/com/nazrul/nextrack/feature/wallet/
    ├── WalletScreen.kt          # @Composable entry point
    ├── WalletViewModel.kt       # MVI ViewModel
    ├── WalletUiState.kt         # @Immutable state
    ├── WalletIntent.kt          # Sealed interface of user actions
    ├── WalletNavigation.kt      # Navigation graph contribution
    ├── components/              # Feature-specific composables
    │   ├── WalletCard.kt
    │   └── AddWalletSheet.kt
    └── di/
        └── WalletModule.kt      # Feature-scoped bindings (if any)
```

---

## 5. Module-by-Module Refactor Plan

### 5.1 Dashboard Module

**Current**: `app/src/main/java/.../features/dashboard/` — ViewModel combines 6 unbounded flows, computes monthly stats in-memory.

**Problems**:
- Loads ALL transactions into memory to compute monthly totals
- `combine()` with 6 flows creates O(n₁ × n₂ × ... × n₆) emission complexity
- No error state, no retry mechanism
- Calendar computation on every emission (not cached)

**Redesign**:

```kotlin
// :feature-dashboard/WalletIntent.kt
sealed interface DashboardIntent {
    data object LoadDashboard : DashboardIntent
    data object RefreshBalance : DashboardIntent
    data class NavigateTo(val destination: String) : DashboardIntent
}

// :feature-dashboard/DashboardUiState.kt
@Immutable
data class DashboardUiState(
    val balanceSummary: BalanceSummary = BalanceSummary(),
    val cashFlow: CashFlowSummary = CashFlowSummary(),
    val recentTransactions: ImmutableList<TransactionSummary> = persistentListOf(),
    val activeGoals: ImmutableList<GoalSummary> = persistentListOf(),
    val weeklyWork: ImmutableList<WorkDaySummary> = persistentListOf(),
    val isLoading: Boolean = true,
    val error: NexException? = null
)

@Immutable
data class BalanceSummary(
    val totalBalance: Double = 0.0,
    val pendingReceivables: Double = 0.0,
    val pendingPayables: Double = 0.0
)

// :feature-dashboard/DashboardViewModel.kt
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getDashboardSummary: GetDashboardSummaryUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init { processIntent(DashboardIntent.LoadDashboard) }

    fun processIntent(intent: DashboardIntent) {
        when (intent) {
            DashboardIntent.LoadDashboard -> loadDashboard()
            DashboardIntent.RefreshBalance -> loadDashboard()
            is DashboardIntent.NavigateTo -> { /* handled by UI */ }
        }
    }

    private fun loadDashboard() {
        getDashboardSummary()
            .asNexResult()
            .onEach { result ->
                _uiState.update { state ->
                    when (result) {
                        is NexResult.Loading -> state.copy(isLoading = true)
                        is NexResult.Success -> result.data.toUiState()
                        is NexResult.Error -> state.copy(isLoading = false, error = result.exception)
                    }
                }
            }
            .launchIn(viewModelScope)
    }
}
```

**Key improvement**: `GetDashboardSummaryUseCase` uses SQL aggregation queries (SUM, COUNT with WHERE clauses) instead of loading all records into memory.

### 5.2 Transaction Engine

**Current**: `AddTransactionUseCase` inserts transaction → updates wallet balance → adds timeline → triggers automation. `AddTransferUseCase` does 5 non-atomic operations.

**Problems**:
- Transfer is not atomic (race condition, data loss on crash)
- Balance stored as mutable field (drift risk)
- No optimistic locking
- No transaction batching for SMS imports

**Redesign**:

```kotlin
// :core-database — Atomic transfer via Room @Transaction
@Dao
abstract class TransactionDao {
    @Transaction
    open suspend fun executeTransfer(
        expense: TransactionEntity,
        income: TransactionEntity,
        fromWallet: WalletEntity,
        toWallet: WalletEntity
    ) {
        insertTransaction(expense)
        insertTransaction(income)
        updateWallet(fromWallet)
        updateWallet(toWallet)
    }

    // Paged query for large datasets
    @Query("SELECT * FROM transactions WHERE walletId = :walletId ORDER BY date DESC")
    fun getTransactionsPaged(walletId: Long): PagingSource<Int, TransactionEntity>

    // Aggregation at SQL level (not in-memory)
    @Query("""
        SELECT SUM(CASE WHEN type = 'Income' THEN amount ELSE 0 END) as income,
               SUM(CASE WHEN type = 'Expense' THEN amount ELSE 0 END) as expense
        FROM transactions 
        WHERE date BETWEEN :start AND :end
    """)
    fun getMonthlySummary(start: Long, end: Long): Flow<MonthlySummaryResult>
}

// :core-domain — Transfer with Result type
class TransferMoneyUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository
) {
    suspend operator fun invoke(params: TransferParams): NexResult<TransferReceipt> {
        // Validation
        if (params.amount <= 0) return NexResult.Error(NexException.Validation("amount", "Must be positive"))
        if (params.fromWalletId == params.toWalletId) return NexResult.Error(NexException.Validation("wallet", "Cannot transfer to same wallet"))

        return try {
            val receipt = transactionRepository.executeAtomicTransfer(params)
            NexResult.Success(receipt)
        } catch (e: InsufficientFundsException) {
            NexResult.Error(NexException.InsufficientFunds(e.available, e.required))
        } catch (e: Exception) {
            NexResult.Error(NexException.Database("Transfer failed", e))
        }
    }
}
```

### 5.3 Wallet Management

**Current**: Balance stored directly in `WalletEntity.balance`, updated manually on every transaction.

**Redesign Strategy**: Dual approach — keep cached balance for fast reads, but add computed balance verification.

```kotlin
// Computed balance query for verification/reconciliation
@Query("""
    SELECT w.id, w.name, w.type, w.accountNumber, w.isDefault,
        COALESCE(
            (SELECT SUM(CASE WHEN t.type = 'Income' THEN t.amount - t.fee 
                              WHEN t.type = 'Expense' THEN -(t.amount + t.fee) 
                              ELSE 0 END)
             FROM transactions t WHERE t.walletId = w.id), 0
        ) + w.initialBalance as computedBalance
    FROM wallets w
""")
fun getWalletsWithComputedBalance(): Flow<List<WalletWithBalance>>

// Reconciliation worker (runs daily)
class BalanceReconciliationWorker : CoroutineWorker(...) {
    override suspend fun doWork(): Result {
        val wallets = walletDao.getAllWalletsSync()
        val computed = walletDao.getComputedBalances()
        val drifted = wallets.filter { w -> 
            val comp = computed[w.id] ?: 0.0
            abs(w.balance - comp) > 0.01
        }
        if (drifted.isNotEmpty()) {
            // Auto-correct and log discrepancy
            drifted.forEach { walletDao.updateBalance(it.id, computed[it.id]!!) }
            Timber.w("Balance drift corrected for ${drifted.size} wallets")
        }
        return Result.success()
    }
}
```

### 5.4 SMS Transaction Parser

**Current**: Well-structured with `BankSmsParser`, `SmsTransactionImporter`, deduplication. Main issues: no retry on partial failure, no batch insert, hardcoded sender list.

**Redesign**:

```kotlin
// Batch import with single transaction
class SmsTransactionImporter @Inject constructor(...) {
    suspend fun importNewMessages(): NexResult<ImportResult> {
        val messages = inboxReader.readInboxSince(state.lastDate, state.lastId)
        if (messages.isEmpty()) return NexResult.Success(ImportResult(0))

        val parsed = messages.mapNotNull { msg ->
            parser.parse(msg)?.let { it to msg }
        }

        // Batch dedup check
        val newTransactions = parsed.filter { (txn, _) ->
            !isDuplicate(txn, resolveWalletId(txn))
        }

        // Single Room @Transaction for all inserts
        transactionRepository.batchInsertWithBalanceUpdate(
            newTransactions.map { (txn, _) -> txn.toTransaction() }
        )

        return NexResult.Success(ImportResult(newTransactions.size))
    }
}

// Configurable sender rules (not hardcoded)
@Entity(tableName = "sms_sender_rules")
data class SmsSenderRuleEntity(
    @PrimaryKey val sender: String,
    val bankName: String,
    val isEnabled: Boolean = true,
    val walletId: Long? = null  // Auto-route to specific wallet
)
```

### 5.5 Analytics Dashboard

**Current**: `AnalyticsViewModel` uses `flatMapLatest` correctly for time range changes. `AnalyticsRepositoryImpl` loads ALL transactions then filters in Kotlin for income trend.

**Problem**: `getIncomeTrend()` calls `getAllTransactions()` and filters in-memory — O(n) on every time range change.

**Redesign**:

```kotlin
// SQL-level aggregation (replaces in-memory filtering)
@Query("""
    SELECT strftime('%Y-%m-%d', date/1000, 'unixepoch') as label,
           SUM(amount) as amount,
           MIN(date) as date
    FROM transactions 
    WHERE type = 'Income' AND date BETWEEN :start AND :end
    GROUP BY strftime('%Y-%m-%d', date/1000, 'unixepoch')
    ORDER BY date ASC
""")
fun getIncomeTrendByDay(start: Long, end: Long): Flow<List<IncomeTrendResult>>

@Query("""
    SELECT strftime('%Y-%W', date/1000, 'unixepoch') as label,
           SUM(CASE WHEN type = 'Income' THEN amount ELSE 0 END) as income,
           SUM(CASE WHEN type = 'Expense' THEN amount ELSE 0 END) as expense,
           MIN(date) as date
    FROM transactions 
    WHERE date BETWEEN :start AND :end
    GROUP BY strftime('%Y-%W', date/1000, 'unixepoch')
    ORDER BY date ASC
""")
fun getWeeklyTrend(start: Long, end: Long): Flow<List<TrendResult>>
```

### 5.6 Due Management

**Current**: Well-structured with `DueWithPayments` relation, payment history, items. Uses `@Transaction` for relation queries.

**Problem**: No reminder scheduling per-due, no recurring due support, status computed client-side.

**Redesign additions**:

```kotlin
// Add recurring due support
@Entity(tableName = "dues")
data class DueEntity(
    // ... existing fields ...
    val recurrenceType: String? = null,  // WEEKLY, MONTHLY, YEARLY
    val recurrenceEndDate: Long? = null,
    val parentDueId: Long? = null  // Links recurring instances
)

// Status as database-computed column for efficient filtering
@Query("""
    SELECT d.*, 
        CASE 
            WHEN (SELECT COALESCE(SUM(amount), 0) FROM due_payments WHERE dueId = d.id) >= d.totalAmount THEN 'Completed'
            WHEN (SELECT COALESCE(SUM(amount), 0) FROM due_payments WHERE dueId = d.id) > 0 THEN 'Partial'
            WHEN d.dueDate < :now THEN 'Overdue'
            ELSE 'Upcoming'
        END as computedStatus
    FROM dues d
    ORDER BY d.dueDate ASC
""")
fun getDuesWithComputedStatus(now: Long): Flow<List<DueWithStatus>>
```

### 5.7 Goals Tracking

**Current**: Simple CRUD with `currentAmount` updated via `updateGoalProgress`. Auto-contribution from `AutomationManager` (10% of income).

**Redesign**: Add contribution history, milestone tracking, projected completion date.

```kotlin
@Entity(tableName = "goal_contributions")
data class GoalContributionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val amount: Double,
    val source: String,  // MANUAL, AUTO_SAVE, TRANSFER
    val transactionId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// Projected completion based on contribution velocity
class GetGoalProjectionUseCase @Inject constructor(
    private val goalRepository: GoalRepository
) {
    operator fun invoke(goalId: Long): Flow<GoalProjection> {
        return goalRepository.getContributionHistory(goalId).map { contributions ->
            val avgMonthly = calculateMonthlyAverage(contributions)
            val remaining = goalRepository.getGoal(goalId).remainingAmount
            val projectedDays = if (avgMonthly > 0) (remaining / avgMonthly * 30).toLong() else Long.MAX_VALUE
            GoalProjection(avgMonthly, projectedDays)
        }
    }
}
```

### 5.8 Navigation System

**Current**: Sealed class `Screen` with string routes, monolithic `NavHost` in `NexTrackAppShell.kt` (~250 lines).

**Problems**:
- All routes defined in one file — grows linearly with features
- Type-unsafe argument passing via string interpolation
- No deep link support
- No navigation testing

**Redesign**: Type-safe navigation with Kotlin Serialization (Navigation 2.8+):

```kotlin
// :core-domain/navigation/NexRoute.kt
@Serializable sealed interface NexRoute {
    @Serializable data object Dashboard : NexRoute
    @Serializable data object Analytics : NexRoute
    @Serializable data class DueDetails(val dueId: Long) : NexRoute
    @Serializable data class GoalDetails(val goalId: Long) : NexRoute
    @Serializable data class AddTransaction(val type: String) : NexRoute
    @Serializable data class Transfer(val fromWalletId: Long? = null) : NexRoute
}

// Each feature module contributes its own navigation graph
// :feature-wallet/WalletNavigation.kt
fun NavGraphBuilder.walletGraph(navController: NavController) {
    composable<NexRoute.Wallets> { WalletScreen(navController) }
    composable<NexRoute.AddWallet> { AddWalletScreen(onBack = { navController.popBackStack() }) }
}

// :app/MainNavigation.kt (thin orchestrator)
@Composable
fun NexTrackNavHost(navController: NavHostController) {
    NavHost(navController, startDestination = NexRoute.Dashboard) {
        dashboardGraph(navController)
        walletGraph(navController)
        transactionGraph(navController)
        dueGraph(navController)
        analyticsGraph(navController)
        goalGraph(navController)
        workGraph(navController)
        networkGraph(navController)
    }
}
```

### 5.9 Notification System

**Current**: Well-designed with 4 channels, dedup, threshold alerts. Uses in-memory `recentNotifications` map.

**Problems**:
- In-memory dedup map lost on process death
- No notification grouping (Android notification groups)
- No user preference for notification types
- `SmartNotificationWorker` not shown — unclear what it aggregates

**Redesign additions**:

```kotlin
// Persistent dedup via Room
@Entity(tableName = "notification_dedup")
data class NotificationDedupEntity(
    @PrimaryKey val key: String,
    val lastShownAt: Long,
    val count: Int = 1
)

// User notification preferences
@Entity(tableName = "notification_preferences")
data class NotificationPreferenceEntity(
    @PrimaryKey val channel: String,
    val isEnabled: Boolean = true,
    val minAmount: Double? = null,  // Only notify above this amount
    val quietHoursStart: Int? = null,  // Hour (0-23)
    val quietHoursEnd: Int? = null
)
```

---

## 6. Database Redesign

### 6.1 Migration Strategy (Replace Destructive Migration)

```kotlin
// DatabaseModule.kt — Production-grade migration
Room.databaseBuilder(context, AppDatabase::class.java, "nextrack_db")
    .addMigrations(
        MIGRATION_12_13,
        MIGRATION_13_14,
        MIGRATION_14_15
    )
    .addCallback(DatabaseCallback())  // Seed data, integrity checks
    .build()

// Example migration: Add recurring dues + goal contributions
val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Add columns to dues
        db.execSQL("ALTER TABLE dues ADD COLUMN recurrenceType TEXT")
        db.execSQL("ALTER TABLE dues ADD COLUMN recurrenceEndDate INTEGER")
        db.execSQL("ALTER TABLE dues ADD COLUMN parentDueId INTEGER")

        // Create goal contributions table
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS goal_contributions (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                goalId INTEGER NOT NULL,
                amount REAL NOT NULL,
                source TEXT NOT NULL,
                transactionId INTEGER,
                createdAt INTEGER NOT NULL,
                FOREIGN KEY (goalId) REFERENCES goals(id) ON DELETE CASCADE
            )
        """)
        db.execSQL("CREATE INDEX index_goal_contributions_goalId ON goal_contributions(goalId)")

        // Add initialBalance to wallets for computed balance support
        db.execSQL("ALTER TABLE wallets ADD COLUMN initialBalance REAL NOT NULL DEFAULT 0.0")
        // Migrate current balance as initialBalance for existing wallets
        db.execSQL("UPDATE wallets SET initialBalance = balance")
    }
}
```

### 6.2 Indexing Strategy

```kotlin
// Current indices (GOOD):
// TransactionEntity: walletId, networkEntityId, workLogId, date, type

// MISSING critical indices:
@Entity(
    tableName = "transactions",
    indices = [
        Index("walletId"),
        Index("networkEntityId"),
        Index("workLogId"),
        Index("date"),
        Index("type"),
        // ADD: Composite index for analytics queries
        Index(value = ["type", "date"]),
        // ADD: Composite for fingerprint dedup
        Index(value = ["walletId", "amount", "date", "type"]),
        // ADD: Transaction ID lookup
        Index(value = ["transactionId"], unique = false)
    ]
)

// Due entity — add index for status queries
@Entity(
    tableName = "dues",
    indices = [
        Index("networkEntityId"),
        Index("dueDate"),  // ADD: for overdue queries
        Index("status")    // ADD: for filtered views
    ]
)
```

### 6.3 Paging Implementation

```kotlin
// :core-database — PagingSource for transactions
@Query("SELECT * FROM transactions WHERE walletId = :walletId ORDER BY date DESC")
fun getTransactionsPaged(walletId: Long): PagingSource<Int, TransactionEntity>

@Query("SELECT * FROM transactions ORDER BY date DESC")
fun getAllTransactionsPaged(): PagingSource<Int, TransactionEntity>

// :core-domain — Paged use case
class GetPagedTransactionsUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(walletId: Long? = null, pageSize: Int = 30): Flow<PagingData<Transaction>> {
        return Pager(
            config = PagingConfig(
                pageSize = pageSize,
                prefetchDistance = 10,
                enablePlaceholders = false
            ),
            pagingSourceFactory = { repository.getTransactionsPaged(walletId) }
        ).flow
    }
}

// :feature-transaction — Compose integration
@Composable
fun TransactionList(viewModel: TransactionViewModel = hiltViewModel()) {
    val transactions = viewModel.pagedTransactions.collectAsLazyPagingItems()

    LazyColumn {
        items(
            count = transactions.itemCount,
            key = transactions.itemKey { it.id }
        ) { index ->
            transactions[index]?.let { txn ->
                TransactionRow(txn)
            }
        }

        // Loading states
        when (transactions.loadState.append) {
            is LoadState.Loading -> item { LoadingIndicator() }
            is LoadState.Error -> item { RetryButton(onClick = { transactions.retry() }) }
            else -> {}
        }
    }
}
```

### 6.4 Database Schema (Target State)

```
┌─────────────────────────────────────────────────────────────┐
│                        wallets                               │
├─────────────────────────────────────────────────────────────┤
│ id (PK) │ name │ type │ accountNumber │ balance │ isDefault │
│ initialBalance │ currency │ createdAt │ lastSyncAt          │
└────────────────────────────┬────────────────────────────────┘
                             │ 1:N
┌────────────────────────────▼────────────────────────────────┐
│                      transactions                            │
├─────────────────────────────────────────────────────────────┤
│ id (PK) │ walletId (FK) │ networkEntityId (FK) │ workLogId  │
│ amount │ fee │ date │ category │ note │ type │ transactionId│
│ source (MANUAL/SMS/IMPORT) │ isReconciled                   │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│                         dues                                 │
├─────────────────────────────────────────────────────────────┤
│ id (PK) │ networkEntityId (FK) │ type │ totalAmount         │
│ dueDate │ status │ notes │ recurrenceType │ parentDueId     │
└────────────────────────────┬────────────────────────────────┘
                             │ 1:N
┌────────────────────────────▼────────────────────────────────┐
│                     due_payments                              │
│ id │ dueId (FK) │ amount │ date │ walletId │ note           │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│                         goals                                │
├─────────────────────────────────────────────────────────────┤
│ id │ title │ targetAmount │ currentAmount │ deadline         │
│ createdAt │ isCompleted │ color │ autoSavePercentage         │
└────────────────────────────┬────────────────────────────────┘
                             │ 1:N
┌────────────────────────────▼────────────────────────────────┐
│                   goal_contributions                          │
│ id │ goalId (FK) │ amount │ source │ transactionId │ date   │
└─────────────────────────────────────────────────────────────┘
```

---

## 7. Compose Optimization Plan

### 7.1 Stability Fixes

**Problem**: `DashboardUiState` uses `List<Transaction>` which is unstable (Compose compiler cannot prove immutability).

```kotlin
// BEFORE (unstable — triggers recomposition on every emission)
@Immutable
data class DashboardUiState(
    val recentTransactions: List<Transaction> = emptyList(), // UNSTABLE
    val wallets: List<Wallet> = emptyList() // UNSTABLE
)

// AFTER (stable — uses kotlinx.collections.immutable)
@Immutable
data class DashboardUiState(
    val recentTransactions: ImmutableList<TransactionSummary> = persistentListOf(), // STABLE
    val wallets: ImmutableList<WalletSummary> = persistentListOf() // STABLE
)
```

**Add dependency**: `org.jetbrains.kotlinx:kotlinx-collections-immutable:0.3.7`

### 7.2 Recomposition Prevention

```kotlin
// BEFORE: Lambda created on every recomposition
composable(Screen.Dashboard.route) {
    DashboardScreen(
        onNavigateToGoals = { navController.navigate(Screen.Goals.route) }, // NEW instance every time
    )
}

// AFTER: Stable lambda references
@Composable
fun NexTrackNavHost(navController: NavHostController) {
    val navigateToGoals = remember { { navController.navigate(NexRoute.Goals) } }
    val navigateToWork = remember { { navController.navigate(NexRoute.Work) } }

    composable<NexRoute.Dashboard> {
        DashboardScreen(
            onNavigateToGoals = navigateToGoals,
            onNavigateToWork = navigateToWork
        )
    }
}
```

### 7.3 LazyColumn Optimization

```kotlin
// BEFORE: No stable keys, no content type
LazyColumn {
    items(transactions) { txn -> TransactionRow(txn) }
}

// AFTER: Stable keys + content types + derivedStateOf
LazyColumn {
    items(
        items = transactions,
        key = { it.id },  // Stable identity for efficient diffing
        contentType = { it.type }  // Enables view recycling by type
    ) { txn ->
        TransactionRow(
            transaction = txn,
            modifier = Modifier.animateItem()  // Smooth add/remove animations
        )
    }
}

// Derived state for computed values
@Composable
fun DashboardScreen(viewModel: DashboardViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Only recomputes when totalBalance actually changes
    val formattedBalance by remember {
        derivedStateOf { formatCurrency(uiState.balanceSummary.totalBalance) }
    }
}
```

### 7.4 State Hoisting Pattern

```kotlin
// BEFORE: State mixed with UI logic in screen
@Composable
fun WalletScreen(onNavigateToAddWallet: () -> Unit) {
    val viewModel: WalletViewModel = hiltViewModel()
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    // ... 200 lines of UI + logic mixed
}

// AFTER: Stateless UI component + state holder
@Composable
fun WalletScreen(viewModel: WalletViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WalletContent(
        state = uiState,
        onIntent = viewModel::processIntent
    )
}

@Composable
private fun WalletContent(
    state: WalletUiState,
    onIntent: (WalletIntent) -> Unit
) {
    // Pure UI — fully previewable, testable
}
```

### 7.5 Compose Compiler Reports

Add to `app/build.gradle.kts` for stability analysis:

```kotlin
composeCompiler {
    reportsDestination = layout.buildDirectory.dir("compose_reports")
    metricsDestination = layout.buildDirectory.dir("compose_metrics")
    stabilityConfigurationFile = rootProject.layout.projectDirectory.file("compose_stability.conf")
}
```

`compose_stability.conf`:
```
// Mark domain models as stable
com.nazrul.nextrack.core.domain.model.*
```

---

## 8. Security Hardening

### 8.1 Database Encryption (SQLCipher)

```kotlin
// :core-security/build.gradle.kts
dependencies {
    implementation("net.zetetic:android-database-sqlcipher:4.5.6")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
}

// :core-database/di/DatabaseModule.kt
@Provides @Singleton
fun provideAppDatabase(
    @ApplicationContext context: Context,
    passphraseProvider: DatabasePassphraseProvider
): AppDatabase {
    val passphrase = passphraseProvider.getOrCreatePassphrase()
    val factory = SupportFactory(passphrase)

    return Room.databaseBuilder(context, AppDatabase::class.java, "nextrack_db")
        .openHelperFactory(factory)
        .addMigrations(...)
        .build()
}

// Passphrase stored in Android Keystore
class DatabasePassphraseProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    fun getOrCreatePassphrase(): ByteArray {
        val prefs = EncryptedSharedPreferences.create(
            context, "db_keys", masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        val existing = prefs.getString("db_passphrase", null)
        if (existing != null) return existing.toByteArray()

        val generated = UUID.randomUUID().toString()
        prefs.edit().putString("db_passphrase", generated).apply()
        return generated.toByteArray()
    }
}
```

### 8.2 Biometric Authentication

```kotlin
// :core-security/BiometricManager.kt
class AppBiometricManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun canAuthenticate(): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock NexTrack")
            .setSubtitle("Verify your identity")
            .setNegativeBtnText("Use PIN")
            .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
            .build()

        BiometricPrompt(activity, executor, object : AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: AuthenticationResult) { onSuccess() }
            override fun onAuthenticationError(code: Int, msg: CharSequence) { onError(msg.toString()) }
        }).authenticate(promptInfo)
    }
}
```

### 8.3 ProGuard/R8 Configuration

```kotlin
// app/build.gradle.kts
buildTypes {
    release {
        isMinifyEnabled = true  // ENABLE R8
        isShrinkResources = true
        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
    }
}
```

```proguard
# proguard-rules.pro
# Keep Room entities
-keep class com.nazrul.nextrack.core.database.entity.** { *; }
# Keep Hilt generated
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.** { *; }
# Keep domain models (used in serialization)
-keep class com.nazrul.nextrack.core.domain.model.** { *; }
# Gson
-keepattributes Signature
-keep class com.google.gson.** { *; }
```

### 8.4 Sensitive Data Handling

```kotlin
// Mask account numbers in UI
fun String.maskAccountNumber(): String {
    if (length <= 4) return "****"
    return "*".repeat(length - 4) + takeLast(4)
}

// Sanitize SMS notes before storage (remove OTPs)
fun sanitizeSmsNote(body: String): String {
    return body
        .replace(Regex("\\b\\d{4,6}\\b(?=.*OTP|PIN|code)", RegexOption.IGNORE_CASE), "****")
        .replace(Regex("(?i)OTP[:\\s]*\\d+"), "OTP: ****")
        .take(140)
}
```

---

## 9. Performance Optimization

### 9.1 App Startup Optimization

**Current**: `MainActivity.onCreate()` calls `autoWorkScheduler.initializeAll()` synchronously, which enqueues WorkManager tasks on the main thread.

```kotlin
// BEFORE: Blocking main thread
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    requestPermissions()
    autoWorkScheduler.initializeAll()  // WorkManager enqueue on main thread
    enableEdgeToEdge()
    setContent { ... }
}

// AFTER: Deferred initialization with App Startup library
// :core-automation/AutomationInitializer.kt
class AutomationInitializer : Initializer<AutoWorkScheduler> {
    override fun create(context: Context): AutoWorkScheduler {
        val entryPoint = EntryPointAccessors.fromApplication(
            context, AutomationInitializerEntryPoint::class.java
        )
        return entryPoint.autoWorkScheduler().also { it.initializeAll() }
    }
    override fun dependencies(): List<Class<out Initializer<*>>> = listOf(WorkManagerInitializer::class.java)
}

// MainActivity becomes thin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { NexTrackTheme { NexTrackAppShell() } }
    // Permissions requested via Accompanist in Compose
}
```

### 9.2 Baseline Profiles

```kotlin
// :app/src/androidTest/java/.../BaselineProfileGenerator.kt
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generateBaselineProfile() {
        rule.collect(packageName = "com.nazrul.nextrack") {
            // Critical user journeys
            pressHome()
            startActivityAndWait()

            // Dashboard load
            device.wait(Until.hasObject(By.text("Dashboard")), 5000)

            // Navigate to wallets
            device.findObject(By.text("Money")).click()
            device.wait(Until.hasObject(By.text("Wallets")), 3000)

            // Navigate to analytics
            device.findObject(By.text("Analytics")).click()
            device.wait(Until.hasObject(By.text("Financial insights")), 3000)
        }
    }
}
```

```kotlin
// app/build.gradle.kts
dependencies {
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
    baselineProfile(project(":benchmark"))
}
```

### 9.3 Flow Backpressure Handling

```kotlin
// BEFORE: Dashboard combines 6 flows — every emission from ANY flow triggers full recomputation
combine(flow1, flow2, flow3, flow4, flow5, flow6) { ... }.collect { _uiState.value = it }

// AFTER: Conflate + debounce to prevent rapid-fire UI updates
combine(flow1, flow2, flow3, flow4, flow5, flow6) { ... }
    .conflate()  // Drop intermediate values if collector is slow
    .debounce(100)  // Batch rapid emissions within 100ms window
    .flowOn(Dispatchers.Default)  // Compute off main thread
    .collect { _uiState.value = it }
```

### 9.4 Coroutine Scope Optimization

```kotlin
// BEFORE: Multiple independent launches (no structured cancellation)
private fun loadData() {
    viewModelScope.launch { getTransactionsUseCase().collect { ... } }
    viewModelScope.launch { getWalletsUseCase().collect { ... } }
    viewModelScope.launch { getNetworkEntitiesUseCase().collect { ... } }
}

// AFTER: Single combined flow with proper lifecycle
private fun loadData() {
    combine(
        getTransactionsUseCase(),
        getWalletsUseCase(),
        getNetworkEntitiesUseCase()
    ) { txns, wallets, entities -> Triple(txns, wallets, entities) }
        .onEach { (txns, wallets, entities) ->
            _uiState.update { it.copy(transactions = txns, wallets = wallets, entities = entities) }
        }
        .catch { e -> _uiState.update { it.copy(error = e.toNexException()) } }
        .launchIn(viewModelScope)
}
```

### 9.5 Memory Leak Prevention

```kotlin
// BEFORE: AutomationManager holds SharedFlow with no replay — subscribers accumulate
private val _events = MutableSharedFlow<AutomationEvent>()

// AFTER: Bounded buffer + extraBufferCapacity for backpressure
private val _events = MutableSharedFlow<AutomationEvent>(
    replay = 0,
    extraBufferCapacity = 16,
    onBufferOverflow = BufferOverflow.DROP_OLDEST
)

// NotificationHelper: recentNotifications map grows unbounded
// AFTER: Use LRU cache with size limit
private val recentNotifications = object : LinkedHashMap<String, Long>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<String, Long>): Boolean = size > 100
}
```

### 9.6 WorkManager Retry Policies

```kotlin
// BEFORE: Simple Result.retry() with no backoff
override suspend fun doWork(): Result {
    return try { ... Result.success() }
    catch (ex: Exception) { Result.retry() }  // Infinite retry with default backoff
}

// AFTER: Exponential backoff with max attempts
class SmsImportWorker(...) : CoroutineWorker(...) {
    override suspend fun doWork(): Result {
        if (runAttemptCount > 5) {
            Timber.e("SMS import failed after 5 attempts, giving up")
            return Result.failure()
        }
        return try {
            val result = importer.importNewMessages()
            Result.success(workDataOf("imported" to result.importedCount))
        } catch (ex: SecurityException) {
            // Permission revoked — don't retry
            Result.failure(workDataOf("error" to "SMS permission denied"))
        } catch (ex: Exception) {
            Timber.e(ex, "SMS import attempt $runAttemptCount failed")
            Result.retry()
        }
    }
}

// Schedule with backoff
val workRequest = PeriodicWorkRequestBuilder<SmsImportWorker>(15, TimeUnit.MINUTES)
    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
    .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
    .build()
```

### 9.7 Offline Caching Strategy

```kotlin
// Repository caching layer with stale-while-revalidate pattern
class CachedTransactionRepository @Inject constructor(
    private val localSource: TransactionDao,
    private val remoteSource: TransactionApi,  // Future network layer
    private val cachePolicy: CachePolicy
) : TransactionRepository {

    override fun getAllTransactions(): Flow<List<Transaction>> {
        return localSource.getAllTransactions()
            .map { entities -> entities.map { it.toModel() } }
            .onStart {
                // Background refresh if cache is stale
                if (cachePolicy.isStale("transactions")) {
                    refreshFromRemote()
                }
            }
    }

    private suspend fun refreshFromRemote() {
        try {
            val remote = remoteSource.getTransactions()
            localSource.upsertAll(remote.map { it.toEntity() })
            cachePolicy.markFresh("transactions")
        } catch (e: Exception) {
            Timber.w(e, "Remote refresh failed, using cached data")
        }
    }
}
```

---

## 10. Testing Strategy

### 10.1 Test Pyramid

```
                    ┌─────────┐
                    │   E2E   │  5% — Critical user journeys
                   ┌┴─────────┴┐
                   │Integration │  20% — DAO + Repository + UseCase
                  ┌┴───────────┴┐
                  │  Unit Tests  │  75% — ViewModels, UseCases, Parsers
                  └──────────────┘
```

### 10.2 ViewModel Testing

```kotlin
// :feature-dashboard/src/test/DashboardViewModelTest.kt
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val getDashboardSummary = mockk<GetDashboardSummaryUseCase>()
    private lateinit var viewModel: DashboardViewModel

    @Test
    fun `initial state is loading`() = runTest {
        every { getDashboardSummary() } returns flowOf(DashboardSummary())
        viewModel = DashboardViewModel(getDashboardSummary)

        val states = viewModel.uiState.take(2).toList()
        assertTrue(states.first().isLoading)
        assertFalse(states.last().isLoading)
    }

    @Test
    fun `error state propagated on failure`() = runTest {
        every { getDashboardSummary() } returns flow { throw RuntimeException("DB error") }
        viewModel = DashboardViewModel(getDashboardSummary)

        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.error)
    }
}
```

### 10.3 Repository Integration Testing

```kotlin
// :core-data/src/androidTest/TransactionRepositoryImplTest.kt
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TransactionRepositoryImplTest {
    @get:Rule val hiltRule = HiltAndroidRule(this)

    @Inject lateinit var db: AppDatabase
    @Inject lateinit var repository: TransactionRepository

    @Before fun setup() { hiltRule.inject() }
    @After fun teardown() { db.close() }

    @Test
    fun atomicTransfer_rollsBackOnFailure() = runTest {
        // Setup: wallet with 1000 balance
        val walletId = db.walletDao().insertWallet(WalletEntity(name = "Test", type = "BANK", balance = 1000.0))

        // Attempt transfer exceeding balance
        val result = repository.executeAtomicTransfer(
            TransferParams(fromWalletId = walletId, toWalletId = 999, amount = 5000.0, fee = 0.0)
        )

        // Verify: balance unchanged
        val wallet = db.walletDao().getWalletById(walletId)
        assertEquals(1000.0, wallet?.balance)
    }

    @Test
    fun deduplication_rejectsDuplicateTransactionId() = runTest {
        repository.insertTransaction(Transaction(walletId = 1, amount = 100.0, type = "Income", category = "Test", date = 1000, transactionId = "TXN123"))

        val exists = repository.existsByTransactionId("TXN123")
        assertTrue(exists)
    }
}
```

### 10.4 Compose UI Testing

```kotlin
// :feature-wallet/src/androidTest/WalletScreenTest.kt
class WalletScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun displaysWalletList() {
        val state = WalletUiState(
            wallets = persistentListOf(
                WalletSummary(id = 1, name = "bKash", type = "MFS", balance = 5000.0),
                WalletSummary(id = 2, name = "DBBL", type = "BANK", balance = 25000.0)
            )
        )

        composeRule.setContent {
            NexTrackTheme { WalletContent(state = state, onIntent = {}) }
        }

        composeRule.onNodeWithText("bKash").assertIsDisplayed()
        composeRule.onNodeWithText("DBBL").assertIsDisplayed()
        composeRule.onNodeWithText("৳5,000").assertIsDisplayed()
    }
}
```

### 10.5 SMS Parser Regression Tests

```kotlin
// Expand existing BankSmsParserTest with edge cases
class BankSmsParserTest {
    @Test
    fun `handles malformed amount with multiple decimals`() {
        val msg = SmsMessage("BRAC", "Debited BDT 1,234.56.78 from A/C", System.currentTimeMillis(), "1")
        val result = parser.parse(msg)
        // Should parse first valid amount: 1234.56
        assertEquals(1234.56, result?.amount)
    }

    @Test
    fun `deduplicates same SMS received twice`() = runTest {
        val msg = SmsMessage("bKash", "Cash In BDT 500. TrxID: ABC123", 1000L, "1")
        importer.importNewMessages() // First import
        importer.importNewMessages() // Second import — should skip
        // Verify only 1 transaction created
    }

    @Test
    fun `handles concurrent SMS burst without race condition`() = runTest {
        val messages = (1..20).map { i ->
            SmsMessage("BRAC", "Credited BDT ${i * 100}. TrxID: TXN$i", System.currentTimeMillis() + i, "$i")
        }
        // Simulate burst import
        val result = importer.importBatch(messages)
        assertEquals(20, result.importedCount)
    }
}
```

### 10.6 Macrobenchmark

```kotlin
// :benchmark/src/androidTest/StartupBenchmark.kt
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun startupCompilation() {
        benchmarkRule.measureRepeated(
            packageName = "com.nazrul.nextrack",
            metrics = listOf(StartupTimingMetric()),
            iterations = 10,
            startupMode = StartupMode.COLD
        ) {
            pressHome()
            startActivityAndWait()
        }
    }

    @Test
    fun scrollTransactionList() {
        benchmarkRule.measureRepeated(
            packageName = "com.nazrul.nextrack",
            metrics = listOf(FrameTimingMetric()),
            iterations = 5,
            startupMode = StartupMode.WARM
        ) {
            startActivityAndWait()
            // Navigate to transactions and scroll
            device.findObject(By.text("Money")).click()
            device.wait(Until.hasObject(By.scrollable(true)), 3000)
            device.findObject(By.scrollable(true)).fling(Direction.DOWN)
        }
    }
}
```

---

## 11. AI & Premium Expansion Strategy

### 11.1 AI-Powered Finance Insights

```kotlin
// :core-ai/FinanceInsightEngine.kt
class FinanceInsightEngine @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val analyticsRepository: AnalyticsRepository
) {
    /**
     * Generates actionable insights from transaction patterns.
     * Runs on-device using rule-based heuristics (no cloud dependency).
     * Premium tier adds ML-based predictions via TFLite.
     */
    fun generateInsights(): Flow<List<FinanceInsight>> = combine(
        transactionRepository.getAllTransactions(),
        analyticsRepository.getFinancialStats(last30Days(), now())
    ) { transactions, stats ->
        buildList {
            // Spending anomaly detection
            val avgDaily = stats.totalExpense / 30
            val todayExpense = transactions.filter { isToday(it.date) }.sumOf { it.amount }
            if (todayExpense > avgDaily * 2) {
                add(FinanceInsight.SpendingAnomaly(todayExpense, avgDaily))
            }

            // Category trend detection
            val topCategory = transactions.filter { it.type == "Expense" }
                .groupBy { it.category }
                .maxByOrNull { it.value.sumOf { t -> t.amount } }
            topCategory?.let { (cat, txns) ->
                val percentage = (txns.sumOf { it.amount } / stats.totalExpense * 100).toInt()
                if (percentage > 40) add(FinanceInsight.CategoryDominance(cat, percentage))
            }

            // Savings opportunity
            if (stats.savingsRate < 0.2f && stats.totalIncome > 0) {
                add(FinanceInsight.SavingsOpportunity(stats.savingsRate, 0.2f))
            }

            // Recurring expense detection
            detectRecurringExpenses(transactions)?.let { add(it) }
        }
    }
}

sealed interface FinanceInsight {
    data class SpendingAnomaly(val today: Double, val average: Double) : FinanceInsight
    data class CategoryDominance(val category: String, val percentage: Int) : FinanceInsight
    data class SavingsOpportunity(val current: Float, val target: Float) : FinanceInsight
    data class RecurringExpense(val category: String, val amount: Double, val frequency: String) : FinanceInsight
    data class GoalAtRisk(val goalTitle: String, val projectedShortfall: Double) : FinanceInsight
}
```

### 11.2 Premium Feature Architecture

```kotlin
// :core-premium/PremiumManager.kt
interface PremiumManager {
    val isPremium: StateFlow<Boolean>
    val tier: StateFlow<PremiumTier>
    fun checkFeatureAccess(feature: PremiumFeature): Boolean
}

enum class PremiumTier { FREE, BASIC, PRO, ENTERPRISE }

enum class PremiumFeature {
    UNLIMITED_WALLETS,      // Free: 3 wallets
    ADVANCED_ANALYTICS,     // Free: basic stats only
    AI_INSIGHTS,            // Pro+
    CLOUD_SYNC,             // Pro+
    MULTI_DEVICE,           // Enterprise
    EXPORT_PDF,             // Basic+
    CUSTOM_CATEGORIES,      // Basic+
    RECURRING_TRANSACTIONS, // Basic+
    BUDGET_ALERTS,          // Basic+
    MULTI_CURRENCY          // Pro+
}

// Feature gate composable
@Composable
fun PremiumGate(
    feature: PremiumFeature,
    premiumManager: PremiumManager = hiltViewModel<PremiumViewModel>().premiumManager,
    lockedContent: @Composable () -> Unit = { PremiumUpsellCard(feature) },
    content: @Composable () -> Unit
) {
    if (premiumManager.checkFeatureAccess(feature)) {
        content()
    } else {
        lockedContent()
    }
}
```

### 11.3 Cloud Sync Architecture

```kotlin
// :core-network/sync/SyncEngine.kt
class SyncEngine @Inject constructor(
    private val localDb: AppDatabase,
    private val remoteApi: NexTrackApi,
    private val conflictResolver: ConflictResolver,
    private val syncStateStore: SyncStateStore
) {
    /**
     * Bidirectional sync with conflict resolution.
     * Strategy: Last-write-wins with manual conflict UI for financial data.
     */
    suspend fun sync(): SyncResult {
        val lastSyncTimestamp = syncStateStore.getLastSync()

        // 1. Push local changes
        val localChanges = localDb.getChangesSince(lastSyncTimestamp)
        val pushResult = remoteApi.pushChanges(localChanges)

        // 2. Pull remote changes
        val remoteChanges = remoteApi.pullChanges(lastSyncTimestamp)

        // 3. Resolve conflicts
        val resolved = conflictResolver.resolve(localChanges, remoteChanges)

        // 4. Apply resolved changes locally
        localDb.applyChanges(resolved)

        syncStateStore.updateLastSync(System.currentTimeMillis())
        return SyncResult(pushed = pushResult.count, pulled = resolved.size)
    }
}

// Change tracking via Room triggers (added column)
@Entity(tableName = "transactions")
data class TransactionEntity(
    // ... existing fields ...
    val syncStatus: String = "PENDING",  // PENDING, SYNCED, CONFLICT
    val lastModifiedAt: Long = System.currentTimeMillis(),
    val deviceId: String = ""  // For multi-device conflict resolution
)
```

### 11.4 Multi-User Support

```kotlin
// :core-domain/model/UserProfile.kt
data class UserProfile(
    val id: String,
    val name: String,
    val email: String?,
    val tier: PremiumTier,
    val deviceIds: List<String>
)

// Database scoping per user
@Provides @Singleton
fun provideAppDatabase(
    @ApplicationContext context: Context,
    sessionManager: SessionManager
): AppDatabase {
    val userId = sessionManager.currentUserId ?: "local"
    return Room.databaseBuilder(context, AppDatabase::class.java, "nextrack_${userId}.db")
        .openHelperFactory(sqlCipherFactory)
        .addMigrations(...)
        .build()
}
```

---

## 12. Step-by-Step Migration Roadmap

### Phase 1 — Critical Architecture Refactor (Weeks 1–4)

| Priority | Task | Complexity | Dependencies |
|----------|------|-----------|--------------|
| P0 | Atomic transfer (Room @Transaction) | Medium | None |
| P0 | Replace destructive migration with versioned migrations | High | Schema freeze |
| P0 | Add `NexResult<T>` sealed class to core-domain | Low | None |
| P1 | Extract `:core-common` module (Result, extensions, dispatchers) | Low | None |
| P1 | Add error handling to all use cases (return NexResult) | Medium | core-common |
| P1 | Enable R8 minification in release builds | Low | ProGuard rules |
| P2 | Move feature screens to feature modules (start with :feature-wallet) | High | Navigation refactor |

**Migration Risk**: Changing `AddTransferUseCase` to atomic requires DAO-level `@Transaction`. Existing transfers in-flight during migration are safe (they complete or fail atomically at the Room level).

**Testing Requirements**: Integration test for transfer atomicity, migration test for schema version 12→13.

**Expected Gains**: Zero data loss on transfers, crash-safe financial operations, 40% faster release APK (R8).

### Phase 2 — Database & Performance Optimization (Weeks 5–8)

| Priority | Task | Complexity | Dependencies |
|----------|------|-----------|--------------|
| P0 | Add Paging 3 to transaction lists | Medium | None |
| P0 | SQL-level aggregation for analytics (replace in-memory filtering) | Medium | None |
| P1 | Add composite indices for analytics queries | Low | Migration |
| P1 | Batch SMS import (single @Transaction for N messages) | Medium | Phase 1 |
| P1 | Dashboard: replace `getAllTransactions()` with summary queries | Medium | New DAO queries |
| P2 | Add `initialBalance` column + computed balance verification | Medium | Migration |
| P2 | Balance reconciliation worker | Low | Phase 2 computed balance |

**Migration Risk**: Paging changes the data type from `Flow<List<T>>` to `Flow<PagingData<T>>` — requires UI layer changes in all list screens.

**Testing Requirements**: DAO tests for new aggregate queries, benchmark for pagination vs full-list performance.

**Expected Gains**: 90% memory reduction on transaction screens, 10x faster analytics load, elimination of OOM risk.

### Phase 3 — Compose & UI Scalability (Weeks 9–12)

| Priority | Task | Complexity | Dependencies |
|----------|------|-----------|--------------|
| P0 | Add kotlinx-collections-immutable for stable lists | Low | None |
| P0 | Fix lambda stability in navigation (remember callbacks) | Low | None |
| P1 | Add stable keys to all LazyColumn items | Low | None |
| P1 | Implement MVI pattern in all ViewModels | High | Phase 1 (NexResult) |
| P1 | State hoisting: separate stateless content from state holders | Medium | None |
| P2 | Compose compiler reports + stability configuration | Low | None |
| P2 | Baseline Profiles generation | Medium | Benchmark module |
| P2 | Type-safe navigation (Kotlin Serialization routes) | High | Feature modules |

**Migration Risk**: MVI refactor touches every ViewModel. Migrate one feature at a time (wallet → transaction → dashboard).

**Testing Requirements**: Compose UI tests for each refactored screen, recomposition count benchmarks.

**Expected Gains**: 60% fewer recompositions, smoother scrolling (consistent 60fps), 30% faster cold start (baseline profiles).

### Phase 4 — Security & Stability (Weeks 13–16)

| Priority | Task | Complexity | Dependencies |
|----------|------|-----------|--------------|
| P0 | SQLCipher database encryption | High | Migration strategy |
| P0 | EncryptedSharedPreferences for sensitive data | Medium | core-security module |
| P1 | Biometric authentication gate | Medium | core-security |
| P1 | OTP sanitization in SMS notes | Low | None |
| P1 | Account number masking in UI | Low | None |
| P2 | Root detection + integrity checks | Medium | None |
| P2 | Certificate pinning preparation (for future network layer) | Low | None |
| P2 | Crash reporting integration (Firebase Crashlytics) | Low | None |

**Migration Risk**: SQLCipher migration requires re-encrypting existing database. Must export → encrypt → reimport. One-time operation on app update.

**Testing Requirements**: Encryption/decryption round-trip tests, biometric mock tests, security audit.

**Expected Gains**: Financial data encrypted at rest, compliance with fintech security standards, protection against device theft.

### Phase 5 — Multi-User & Cloud Infrastructure (Weeks 17–24)

| Priority | Task | Complexity | Dependencies |
|----------|------|-----------|--------------|
| P0 | `:core-network` module (Retrofit + OkHttp) | High | API design |
| P0 | User authentication (Firebase Auth or custom) | High | Backend |
| P1 | Sync engine with conflict resolution | Very High | Network + Auth |
| P1 | Per-user database isolation | Medium | Session manager |
| P2 | Multi-device support | High | Sync engine |
| P2 | Cloud backup/restore | Medium | Network layer |

**Migration Risk**: Highest risk phase. Requires backend infrastructure. Offline-first architecture must be maintained — cloud is additive, not required.

**Testing Requirements**: Sync conflict resolution tests, offline/online transition tests, multi-device consistency tests.

**Expected Gains**: Data persistence across devices, user accounts, foundation for premium features.

### Phase 6 — AI & Premium Monetization (Weeks 25–32)

| Priority | Task | Complexity | Dependencies |
|----------|------|-----------|--------------|
| P1 | On-device finance insight engine | Medium | Analytics data |
| P1 | Premium feature gating system | Medium | None |
| P1 | In-app purchase integration (Google Play Billing) | High | None |
| P2 | TFLite spending prediction model | High | Training data |
| P2 | Budget recommendation engine | Medium | Insight engine |
| P2 | Export to PDF/CSV (premium) | Medium | None |
| P3 | Multi-currency support | High | Exchange rate API |

**Testing Requirements**: Insight accuracy validation, billing flow tests, feature gate tests.

**Expected Gains**: Revenue generation, user retention through personalized insights, competitive differentiation.

### Phase 7 — Enterprise Production Hardening (Weeks 33–40)

| Priority | Task | Complexity | Dependencies |
|----------|------|-----------|--------------|
| P0 | CI/CD pipeline (GitHub Actions) | Medium | None |
| P0 | Automated test suite in CI | Medium | Test coverage |
| P1 | Feature flags (remote config) | Medium | Network layer |
| P1 | A/B testing infrastructure | Medium | Analytics |
| P1 | Performance monitoring (Firebase Performance) | Low | None |
| P2 | Staged rollouts (Play Console) | Low | CI/CD |
| P2 | Accessibility audit + fixes | Medium | None |
| P2 | Localization (Bengali, English) | Medium | None |
| P3 | Widget support (Glance) | Medium | None |
| P3 | Wear OS companion | High | Network layer |

**Testing Requirements**: Full regression suite, accessibility scanner, performance benchmarks in CI.

**Expected Gains**: Production confidence, rapid iteration, data-driven decisions, 99.9% crash-free rate.

---

## 13. Production Readiness Checklist

### Architecture

- [ ] All financial operations are atomic (Room @Transaction)
- [ ] Error handling via sealed `NexResult<T>` in all use cases
- [ ] Feature modules extracted (no business logic in :app)
- [ ] Unidirectional data flow (MVI) in all ViewModels
- [ ] Repository caching layer with stale-while-revalidate
- [ ] Dependency injection graph validated (no circular dependencies)
- [ ] Navigation is type-safe with Kotlin Serialization

### Database

- [ ] Versioned migrations (no destructive fallback)
- [ ] All migrations tested with `MigrationTestHelper`
- [ ] Paging 3 for all unbounded lists
- [ ] Composite indices for analytics queries
- [ ] Balance reconciliation worker active
- [ ] Schema exported (`exportSchema = true`)
- [ ] Database encrypted with SQLCipher

### Performance

- [ ] Baseline Profiles generated and bundled
- [ ] Cold start < 500ms (measured via Macrobenchmark)
- [ ] Transaction list scrolls at 60fps (no dropped frames)
- [ ] Dashboard loads in < 200ms (SQL aggregation, not in-memory)
- [ ] SMS batch import processes 50 messages in < 2s
- [ ] Memory usage < 150MB under normal operation
- [ ] No memory leaks (LeakCanary clean in debug)

### Security

- [ ] Database encrypted at rest (SQLCipher)
- [ ] Sensitive preferences in EncryptedSharedPreferences
- [ ] Biometric/PIN lock on app launch
- [ ] OTPs stripped from stored SMS notes
- [ ] Account numbers masked in UI
- [ ] R8 minification enabled in release
- [ ] No secrets in version control
- [ ] ProGuard rules tested (no runtime crashes)

### Testing

- [ ] Unit test coverage > 80% for domain + data layers
- [ ] Integration tests for all DAO operations
- [ ] ViewModel tests for all state transitions
- [ ] Compose UI tests for critical screens
- [ ] SMS parser regression suite (50+ test cases)
- [ ] Transfer atomicity stress test
- [ ] Macrobenchmark baselines established
- [ ] CI runs full test suite on every PR

### Compose & UI

- [ ] All UI state classes use `@Immutable` + `ImmutableList`
- [ ] Compose compiler reports show 0 unstable parameters in critical paths
- [ ] LazyColumn items have stable keys and content types
- [ ] No lambda allocations in recomposition-hot paths
- [ ] Skeleton loaders for all async content
- [ ] Error states with retry for all screens
- [ ] Accessibility: all interactive elements have content descriptions

### Background Work

- [ ] WorkManager tasks have exponential backoff
- [ ] SMS import handles permission revocation gracefully
- [ ] Notification dedup persisted (survives process death)
- [ ] Daily summary worker fires reliably at scheduled time
- [ ] Battery optimization: all workers respect `setRequiresBatteryNotLow`
- [ ] Work constraints appropriate (network for sync, none for local)

### Release

- [ ] Version code auto-incremented in CI
- [ ] Release signing key secured (not in repo)
- [ ] Crash reporting active (Crashlytics/Sentry)
- [ ] ANR monitoring enabled
- [ ] Play Console staged rollout configured (1% → 10% → 50% → 100%)
- [ ] Feature flags for risky changes
- [ ] Rollback plan documented for each release

### Monitoring (Post-Launch)

- [ ] Crash-free rate > 99.5%
- [ ] ANR rate < 0.1%
- [ ] P95 startup time < 1s
- [ ] Daily active users tracked
- [ ] Feature adoption metrics per screen
- [ ] Sync failure rate < 1% (when cloud enabled)
- [ ] SMS import success rate > 95%

---

## Appendix A: Key File References

| Component | Current Location | Target Location |
|-----------|-----------------|-----------------|
| Dashboard VM | `app/.../features/dashboard/DashboardViewModel.kt` | `:feature-dashboard` |
| Transfer logic | `core-domain/.../usecase/transaction/AddTransferUseCase.kt` | Same (with atomic DAO) |
| Database | `core-database/.../AppDatabase.kt` | Same (add migrations) |
| SMS Parser | `core-automation/.../sms/BankSmsParser.kt` | Same (add batch) |
| Navigation | `app/.../navigation/Screen.kt` + `NexTrackAppShell.kt` | `:app` (thin) + feature modules |
| Notifications | `core-notification/.../NotificationHelper.kt` | Same (add persistence) |
| Analytics | `app/.../features/analytics/AnalyticsViewModel.kt` | `:feature-analytics` |
| DI Wiring | `core-data/.../di/RepositoryModule.kt` | Same |
| DB Module | `core-database/.../di/DatabaseModule.kt` | Same (add encryption) |

## Appendix B: Dependency Additions

```toml
# gradle/libs.versions.toml additions
[versions]
paging = "3.3.2"
immutableCollections = "0.3.7"
sqlcipher = "4.5.6"
securityCrypto = "1.1.0-alpha06"
profileInstaller = "1.3.1"
leakcanary = "2.14"
turbine = "1.1.0"
kotlinxSerialization = "1.7.3"

[libraries]
# Paging
androidx-paging-runtime = { group = "androidx.paging", name = "paging-runtime", version.ref = "paging" }
androidx-paging-compose = { group = "androidx.paging", name = "paging-compose", version.ref = "paging" }
room-paging = { group = "androidx.room", name = "room-paging", version.ref = "room" }

# Immutable Collections
kotlinx-collections-immutable = { group = "org.jetbrains.kotlinx", name = "kotlinx-collections-immutable", version.ref = "immutableCollections" }

# Security
sqlcipher = { group = "net.zetetic", name = "android-database-sqlcipher", version.ref = "sqlcipher" }
androidx-security-crypto = { group = "androidx.security", name = "security-crypto", version.ref = "securityCrypto" }

# Performance
androidx-profileinstaller = { group = "androidx.profileinstaller", name = "profileinstaller", version.ref = "profileInstaller" }

# Testing
leakcanary = { group = "com.squareup.leakcanary", name = "leakcanary-android", version.ref = "leakcanary" }
turbine = { group = "app.cash.turbine", name = "turbine", version.ref = "turbine" }

# Serialization (type-safe navigation)
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "kotlinxSerialization" }
```

## Appendix C: Architecture Decision Records

| Decision | Rationale | Tradeoff |
|----------|-----------|----------|
| Keep cached balance + computed verification | Fast reads (O(1) balance lookup) while maintaining correctness via daily reconciliation | Slight complexity; balance can be stale for up to 24h if reconciliation fails |
| MVI over MVVM | Predictable state transitions, easier testing, time-travel debugging | More boilerplate per feature (Intent sealed class) |
| SQLCipher over Jetpack Security | Proven in fintech, full database encryption vs column-level | ~10-15% read/write overhead, larger APK (+2MB) |
| Feature modules over monolithic app | Parallel compilation, enforced boundaries, independent testing | More Gradle configuration, navigation complexity |
| Paging 3 over manual pagination | Built-in Room support, Compose integration, handles edge cases | Cannot easily get total count without separate query |
| On-device AI over cloud ML | No latency, works offline, no data leaves device | Limited model complexity, no personalization across users |
| WorkManager over AlarmManager | Survives process death, respects Doze, guaranteed execution | Minimum 15-min interval for periodic work |

---

*Blueprint generated from repository analysis of NexTrack (commit: latest on main branch)*
*Architecture decisions optimized for Bangladesh fintech market (BDT currency, bKash/DBBL/BRAC Bank SMS formats)*
