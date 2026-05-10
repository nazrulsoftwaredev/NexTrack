# Profit Calculation - Complete Visual Guide

## Side-by-Side Comparison: WITH DATA vs WITHOUT DATA

### Scenario A: WITH WORK LOG DATA (Normal Operation)

```
┌─────────────────────────────────────────────────────────────────────────────┐
│  WHAT HAPPENS                          │  WHAT USER SEES                     │
├─────────────────────────────────────────────────────────────────────────────┤
│                                        │                                     │
│  1. User opens Analytics screen        │  🔄 Loading indicator appears       │
│                                        │                                     │
│  2. Selects "30D" (last 30 days)       │  Button "30D" becomes highlighted  │
│                                        │                                     │
│  3. ViewModelCalculates timestamps:    │                                     │
│     • Start: 30 days ago               │  Data appears on screen             │
│     • End: Now (May 10, 2026)          │                                     │
│                                        │                                     │
│  4. Database queries execute:          │                                     │
│                                        │                                     │
│     SELECT SUM(income) FROM work_logs  │  ┌─────────────────────────────┐   │
│     WHERE date BETWEEN ... AND ...     │  │  Total Income: ৳50,000      │   │
│                                        │  │                             │   │
│     Result: 50000.0                    │  │  Total Expense: ৳15,000     │   │
│                                        │  │                             │   │
│     SELECT SUM(expense) FROM work_logs │  │  ┌──────────────────────┐   │   │
│     WHERE date BETWEEN ... AND ...     │  │  │ ৳50,000 - ৳15,000   │   │   │
│                                        │  │  │   = ৳35,000          │   │   │
│     Result: 15000.0                    │  │  │ Net Profit = Income  │   │   │
│                                        │  │  │ − Expense            │   │   │
│  5. Repository calculates:             │  │  └──────────────────────┘   │   │
│                                        │  │                             │   │
│     netProfit = 50000 - 15000          │  │  Savings Rate: 70%          │   │
│     netProfit = 35000                  │  └─────────────────────────────┘   │
│     savingsRate = 35000/50000 = 0.7    │                                     │
│                                        │                                     │
│  6. Create FinancialStats object:      │                                     │
│     FinancialStats(                    │                                     │
│       totalIncome = 50000.0,           │                                     │
│       totalExpense = 15000.0,          │                                     │
│       netProfit = 35000.0,             │                                     │
│       savingsRate = 0.7                │                                     │
│     )                                  │                                     │
│                                        │                                     │
│  7. Update UI State                    │                                     │
│                                        │                                     │
│  8. Rerender ProfitCalculationCard     │  Profit card appears with formula   │
│     with the values                    │                                     │
│                                        │                                     │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Scenario B: WITHOUT WORK LOG DATA (Zero Profit)

```
┌─────────────────────────────────────────────────────────────────────────────┐
│  WHAT HAPPENS                          │  WHAT USER SEES                     │
├─────────────────────────────────────────────────────────────────────────────┤
│                                        │                                     │
│  1. User opens Analytics screen        │  🔄 Loading indicator appears       │
│                                        │                                     │
│  2. Selects "30D" (last 30 days)       │  Button "30D" becomes highlighted  │
│                                        │                                     │
│  3. ViewModelCalculates timestamps     │                                     │
│                                        │                                     │
│  4. Database queries execute:          │                                     │
│                                        │                                     │
│     SELECT SUM(income) FROM work_logs  │  ┌─────────────────────────────┐   │
│     WHERE date BETWEEN ... AND ...     │  │  Total Income: ৳0           │   │
│     (No matching rows)                 │  │                             │   │
│     Result: NULL                       │  │  Total Expense: ৳0          │   │
│                                        │  │                             │   │
│     SELECT SUM(expense) FROM work_logs │  │  ┌──────────────────────┐   │   │
│     WHERE date BETWEEN ... AND ...     │  │  │ ৳0 - ৳0              │   │   │
│     (No matching rows)                 │  │  │   = ৳0               │   │   │
│     Result: NULL                       │  │  │ Net Profit = Income  │   │   │
│                                        │  │  │ − Expense            │   │   │
│  5. Repository performs null safety:  │  │  └──────────────────────┘   │   │
│                                        │  │                             │   │
│     income = NULL ?: 0.0 → 0.0         │  │  Savings Rate: 0%           │   │
│     expense = NULL ?: 0.0 → 0.0        │  └─────────────────────────────┘   │
│                                        │                                     │
│  6. Calculate:                         │  ❌ This is likely a DATA ISSUE:    │
│                                        │     • No work logs exist            │
│     netProfit = 0.0 - 0.0 = 0.0        │     • Or income/expense not set     │
│     savingsRate = 0 / 0 = 0.0          │     • Or wrong date range selected  │
│                                        │                                     │
│  7. Create FinancialStats object:      │                                     │
│     FinancialStats(                    │                                     │
│       totalIncome = 0.0,               │                                     │
│       totalExpense = 0.0,              │                                     │
│       netProfit = 0.0,                 │                                     │
│       savingsRate = 0.0                │                                     │
│     )                                  │                                     │
│                                        │                                     │
│  8. Rerender ProfitCalculationCard     │  Profit card shows all zeros        │
│     with zero values                   │                                     │
│                                        │                                     │
└─────────────────────────────────────────────────────────────────────────────┘
```

## How Profit is Calculated - Step by Step

### Line-by-Line Code Execution

```kotlin
override fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats> {
    // Step 1: Start combining two DB queries
    return combine(
        // Step 2a: Query database for total income
        workLogDao.getTotalIncome(start, end),      
        // Step 2b: Query database for total expense (parallel to 2a)
        workLogDao.getTotalExpense(start, end)      
    ) { income, expense ->
        // Step 3: When both queries complete, this lambda executes
        
        // Step 4: Handle NULL values (if no data found)
        val totalIncome = income ?: 0.0     // Convert NULL to 0.0
        val totalExpense = expense ?: 0.0   // Convert NULL to 0.0
        
        // Step 5: PROFIT CALCULATION HAPPENS HERE
        val netProfit = totalIncome - totalExpense
        //            ↑                ↑
        //          50000          -   15000    =   35000
        
        // Step 6: Calculate savings rate (bonus metric)
        val savingsRate = if (totalIncome > 0) 
            ((netProfit) / totalIncome).toFloat()   // 35000/50000 = 0.7
            else 0f
        
        // Step 7: Package all calculations into one object
        FinancialStats(
            totalIncome = totalIncome,      // 50000.0
            totalExpense = totalExpense,    // 15000.0
            netProfit = netProfit,          // 35000.0 ← THIS IS WHAT'S DISPLAYED
            savingsRate = savingsRate       // 0.7f
        )
    }
}
```

## Profit Display in UI - Composable Rendering

### ProfitCalculationCard Function Breakdown

```kotlin
@Composable
fun ProfitCalculationCard(stats: FinancialStats) {
    // Outer container with light background
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = Primary.copy(alpha = 0.08f),   // Light blue background
                shape = RoundedCornerShape(12.dp)      // Rounded corners
            )
            .padding(12.dp)
    ) {
        // ROW 1: Display formula
        Row(
            horizontalArrangement = Arrangement.SpaceBetween  // Spread items apart
        ) {
            // Income (Green)
            Text(
                "৳${stats.totalIncome.toInt()}",  // Example: ৳50000
                color = Success,                  // 🟢 Green
                fontWeight = FontWeight.Bold
            )
            
            // Minus symbol
            Text(
                "−",                              // The minus symbol
                color = Gray                      // ⚫ Neutral gray
            )
            
            // Expense (Red)
            Text(
                "৳${stats.totalExpense.toInt()}",  // Example: ৳15000
                color = Error,                    // 🔴 Red
                fontWeight = FontWeight.Bold
            )
            
            // Equals symbol
            Text(
                "=",                              // The equals symbol
                color = Gray                      // ⚫ Neutral gray
            )
            
            // Profit Result (Green if positive, Red if negative)
            Text(
                "৳${stats.netProfit.toInt()}",    // Example: ৳35000
                color = if (stats.netProfit >= 0) 
                    Success                       // 🟢 Green for profit
                    else Error,                   // 🔴 Red for loss
                fontWeight = FontWeight.ExtraBold // Extra bold for emphasis
            )
        }
        
        // ROW 2: Formula label (descriptive text)
        Text(
            "Net Profit = Income − Expense",      // Explanation
            color = OnSurface.copy(alpha = 0.5f), // Light gray
            style = MaterialTheme.typography.labelSmall
        )
    }
}
```

### What Gets Rendered

When AnalyticsScreen calls `ProfitCalculationCard(stats)`:

```kotlin
// In OverviewMetrics composable:
ProfitCalculationCard(stats)  // Pass FinancialStats object

