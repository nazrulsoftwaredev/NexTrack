package com.nazrul.nextrack.features.dashboard

import java.util.Locale

fun Double.formatToBDT(): String {
    return String.format(Locale.getDefault(), "৳%,.2f", this)
}
