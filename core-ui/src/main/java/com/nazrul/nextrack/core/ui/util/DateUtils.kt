package com.nazrul.nextrack.core.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatDateTime(timestamp: Long): String {
    val date = Date(timestamp)
    val formatter = SimpleDateFormat("MMM d • h:mm a", Locale.getDefault())
    return formatter.format(date)
}