// Inside ProfitCalculationCard, Compose renders:
// ┌─────────────────────────────────────────────┐
// │ (Light Blue Box)                            │
// │                                             │
// │  ৳50,000  −  ৳15,000  =  ৳35,000            │
// │  (Green)   (Gray) (Red)  (Gray)(Green)      │
// │                                             │
// │  Net Profit = Income − Expense              │
// │  (Light Gray Label)                         │
// │                                             │
// └─────────────────────────────────────────────┘
```

## Data Transformation Summary

```
DATABASE                    REPOSITORY                 UI DISPLAY
──────────────────────────────────────────────────────────────────

work_logs table             getFinancialStats()        AnalyticsScreen
├─ income columns          ├─ getTotalIncome()        ├─ Total Income Row
│  50000                    │  income: 50000.0         │  ৳50,000
│  75000                    │                          │
│  ...                      │                          │
└─ SUM = 50000             └─ combine()               ├─ Total Expense Row
                                                      │  ৳15,000
work_logs table             getFinancialStats()       │
├─ expense columns         ├─ getTotalExpense()      ├─ Profit Calc Card
│  10000                    │  expense: 15000.0        │  ৳50,000 - ৳15,000
│  5000                     │                          │    = ৳35,000
│  ...                      │                          │
└─ SUM = 15000             └─ calculate profit()      ├─ Savings Rate
                               netProfit = 35000      │  70%
                               return FinancialStats
