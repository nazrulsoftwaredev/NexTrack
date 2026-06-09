package com.nazrul.nextrack.features.dashboard

import com.nazrul.nextrack.core.domain.money.formatMoneyWithSymbol
import java.util.Locale

fun Double.formatToBDT(): String {
    return this.formatMoneyWithSymbol("৳")
}
