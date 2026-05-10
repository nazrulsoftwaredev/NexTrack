# Analytics Screen - Visual Profit Display

## What Users Will See

### Analytics Overview Section
```
┌─────────────────────────────────────────────────────────────────┐
│  📊 Analytics                                                   │
│  Financial intelligence dashboard                              │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│  Overview Metrics                                               │
├─────────────────────────────────────────────────────────────────┤
│  ✓ Total Income              ৳50,000                (Green)     │
│                                                                 │
│  ✗ Total Expense             ৳15,000                (Red)       │
├─────────────────────────────────────────────────────────────────┤
│  ┌───────────────────────────────────────────────────────────┐ │
│  │  Profit Calculation Formula                               │ │
│  │  ────────────────────────────────────────────────────────  │ │
│  │                                                            │ │
│  │  ৳50,000  −  ৳15,000  =  ৳35,000                         │ │
│  │                                                            │ │
│  │  Net Profit = Income − Expense                            │ │
│  └───────────────────────────────────────────────────────────┘ │
├─────────────────────────────────────────────────────────────────┤
│  Savings Rate                70%                  (Primary)     │
└─────────────────────────────────────────────────────────────────┘
```

## Colors Used in Display

| Element | Symbol | Color | Meaning |
|---------|--------|-------|---------|
| Total Income | ৳ | 🟢 Success (Green) | Money coming in |
| Total Expense | ৳ | 🔴 Error (Red) | Money going out |
| Operator | − | ⚫ Gray | Mathematical operation |
| Equals | = | ⚫ Gray | Result indicator |
| Net Profit | ৳ | 🟢 if positive / 🔴 if negative | Profit/Loss |
| Formula | − | ⚫ Gray | Descriptive label |

## Profit Calculation Examples

### Example 1: Positive Profit (Break-even or Profit)
```
Total Income:  ৳100,000  (Work completed)
Total Expense: ৳40,000   (Costs incurred)
─────────────────────────
Net Profit:    ৳60,000   ✓ (Shown in GREEN)

Savings Rate:  60%       (Profit / Income ratio)
```

### Example 2: Zero Profit (Break-even)
```
Total Income:  ৳50,000

Total Expense: ৳50,000
─────────────────────────
Net Profit:    ৳0        ⚪ (Neutral)

Savings Rate:  0%
```

### Example 3: Negative Profit (Loss)
```
Total Income:  ৳30,000

Total Expense: ৳80,000
─────────────────────────
Net Profit:    ৳-50,000  ✗ (Shown in RED - indicating loss)

Savings Rate:  -166%     (Negative savings)
```

## Data Flow for Profit Display

```
USER INTERACTION
    ↓
[Select Time Range]
  • 7D  (Last 7 days)
  • 30D (Last 30 days)
  • 90D (Last 90 days)
  • 1Y  (Last 1 year)
  • ALL (All time)
    ↓
TIMESTAMP CONVERSION
    ↓
getRangeTimestamps(TimeRange)
    ↓
Returns: Pair<Long, Long>  (start milliseconds, end milliseconds)
    ↓
    Example: TimeRange.MONTH
    • Current: May 10, 2026 (1715000000000 ms)
    • Start:   Apr 10, 2026 (1712408000000 ms)  ← 30 days ago
    • End:     May 10, 2026 (1715000000000 ms)  ← now
    ↓
DATABASE QUERIES EXECUTE IN PARALLEL
    ↓
┌─────────────────────────────────────────────────┐
│ Query 1: getTotalIncome(start, end)             │
│ SQL: SELECT SUM(income) FROM work_logs          │
│      WHERE date BETWEEN start AND end           │
│ Result: 50000.0                                 │
└─────────────────────────────────────────────────┘
                      ↓ (parallel execution)
┌─────────────────────────────────────────────────┐
│ Query 2: getTotalExpense(start, end)            │
│ SQL: SELECT SUM(expense) FROM work_logs         │
│      WHERE date BETWEEN start AND end           │
│ Result: 15000.0                                 │
└─────────────────────────────────────────────────┘
    ↓
COMBINE RESULTS
    ↓
combine(income, expense) { 50000.0, 15000.0 }
    ↓
CALCULATION
    ↓
netProfit = 50000.0 - 15000.0 = 35000.0
savingsRate = 35000.0 / 50000.0 = 0.7 = 70%
    ↓
CREATE FINANCIAL STATS OBJECT
    ↓
FinancialStats(
    totalIncome = 50000.0,
    totalExpense = 15000.0,
    netProfit = 35000.0,
    savingsRate = 0.7f
)
    ↓
UPDATE UI STATE
    ↓
AnalyticsUiState(
    financialStats = FinancialStats(...)
)
    ↓
TRIGGER RECOMPOSITION
    ↓
function ProfitCalculationCard(stats) {
    Row with:
    • ৳50,000 (Green)
    • − (Operator)
    • ৳15,000 (Red)
    • = (Equals)
    • ৳35,000 (Green - if positive)
}
    ↓
SCREEN UPDATE
    ↓
User sees updated profit calculation
```