```

## Why Profit Shows 0 - Root Causes

| Cause | Why Profit = 0 | How to Fix |
|-------|---|---|
| **No Work Logs** | Database returns NULL queries → converted to 0 − 0 = 0 | Add work logs in Work/Calendar |
| **Zero Income** | totalIncome = 0 → 0 − expense ≠ 0 but if both 0 then 0 = 0 | Edit work logs, set income |
| **Zero Expense** | totalExpense = 0 → income − 0 = income (not 0 unless income=0) | Edit work logs, set expense |
| **Wrong Date Range** | Queries filter by date, if work logs outside range → NULL → 0 | Select "ALL" or check dates |
| **Status Filter** | Category queries filter for 'COMPLETED' status only | Mark work logs as completed |

## Testing the Profit Calculation

### Test Case 1: Normal Operation
```
Given: Work log exists with income=100 and expense=30
When: User selects 30D time range
Then: Display shows: 100 - 30 = 70 profit
```

### Test Case 2: Zero Profit (Break-even)
```
Given: Work log exists with income=50 and expense=50
When: User selects 30D time range
Then: Display shows: 50 - 50 = 0 profit
```

### Test Case 3: Negative Profit (Loss)
```
Given: Work log exists with income=20 and expense=100
When: User selects 30D time range
Then: Display shows: 20 - 100 = -80 profit (shown in RED)
```

### Test Case 4: No Data
```
Given: No work logs exist in database
When: User selects 30D time range
Then: Display shows: 0 - 0 = 0 profit (indicates no data)
```

## Performance Notes

### Why combine() is Used
```kotlin
combine(
    workLogDao.getTotalIncome(...),    // Query 1
    workLogDao.getTotalExpense(...)    // Query 2
)
```

✅ **Benefits:**
- Both queries execute in **parallel** (not sequential)
- Results are combined only after both complete
- If either query updates, calculation re-executes automatically
- Reactive: UI updates immediately when data changes

### Database Query Efficiency
```sql
-- Fast queries that use aggregation at database level:
SELECT SUM(income) FROM work_logs WHERE date BETWEEN ...
-- vs
SELECT * FROM work_logs WHERE date BETWEEN ...  -- Then sum in app
```

✅ **The implementation is efficient because:**
- SUM() aggregation happens in database (not in Kotlin)
- Only returns single Double value, not entire table
- Indexed on date column for fast WHERE filtering

## Summary

**Quick Answer: How is profit calculated?**
```
PROFIT = TOTAL INCOME - TOTAL EXPENSE

Example:
  Income from work logs:  ৳50,000
  Minus expenses from work logs: ৳15,000
  Equals profit:  ৳35,000

Displayed as: ৳50,000 − ৳15,000 = ৳35,000
```

**If it shows 0:** Check that work logs exist with income/expense values set for the selected time period.

