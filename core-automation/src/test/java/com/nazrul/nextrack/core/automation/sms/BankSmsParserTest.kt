package com.nazrul.nextrack.core.automation.sms

import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BankSmsParserTest {

    private val config: BankSmsConfig = mockk(relaxed = true)
    private val parser = BankSmsParser(config)

    @Test
    fun `parses bKash payment amount and transaction id`() {
        every { config.hasAllowedSenders() } returns true
        every { config.getAllowedSenders() } returns setOf("bKash", "16247")

        val message = SmsMessage(
            id = 1,
            address = "bKash",
            body = "Congratulations! DPS Payment of Tk 250.00 to IDLC Finance PLC is successful.  Balance Tk 62.62. TrxID DEA42FUKHK at 10/05/2026 12:54",
            date = 1746881640000L
        )

        val parsed = parser.parse(message)

        assertEquals(250.0, parsed?.amount)
        assertEquals("Expense", parsed?.typeString)
        assertEquals("DEA42FUKHK", parsed?.transactionId)
        assertTrue(parsed?.accountNumbers?.isEmpty() == true)
    }

    @Test
    fun `parses DBBL txn id and amount`() {
        every { config.hasAllowedSenders() } returns true
        every { config.getAllowedSenders() } returns setOf("DBBL", "16216")

        val message = SmsMessage(
            id = 2,
            address = "16216",
            body = "Tk1.00 paid through e-Commerce gateway. NetBal: Tk19.00 TxnId: 6377071962 Date:09-APR-26 05:34:12 pm. Don't share your PIN with anybody",
            date = 1744176852000L
        )

        val parsed = parser.parse(message)

        assertEquals(1.0, parsed?.amount)
        assertEquals("Expense", parsed?.typeString)
        assertEquals("6377071962", parsed?.transactionId)
    }

    @Test
    fun `parses DBBL balance from NetBal format`() {
        every { config.hasAllowedSenders() } returns true
        every { config.getAllowedSenders() } returns setOf("DBBL", "16216")

        val message = SmsMessage(
            id = 4,
            address = "DBBL",
            body = "Tk1.00 paid through e-Commerce gateway. NetBal: Tk19.00 TxnId: 6377071962 Date:09-APR-26 05:34:12 pm. Don't share your PIN with anybody",
            date = 1744176852000L
        )

        val parsed = parser.parse(message)

        assertEquals(19.0, parsed?.balanceAfter)
        assertEquals("Purchase", parsed?.categoryString)
    }

    @Test
    fun `parses DBBL with carrier-prefixed sender`() {
        every { config.hasAllowedSenders() } returns true
        every { config.getAllowedSenders() } returns setOf("DBBL", "16216")

        val message = SmsMessage(
            id = 5,
            address = "AD-DBBL",
            body = "Tk5,000.00 withdrawn from ATM. NetBal: Tk15,000.00 TxnId: 9988776655 Date:10-MAY-26 03:00:00 pm.",
            date = 1747130400000L
        )

        val parsed = parser.parse(message)

        assertEquals(5000.0, parsed?.amount)
        assertEquals("Expense", parsed?.typeString)
        assertEquals("Withdrawal", parsed?.categoryString)
        assertEquals(15000.0, parsed?.balanceAfter)
    }

    @Test
    fun `extracts BRAC Bank account candidates`() {
        every { config.hasAllowedSenders() } returns true
        every { config.getAllowedSenders() } returns setOf("BRAC-BANK", "BRAC BANK")

        val message = SmsMessage(
            id = 3,
            address = "BRAC-BANK",
            body = "Tk 4,350.00 has been transferred from your BBL A/C: 1**0001 to BKASH wallet: 01759681631. Available balance is Tk 279,497.51. Queries: call 16221.",
            date = 1734552000000L
        )

        val parsed = parser.parse(message)

        assertEquals(4350.0, parsed?.amount)
        assertEquals("Expense", parsed?.typeString)
        assertTrue(parsed?.accountNumbers?.contains("1**0001") == true)
        assertTrue(parsed?.accountNumbers?.contains("01759681631") == true)
    }
}

