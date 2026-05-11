package com.nazrul.nextrack.core.analytics

import com.nazrul.nextrack.core.domain.model.CategoryAnalytics
import com.nazrul.nextrack.core.domain.model.ClientInsight
import com.nazrul.nextrack.core.domain.model.FinancialStats
import com.nazrul.nextrack.core.domain.model.IncomePoint
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.repository.AnalyticsRepository
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsEngine @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val transactionRepository: TransactionRepository,
    private val walletRepository: WalletRepository,
    private val workLogRepository: WorkLogRepository,
    private val networkRepository: NetworkRepository
) {
    fun getFinancialStats(start: Long, end: Long): Flow<FinancialStats> {
        return transactionRepository.getAllTransactions().map { all ->
            val filtered = all.filter { it.date in start..end }
            val income = filtered.filter { it.type == "Income" }.sumOf { it.amount }
            val expense = filtered.filter { it.type == "Expense" }.sumOf { it.amount }
            val net = income - expense
            val savingsRate = if (income > 0) (net / income).toFloat() else 0f

            // Growth rate: compare to previous period
            val periodLength = end - start
            val prevStart = start - periodLength
            val prevFiltered = all.filter { it.date in prevStart until start }
            val prevIncome = prevFiltered.filter { it.type == "Income" }.sumOf { it.amount }
            val growthRate = if (prevIncome > 0) (((income - prevIncome) / prevIncome) * 100).toFloat() else 0f

            FinancialStats(
                totalIncome = income,
                totalExpense = expense,
                netProfit = net,
                savingsRate = savingsRate,
                growthRate = growthRate
            )
        }
    }

    fun getIncomeTrend(start: Long, end: Long): Flow<List<IncomePoint>> {
        return transactionRepository.getAllTransactions().map { all ->
            all.filter { it.type == "Income" && it.date in start..end }
                .groupBy { txn ->
                    val cal = Calendar.getInstance().apply { timeInMillis = txn.date }
                    "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.DAY_OF_MONTH)}"
                }
                .map { (label, txns) -> IncomePoint(label, txns.sumOf { it.amount }) }
                .sortedBy { it.label }
        }
    }

    fun getCategoryDistribution(start: Long, end: Long): Flow<List<CategoryAnalytics>> {
        return transactionRepository.getAllTransactions().map { all ->
            val expenses = all.filter { it.type == "Expense" && it.date in start..end }
            val total = expenses.sumOf { it.amount }
            expenses.groupBy { it.category }
                .map { (cat, txns) ->
                    CategoryAnalytics(
                        category = cat,
                        count = txns.size,
                        total = txns.sumOf { it.amount },
                        percentage = if (total > 0) (txns.sumOf { it.amount } / total).toFloat() else 0f
                    )
                }
                .sortedByDescending { it.total }
        }
    }

    fun getTopClients(): Flow<List<ClientInsight>> {
        return combine(
            workLogRepository.getAllWorkLogs(),
            networkRepository.getAllEntities()
        ) { logs, entities ->
            logs.groupBy { it.networkEntityId }
                .map { (entityId, clientLogs) ->
                    ClientInsight(
                        clientName = entities.find { it.id == entityId }?.name ?: "Unknown",
                        totalWorkCount = clientLogs.size,
                        totalIncome = clientLogs.sumOf { it.income }
                    )
                }
                .sortedByDescending { it.totalIncome }
        }
    }

    fun getSmartInsights(): Flow<List<String>> {
        return combine(
            transactionRepository.getAllTransactions(),
            walletRepository.getAllWallets(),
            workLogRepository.getAllWorkLogs()
        ) { transactions, wallets, workLogs ->
            generateInsights(transactions, wallets.sumOf { it.balance }, workLogs.size)
        }
    }

    private fun generateInsights(transactions: List<Transaction>, totalBalance: Double, workCount: Int): List<String> {
        val insights = mutableListOf<String>()
        val now = System.currentTimeMillis()
        val thirtyDaysAgo = now - 30L * 86_400_000L
        val sevenDaysAgo = now - 7L * 86_400_000L

        val recent30 = transactions.filter { it.date >= thirtyDaysAgo }
        val recent7 = transactions.filter { it.date >= sevenDaysAgo }

        val monthIncome = recent30.filter { it.type == "Income" }.sumOf { it.amount }
        val monthExpense = recent30.filter { it.type == "Expense" }.sumOf { it.amount }
        val weekExpense = recent7.filter { it.type == "Expense" }.sumOf { it.amount }

        // Savings insight
        if (monthIncome > 0) {
            val rate = ((monthIncome - monthExpense) / monthIncome * 100).toInt()
            if (rate > 30) insights.add("🎉 Saving $rate% of income this month — excellent!")
            else if (rate > 0) insights.add("💡 Saving $rate% this month. Aim for 30%+")
            else insights.add("⚠️ Spending exceeds income by ৳${(monthExpense - monthIncome).toInt()}")
        }

        // Top spending category
        val topCategory = recent30.filter { it.type == "Expense" }
            .groupBy { it.category }
            .maxByOrNull { it.value.sumOf { t -> t.amount } }
        topCategory?.let { (cat, txns) ->
            val pct = if (monthExpense > 0) (txns.sumOf { it.amount } / monthExpense * 100).toInt() else 0
            insights.add("📊 Top expense: $cat (${pct}% of spending)")
        }

        // Weekly spending trend
        val prevWeekExpense = transactions.filter { it.type == "Expense" && it.date in (sevenDaysAgo - 7 * 86_400_000L) until sevenDaysAgo }.sumOf { it.amount }
        if (prevWeekExpense > 0) {
            val change = ((weekExpense - prevWeekExpense) / prevWeekExpense * 100).toInt()
            if (change > 20) insights.add("📈 Spending up ${change}% vs last week")
            else if (change < -20) insights.add("📉 Spending down ${-change}% vs last week — nice!")
        }

        // Balance insight
        if (totalBalance > 0 && monthExpense > 0) {
            val runwayDays = (totalBalance / (monthExpense / 30.0)).toInt()
            insights.add("💰 At current rate, balance covers ~$runwayDays days")
        }

        // Productivity
        if (workCount > 0) {
            val recentWork = transactions.filter { it.date >= sevenDaysAgo }
            insights.add("⚡ $workCount total work logs tracked")
        }

        if (insights.isEmpty()) insights.add("Start tracking to unlock smart insights")
        return insights.take(5)
    }
}
