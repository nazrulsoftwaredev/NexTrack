package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.automation.sms.parser.DbblParser
import com.nazrul.nextrack.core.automation.sms.parser.SmsContext
import org.junit.Assert.assertEquals
import org.junit.Test

class DbblBalanceReproductionTest {

    @Test
    fun `reproduce DBBL balance parsing failure`() {
        val smsBody = "Tk2.00 paid through e-Commerce gateway. NetBal: Tk1,234.56 TxnId: 6377071962 Date:09-APR-26 05:34:12 pm. Don't share your PIN with anybody"
        val context = SmsContext(
            sender = "DBBL",
            normalizedSender = "DBBL",
            raw = smsBody,
            normalized = smsBody.lowercase(),
            date = 1744176852000L
        )

        val parsed = DbblParser.parse(context)

        println("Parsed Amount: ${parsed?.amount}")
        println("Parsed BalanceAfter: ${parsed?.balanceAfter}")

        // This is what the user reports as working (transactions show up)
        assertEquals(2.0, parsed?.amount)
        
        // This is what we suspect is failing (showing 0 total amount)
        // If parsed?.balanceAfter is null, the total balance won't be updated by SMS balance
        assertEquals(1234.56, parsed?.balanceAfter)
    }

    @Test
    fun `reproduce DBBL balance parsing failure with C_B format`() {
        // Some DBBL messages use C/B for Current Balance
        val smsBody = "Your A/C *1234 has been credited by Tk. 5,000.00. C/B Tk. 10,000.00. TxnId: 12345678."
        val context = SmsContext(
            sender = "DBBL",
            normalizedSender = "DBBL",
            raw = smsBody,
            normalized = smsBody.lowercase(),
            date = 1744176852000L
        )

        val parsed = DbblParser.parse(context)

        println("Parsed Amount: ${parsed?.amount}")
        println("Parsed BalanceAfter: ${parsed?.balanceAfter}")

        assertEquals(5000.0, parsed?.amount)
        assertEquals(10000.0, parsed?.balanceAfter)
    }
}
