package com.nazrul.nextrack.features.due

import java.text.SimpleDateFormat
import java.util.*

fun Long.getRelativeDate(): String {
    val now = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val due = Calendar.getInstance().apply {
        timeInMillis = this@getRelativeDate
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    
    val diff = (due.timeInMillis - now.timeInMillis) / (24 * 60 * 60 * 1000)

    return when {
        diff == 0L -> "Due today"
        diff == 1L -> "Due tomorrow"
        diff == -1L -> "1 day overdue"
        diff > 1L -> "Due in $diff days"
        diff < -1L -> "${-diff} days overdue"
        else -> SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(this))
    }
}

fun Long.toReadableDate(): String {
    return SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(this))
}
