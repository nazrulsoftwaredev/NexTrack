# Profit Calculation Guide - NexTrack Analytics

## Overview
This document explains how profit (net profit) is calculated in the NexTrack analytics system and how the data flows through the application.

---

## Profit Formula
```
NET PROFIT = TOTAL INCOME - TOTAL EXPENSE
```

### Components:
- **Total Income**: Sum of all `income` values from work logs within the selected time period
- **Total Expense**: Sum of all `expense` values from work logs within the selected time period
- **Net Profit**: The difference between income and expense

---

## Data Flow Architecture

### 1. **UI Layer** (AnalyticsScreen.kt)
```
User selects time range (7D, 30D, 90D, 1Y, ALL)
    ↓
AnalyticsViewModel receives time range selection
    ↓
getRangeTimestamps() converts to start/end timestamps
```

**Time Range Conversion:** 
- WEEK: Current time - 7 days
- MONTH: Current time - 1 month
- QUARTER: Current time - 3 months
- YEAR: Current time - 1 year
- ALL: Epoch (0) to current time

### 2. **ViewModel Layer** (AnalyticsViewModel.kt)
```
AnalyticsViewModel triggers data flow:
  - Calls analyticsEngine.getFinancialStats(start, end)
  - Passes date range to engine
    ↓
Engine delegates to AnalyticsRepository
```

### 3. **Analytics Engine** (AnalyticsEngine.kt)
```
AnalyticsEngine.getFinancialStats(start, end)
    ↓
Forwards to AnalyticsRepository.getFinancialStats(start, end)
```

### 4. **Repository Layer** (AnalyticsRepositoryImpl.kt)
```kotlin
override fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats> {
    return combine(
        workLogDao.getTotalIncome(start, end),      // Query 1
        workLogDao.getTotalExpense(start, end)      // Query 2
    ) { income, expense ->
        val totalIncome = income ?: 0.0     // Null-safe default to 0
        val totalExpense = expense ?: 0.0   // Null-safe default to 0
        
        FinancialStats(
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netProfit = totalIncome - totalExpense,           // PROFIT CALCULATION HERE
            savingsRate = if (totalIncome > 0) 
                ((totalIncome - totalExpense) / totalIncome).toFloat() 
                else 0f
        )
    }
}
```

### 5. **Database Layer** (WorkLogDao.kt)
```sql
-- Query for Total Income:
SELECT SUM(income) FROM work_logs 
WHERE date BETWEEN :start AND :end

-- Query for Total Expense:
SELECT SUM(expense) FROM work_logs 
WHERE date BETWEEN :start AND :end
```

### 6. **Data Source** (work_logs table)
```
work_logs table structure:
┌─────────────────────────────┐
│ id                          │ Primary key
│ networkEntityId             │ Client reference
│ title                       │ Work title
│ category                    │ Work category
│ date                        │ Work date (timestamp)
│ income                      │ ← Used for profit calc
│ expense                     │ ← Used for profit calc
│ status                      │ COMPLETED, PENDING, etc.
└─────────────────────────────┘
```

---

## Complete Data Flow Diagram

```
┌──────────────────────┐
│  AnalyticsScreen     │
│  User selects range  │
└──────────────────────┘
           ↓
┌──────────────────────────────┐
│  AnalyticsViewModel          │
│  _selectedRange.value = range│
└──────────────────────────────┘
           ↓
┌──────────────────────────────┐
│  getRangeTimestamps()        │
│  Returns (start, end) pair   │
└──────────────────────────────┘
           ↓
┌──────────────────────────────┐
│  AnalyticsEngine             │
│  .getFinancialStats(s, e)    │
└──────────────────────────────┘
           ↓
┌──────────────────────────────────────┐
│  AnalyticsRepositoryImpl              │
│  .getFinancialStats(start, end)      │
│  - Combines two DAO queries          │
│  - Calculates netProfit = I - E      │
│  - Returns FinancialStats object     │
└──────────────────────────────────────┘
           ↓
      ┌────╖    ┌────╖
      ║DAO1║    ║DAO2║
      ╚────╝    ╚────╝
         ↓        ↓
    [ SQL1 ]  [ SQL2 ]
         ↓        ↓
┌──────────────────────────────────────┐
│  work_logs Database Table            │
│  SUM(income BETWEEN start..end)      │
│  SUM(expense BETWEEN start..end)     │
└──────────────────────────────────────┘
           ↓
    ┌───────────────┐
    │ Results flow  │
    │ back through  │
    │ combine()     │
    └───────────────┘
           ↓
┌──────────────────────────────────────┐
│  Profit Calculation                  │
│  netProfit = totalIncome - totalExpense
│  Example: 50000 - 15000 = 35000 BDT │
└──────────────────────────────────────┘
           ↓
┌──────────────────────────────────────┐
│  AnalyticsUiState updated            │
│  financialStats.netProfit = 35000    │
└──────────────────────────────────────┘
           ↓
┌──────────────────────────────────────┐
│  UI Re-renders                       │
│  Shows: ৳50000 − ৳15000 = ৳35000     │
└──────────────────────────────────────┘
```

