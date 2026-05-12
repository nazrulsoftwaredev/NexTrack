package com.nazrul.nextrack.features.wallet.data

import com.nazrul.nextrack.core.domain.model.Transaction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WalletTimelineGroup(
    val title: String,
    val transactions: List<Transaction>
)

object TimelineUtils {
    private val dayFormat = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
    private val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    private val monthYearFormat = SimpleDateFormat("MM/yyyy", Locale.getDefault())

    fun getMonthYear(timestamp: Long): String {
        return monthYearFormat.format(Date(timestamp))
    }

    fun getGroupTitle(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val date = Date(timestamp)
        val today = Date(now)
        
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        if (fmt.format(date) == fmt.format(today)) return "Today"
        
        val yesterday = Date(now - 86400000)
        if (fmt.format(date) == fmt.format(yesterday)) return "Yesterday"
        
        // If within this year, show day and month, else show month and year
        val yearFmt = SimpleDateFormat("yyyy", Locale.getDefault())
        return if (yearFmt.format(date) == yearFmt.format(today)) {
            dayFormat.format(date)
        } else {
            monthFormat.format(date)
        }
    }
}