## Profit Calculation Card Code Logic

```kotlin
@Composable
fun ProfitCalculationCard(stats: FinancialStats) {
    // The formula is displayed as: Income − Expense = Profit
    
    // Display layout:
    Row(horizontalArrangement.SpaceBetween) {
        // Item 1: Total Income (Green)
        Text("৳${stats.totalIncome.toInt()}", color = Success)
        
        // Symbol: Minus
        Text("−", color = Gray)
        
        // Item 2: Total Expense (Red)
        Text("৳${stats.totalExpense.toInt()}", color = Error)
        
        // Symbol: Equals
        Text("=", color = Gray)
        
        // Item 3: Net Profit (Green if positive, Red if negative)
        Text(
            "৳${stats.netProfit.toInt()}",
            color = if (stats.netProfit >= 0) Success else Error
        )
    }
}
```

## Why Profit Shows As 0: Step-by-Step Debug

### Scenario: User sees ৳0 profit

**Step 1: Check Database Content**
```
SQL: SELECT COUNT(*) FROM work_logs
     WHERE date BETWEEN :start AND :end

Result: 0 rows
Reason: No work logs exist in date range
Fix: Add work logs in Calendar/Work screen
```

**Step 2: Check Income/Expense Values**
```
SQL: SELECT SUM(income), SUM(expense) FROM work_logs
     WHERE date BETWEEN :start AND :end

Result: NULL, NULL
Reason: Either no data or all values are 0
Fix: Edit work logs and set income/expense amounts
```

**Step 3: Null-Safe Conversion**
```kotlin
val totalIncome = income ?: 0.0    // NULL becomes 0.0
val totalExpense = expense ?: 0.0  // NULL becomes 0.0

// If both are 0:
netProfit = 0.0 - 0.0 = 0.0  ← Shows as ৳0
```

**Step 4: Calculation Result**
```
0.0 - 0.0 = 0.0
Display: ৳0 (Both income and expense are zero)
```

## Debugging Zero Profit Issue

### Quick Checklist:
- [ ] Do work logs exist? (Check Calendar screen)
- [ ] Are income/expense fields filled? (Edit a work log)
- [ ] Is the date range correct? (Try "ALL" to test)
- [ ] Is work status "COMPLETED"? (Only completed works are counted for expenses)

### Enable Logging (Add to AnalyticsRepositoryImpl)
```kotlin
override fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats> {
    Log.d("Analytics", "Query Period: ${Date(start)} to ${Date(end)}")
    
    return combine(
        workLogDao.getTotalIncome(start, end).also { flow ->
            flow.collect { value ->
                Log.d("Analytics", "Total Income: $value")
            }
        },
        workLogDao.getTotalExpense(start, end).also { flow ->
            flow.collect { value ->
                Log.d("Analytics", "Total Expense: $value")
            }
        }
    ) { income, expense ->
        Log.d("Analytics", "Profit Calculation: $income - $expense = ${(income ?: 0.0) - (expense ?: 0.0)}")
        ...
    }
}
```

### Expected Logcat Output (when data exists):
```
D/Analytics: Query Period: April 10, 2026 to May 10, 2026
D/Analytics: Total Income: 50000.0
D/Analytics: Total Expense: 15000.0
D/Analytics: Profit Calculation: 50000.0 - 15000.0 = 35000.0
```

### Expected Logcat Output (when no data):
```
D/Analytics: Query Period: April 10, 2026 to May 10, 2026
D/Analytics: Total Income: null
D/Analytics: Total Expense: null
D/Analytics: Profit Calculation: 0.0 - 0.0 = 0.0
```

## Summary

✅ **Profit is now displayed visually as: `Income − Expense = Profit`**

✅ **The calculation formula is:**
```
netProfit = totalIncome - totalExpense
```

✅ **Data flows through:**
1. Work Logs in Database
2. Date range filter
3. SUM queries for income/expense
4. combine() operator
5. Calculation in Repository
6. UI component rendering

✅ **If showing 0:**
- Check work logs exist
- Verify income/expense are set
- Confirm date range includes data
- Try "ALL" time range to debug