---

## Why Profit Shows as 0

### Common Causes:

**1. No Work Logs in Database**
- If no work logs exist for the selected date range
- Check: Open Calendar/Work screen and add work logs

**2. All Work Logs Have Zero Income & Expense**
- Income and expense fields are empty (0.0)
- Check: Edit work logs and set income/expense values

**3. Database Query Returns NULL**
- SUM() returns NULL when no rows match the query
- Handled safely: `income ?: 0.0` converts NULL to 0

**4. Date Range Filter Excludes All Data**
- Work logs exist but outside the selected date range
- Solution: Select "ALL" time range to see all data

### Debug Steps:

1. **Check Work Log Data Exists**
   ```kotlin
   // In any screen or composable:
   val allWorkLogs = workLogRepository.getAllWorkLogs()
   // Observe if list is empty
   ```

2. **Verify Income/Expense Values**
   - Open a work log entry
   - Confirm income and expense fields have values

3. **Check Selected Date Range**
   - Notice the time period buttons (7D, 30D, 90D, 1Y, ALL)
   - Try selecting "ALL" to see data from all time periods

4. **Monitor Database Queries**
   - Add logging in `AnalyticsRepositoryImpl`:
   ```kotlin
   override fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats> {
       Log.d("Analytics", "Query range: $start to $end")
       return combine(
           workLogDao.getTotalIncome(start, end).also { 
               it.collect { income -> Log.d("Analytics", "Total Income: $income") }
           },
           workLogDao.getTotalExpense(start, end).also { 
               it.collect { expense -> Log.d("Analytics", "Total Expense: $expense") }
           }
       ) { income, expense -> ... }
   }
   ```

---

## UI Breakdown Representation

The AnalyticsScreen displays profit calculation visually:

```
┌─────────────────────────────────────────┐
│  Overview Metrics Section               │
├─────────────────────────────────────────┤
│  Total Income:        ৳50,000 (Green)   │
│                                         │
│  Total Expense:       ৳15,000 (Red)     │
├─────────────────────────────────────────┤
│  ৳50,000 − ৳15,000 = ৳35,000           │
│  Net Profit = Income − Expense          │
├─────────────────────────────────────────┤
│  Savings Rate:        70%                │
└─────────────────────────────────────────┘
```

Where:
- **Income** (Green): Total earnings from work logs
- **Expense** (Red): Total costs from work logs  
- **Profit** (Formula Card): Visual calculation display
- **Savings Rate**: (Profit / Income) × 100%

---

## Technical Details

### Null Safety
```kotlin
val totalIncome = income ?: 0.0   // If database returns NULL, use 0.0
val totalExpense = expense ?: 0.0
```

### Flow-Based Reactive Updates
```kotlin
// Data flows asynchronously through:
combine(...) { income, expense ->
    // This lambda re-executes whenever income OR expense changes
    FinancialStats(netProfit = income - expense)
}.stateIn(...)  // Caches latest value for UI
```

### Display Formatting
```kotlin
"৳${stats.netProfit.toInt()}"  // Bangladeshi Taka symbol with no decimals
```

---

## Related Metrics Calculations

### Savings Rate
```kotlin
savingsRate = if (totalIncome > 0) 
    ((totalIncome - totalExpense) / totalIncome).toFloat() 
    else 0f

// Example: (50000 - 15000) / 50000 = 0.7 = 70%
// Display: "70%"
```

### Growth Rate
Currently hardcoded as 0f in default FinancialStats. Future implementation could:
- Compare profit from current period vs previous period
- Formula: ((Current Period Profit - Previous Period Profit) / Previous Period Profit) × 100

---

## Summary

**The profit calculation is simple but depends on:**
1. ✅ Work logs existing in the database
2. ✅ Income and expense values being set in work logs
3. ✅ Work logs falling within the selected date range
4. ✅ Database queries successfully summing the values
5. ✅ Repository combining queries and calculating the difference

If profit shows 0, verify data exists by checking the Work/Calendar screens first.

