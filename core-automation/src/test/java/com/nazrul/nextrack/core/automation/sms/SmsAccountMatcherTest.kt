package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.domain.model.Wallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsAccountMatcherTest {

    @Test
    fun `selects wallet by exact account number`() {
        val wallets = listOf(
            Wallet(id = 1, name = "Cash", type = "Physical", accountNumber = null),
            Wallet(id = 2, name = "BRAC", type = "Bank", accountNumber = "01759681631")
        )

        val matched = SmsAccountMatcher.selectBestWallet(wallets, setOf("01759681631"))

        assertEquals(2L, matched?.id)
    }

    @Test
    fun `selects wallet by masked account number suffix`() {
        val wallets = listOf(
            Wallet(id = 1, name = "BRAC", type = "Bank", accountNumber = "1060712340001"),
            Wallet(id = 2, name = "Other", type = "Bank", accountNumber = "9999912340001")
        )

        val matched = SmsAccountMatcher.selectBestWallet(wallets, setOf("10607**0001"))

        assertEquals(1L, matched?.id)
    }

    @Test
    fun `returns no match when account numbers do not align`() {
        val wallets = listOf(
            Wallet(id = 1, name = "BRAC", type = "Bank", accountNumber = "1060712340001")
        )

        val matched = SmsAccountMatcher.selectBestWallet(wallets, setOf("01759681631"))

        assertTrue(matched == null)
    }
}

