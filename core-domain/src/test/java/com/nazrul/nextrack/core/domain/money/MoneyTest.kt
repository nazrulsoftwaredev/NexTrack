package com.nazrul.nextrack.core.domain.money

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class MoneyTest {

    @Test
    fun `formatAmount should hide decimals for whole numbers`() {
        val locale = Locale.US
        assertEquals("100", Money.formatAmount(100.0, locale))
        assertEquals("1,000", Money.formatAmount(1000.0, locale))
    }

    @Test
    fun `formatAmount should show decimals for fractional numbers`() {
        val locale = Locale.US
        assertEquals("100.5", Money.formatAmount(100.5, locale))
        assertEquals("100.55", Money.formatAmount(100.55, locale))
        // Should round to 2 decimals
        assertEquals("100.56", Money.formatAmount(100.555, locale))
    }

    @Test
    fun `formatAmountWithSymbol should work correctly`() {
        assertEquals("৳100", Money.formatAmountWithSymbol(100.0, "৳"))
        assertEquals("$100.5", Money.formatAmountWithSymbol(100.5, "$"))
    }

    @Test
    fun `format (cents) should also hide decimals for whole units`() {
        val locale = Locale.US
        assertEquals("100", Money.format(10000L, locale)) // 100.00 -> 100
        assertEquals("100.5", Money.format(10050L, locale)) // 100.50 -> 100.5
        assertEquals("100.55", Money.format(10055L, locale)) // 100.55 -> 100.55
    }
}
