# Profit Calculation - Quick Reference Card

## 🎯 The Formula
```
NET PROFIT = TOTAL INCOME - TOTAL EXPENSE

Example: ৳50,000 - ৳15,000 = ৳35,000 Profit
```

## 📍 Where It Happens

### 1️⃣ Database Layer (WorkLogDao.kt)
```sql
SELECT SUM(income) FROM work_logs WHERE date BETWEEN :start AND :end
SELECT SUM(expense) FROM work_logs WHERE date BETWEEN :start AND :end
```

### 2️⃣ Repository Layer (AnalyticsRepositoryImpl.kt)
```kotlin
val netProfit = totalIncome - totalExpense
```

### 3️⃣ UI Layer (AnalyticsScreen.kt)
```
Visual Display:
  ৳50,000  −  ৳15,000 = ৳35,000
  (Green)   (Gray)  (Red)  (Green)
```

## 📊 What You'll See

```
┌────────────────────────────────────────┐
│  Overview Metrics                      │
├────────────────────────────────────────┤
│  Total Income:      ৳50,000  (Green)   │
│  Total Expense:     ৳15,000  (Red)     │
├────────────────────────────────────────┤
│  ╭──────────────────────────────────╮  │
│  │ ৳50,000 − ৳15,000 = ৳35,000      │  │
│  │ Net Profit = Income − Expense    │  │
│  ╰──────────────────────────────────╯  │
├────────────────────────────────────────┤
│  Savings Rate:      70%                │
└────────────────────────────────────────┘
```

## 🔄 Data Flow
```
User Selects Time Range
        ↓
Get Start & End Timestamps
        ↓
Query work_logs SUM(income)  &&  SUM(expense)
        ↓
Get Results: 50000  &&  15000
        ↓
Calculate: 50000 - 15000 = 35000
        ↓
Display: ৳35,000 Profit ✅
```

## ❓ Why Showing 0?

| Reason | Check | Fix |
|--------|-------|-----|
| No work logs | Calendar/Work screen | Add work logs |
| Income/expense empty | Edit a work log | Set income & expense |
| Wrong date range | Time range buttons | Select "ALL" to test |

## 💡 Pro Tips

✅ Income: Money earned from work  
✅ Expense: Money spent on work  
✅ Profit: Income MINUS Expense  
✅ Green = Positive profit (good)  
✅ Red = Negative profit (loss)  
✅ Select "ALL" to see all-time profit  

## 🧮 Examples

| Income | Expense | Profit | Status |
|--------|---------|--------|--------|
| ৳100 | ৳30 | ৳70 | 🟢 Profitable |
| ৳100 | ৳100 | ৳0 | ⚪ Break-even |
| ৳100 | ৳150 | ৳-50 | 🔴 Loss |
| ৳0 | ৳0 | ৳0 | ⚠️ No data |

## 📝 Code Location

- **AnalyticsScreen.kt** → Line 207-266 (ProfitCalculationCard)
- **AnalyticsRepositoryImpl.kt** → Line 19-46 (getFinancialStats)
- **WorkLogDao.kt** → Line 21-28 (Database queries)

## 🚀 Test It

1. Add work log: income=100, expense=20
2. Open Analytics
3. Select "30D"
4. **Should see:** `100 - 20 = 80`

---

**Status:** ✅ Ready to test after build completes

