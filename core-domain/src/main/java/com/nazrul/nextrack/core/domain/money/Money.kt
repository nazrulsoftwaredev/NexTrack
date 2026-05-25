package com.nazrul.nextrack.core.domain.money

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Central money utilities for NexTrack.
 * All monetary values are stored as Long (cents/paisa) in the database.
 * Domain/UI layers use Double for display but convert through these utilities.
 */
object Money {
    private const val CENTS_PER_UNIT = 100L

    /** Convert a user-facing Double amount to storage Long (cents). */
    fun toCents(amount: Double): Long =
        BigDecimal.valueOf(amount)
            .multiply(BigDecimal.valueOf(CENTS_PER_UNIT))
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()

    /** Convert storage Long (cents) to user-facing Double. */
    fun toAmount(cents: Long): Double =
        BigDecimal.valueOf(cents)
            .divide(BigDecimal.valueOf(CENTS_PER_UNIT), 2, RoundingMode.HALF_UP)
            .toDouble()

    /** Convert nullable storage Long to nullable Double. */
    fun toAmountOrNull(cents: Long?): Double? = cents?.let { toAmount(it) }

    /** Convert nullable Double to nullable Long (cents). */
    fun toCentsOrNull(amount: Double?): Long? = amount?.let { toCents(it) }

    /** Format cents as a display string (e.g., "1,234" or "1,234.56"). */
    fun format(cents: Long, locale: Locale = Locale.US): String {
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
        return formatter.format(toAmount(cents))
    }

    /** Format Double amount as a display string. */
    fun formatAmount(amount: Double, locale: Locale = Locale.US): String {
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
        return formatter.format(amount)
    }

    /** Format cents with currency symbol (e.g., "৳1,234"). */
    fun formatWithSymbol(cents: Long, symbol: String = "৳"): String =
        "$symbol${format(cents)}"

    /** Format amount with currency symbol (e.g., "৳1,234"). */
    fun formatAmountWithSymbol(amount: Double, symbol: String = "৳"): String =
        "$symbol${formatAmount(amount)}"
}

/** Extension: Double amount to Long cents. */
fun Double.toCents(): Long = Money.toCents(this)

/** Extension: Long cents to Double amount. */
fun Long.toAmount(): Double = Money.toAmount(this)

/** Extension: Long cents to formatted string. */
fun Long.formatMoney(): String = Money.format(this)

/** Extension: Long cents to formatted string with symbol. */
fun Long.formatMoneyWithSymbol(symbol: String = "৳"): String = Money.formatWithSymbol(this, symbol)

/** Extension: Double amount to formatted string with symbol. */
fun Double.formatMoneyWithSymbol(symbol: String = "৳"): String = Money.formatAmountWithSymbol(this, symbol)
