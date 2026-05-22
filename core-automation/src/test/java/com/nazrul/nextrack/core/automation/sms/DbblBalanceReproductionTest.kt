package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.automation.sms.parser.DbblParser
import org.junit.Assert.assertEquals
import org.junit.Test

class DbblBalanceReproductionTest {

    @Test
    fun `reproduce DBBL balance parsing failure`() {
        val smsBody = "Tk2.00 paid through e-Commerce gateway. NetBal: Tk1,234.56 TxnId: 6377071962 Date:09-APR-26 05:34:12 pm. Don't share your PIN with anybody"
        val context = SmsContext(
            raw = smsBody,
            sender = "DBBL",
            normalizedSender = "DBBL",
            date = 1744176852000L,
            id = 1L
        )

        val parsed = DbblParser.parse(context)

        println("Parsed Amount: ${parsed?.amount}")
        println("Parsed BalanceAfter: ${parsed?.balanceAfter}")

        // This is what the user reports as working (transactions show up)
        assertEquals(2.0, parsed?.amount ?: 0.0, 0.0)
        
        // This is what we suspect is failing (showing 0 total amount)
        assertEquals(1234.56, parsed?.balanceAfter ?: 0.0, 0.0)
    }

    @Test
    fun `reproduce DBBL balance parsing failure with C_B format`() {
        val smsBody = "Your A/C *1234 has been credited by Tk. 5,000.00. C/B Tk. 10,000.00. TxnId: 12345678."
        val context = SmsContext(
            raw = smsBody,
            sender = "DBBL",
            normalizedSender = "DBBL",
            date = 1744176852000L,
            id = 2L
        )

        val parsed = DbblParser.parse(context)

        println("Parsed Amount: ${parsed?.amount}")
        println("Parsed BalanceAfter: ${parsed?.balanceAfter}")

        assertEquals(5000.0, parsed?.amount ?: 0.0, 0.0)
        assertEquals(10000.0, parsed?.balanceAfter ?: 0.0, 0.0)
    }
}
