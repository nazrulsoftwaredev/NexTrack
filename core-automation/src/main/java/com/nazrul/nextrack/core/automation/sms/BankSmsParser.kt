package com.nazrul.nextrack.core.automation.sms

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BankSmsParser @Inject constructor(
    private val config: BankSmsConfig
) {
    companion object {
        private val AMOUNT_PATTERNS = listOf(
            Regex("(?i)(?:BDT|Tk)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)"),
            Regex("([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*(?:BDT|Tk)")
        )
        private val TXN_ID_PATTERNS = listOf(
            Regex("(?i)\\bTrxID[:\\s]*([A-Za-z0-9-]+)"),
            Regex("(?i)\\bTxnId[:\\s]*([A-Za-z0-9-]+)")
        )
        private val ACCOUNT_PATTERNS = listOf(
            Regex("(?i)\\bA/C(?:\\s*#|\\s*No\\.?|\\s*number)?\\s*[:#]?\\s*([0-9*]{4,})"),
            Regex("(?i)\\b(?:account(?:\\s*no\\.?|\\s*number)?|a/c)\\s*(?:is|:)?\\s*([0-9*]{4,})"),
            Regex("(?i)\\bwallet\\s*[:#]?\\s*([0-9*]{4,})"),
            Regex("(?i)\\bbkash wallet\\s*[:#]?\\s*([0-9*]{4,})"),
            Regex("(?i)\\bto\\s+(?:your\\s+)?(?:bbl\\s+)?A/C:\\s*([0-9*]{4,})"),
            Regex("(?i)\\bfrom\\s+(?:your\\s+)?(?:bbl\\s+)?A/C:\\s*([0-9*]{4,})")
        )
        private val CARD_PATTERN = Regex("(?i)card#\\*{0,3}(\\d{4})")
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val SENDER_NORMALIZE_REGEX = Regex("[^A-Za-z0-9]")
        private val PHONE_PATTERN = Regex("\\b(01[3-9]\\d{8})\\b")
        private val BALANCE_PATTERN = Regex("(?i)Balance\\s*(?:Tk)?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)")
        private val FEE_PATTERN = Regex("(?i)Fee\\s*(?:Tk)?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)")

        private val OTP_KEYWORDS = listOf(
            "verification code", "otp", "security code", "pin reset code",
            "re-activation code", "binding", "do not share", "never share",
            "will expire in", "expiry:"
        )
        private val PROMO_KEYWORDS = listOf(
            "ছাড়", "ডিসকাউন্ট", "ক্যাশব্যাক", "ফ্রি", "ইন্সট্যান্ট লোন",
            "ব্যালেন্স কম", "ব্যালেন্স রাখুন", "tinyurl.com", "bit.ly",
            "eid mubarak", "will be unavailable", "password will expire",
            "password has been changed", "has been registered", "has been closed",
            "service request", "ticket no", "চেকবই"
        )
        private val INFO_KEYWORDS = listOf(
            "will be deducted", "will be automatically deducted",
            "if already repaid", "please ignore",
            "welcome to", "your account no is"
        )

        private val BKASH_SENDERS = setOf("BKASH", "16247")
    }

    fun hasAllowedSenders(): Boolean = config.hasAllowedSenders()

    fun parse(message: SmsMessage): ParsedBankTransaction? {
        if (!isBankSms(message)) return null
        if (isOtpOrPromo(message.body)) return null

        val amount = parseAmount(message.body) ?: return null
        val type = parseType(message.body) ?: return null
        val transactionId = parseTransactionId(message.body)
        val accountNumbers = parseAccountNumbers(message.body)
        val category = classifyTransaction(message.body)
        val note = buildCleanNote(message.body, category)
        val fee = parseFee(message.body)
        val balanceAfter = parseBalance(message.body)

        return ParsedBankTransaction(
            amount = amount,
            type = type,
            date = message.date,
            category = category,
            note = note,
            transactionId = transactionId,
            accountNumbers = accountNumbers,
            sender = message.address,
            fee = fee,
            balanceAfter = balanceAfter
        )
    }

    /**
     * Classifies SMS into meaningful transaction categories.
     * Returns user-friendly labels like "Send Money", "Cash In", "Payment", etc.
     */
    private fun classifyTransaction(body: String): String {
        val lower = body.lowercase()
        return when {
            lower.contains("send money") -> "Send Money"
            lower.contains("cash in") -> "Cash In"
            lower.contains("cash out") -> "Cash Out"
            lower.contains("dps payment") -> "DPS"
            lower.contains("loan repayment") || lower.contains("digital loan repayment") -> "Loan Repayment"
            lower.contains("received loan") || lower.contains("received digital loan") -> "Loan Received"
            lower.contains("mobile recharge") || lower.contains("recharge request") -> "Recharge"
            lower.contains("cashback") -> "Cashback"
            lower.contains("payment of") || lower.contains("payment to") -> "Payment"
            lower.contains("received deposit") || lower.contains("from visa") || lower.contains("from mastercard") -> "Add Money"
            lower.contains("you have received") && lower.contains("from") -> "Receive Money"
            lower.contains("salary") -> "Salary"
            lower.contains("reversal") || lower.contains("returned") || lower.contains("refunded") -> "Refund"
            lower.contains("debited") || lower.contains("withdrawn") || lower.contains("withdrawal") -> "Withdrawal"
            lower.contains("credited") || lower.contains("deposited") || lower.contains("deposit") -> "Deposit"
            lower.contains("purchase") -> "Purchase"
            lower.contains("transfer") -> "Transfer"
            else -> "Transaction"
        }
    }

    /**
     * Builds a clean, short note instead of raw SMS text.
     * Extracts the counterparty (phone number or merchant name).
     */
    private fun buildCleanNote(body: String, category: String): String {
        val lower = body.lowercase()
        return when (category) {
            "Send Money" -> extractPhone(body)?.let { "To $it" } ?: ""
            "Receive Money" -> extractPhone(body)?.let { "From $it" } ?: ""
            "Cash In" -> extractPhone(body)?.let { "From $it" } ?: ""
            "Cash Out" -> extractPhone(body)?.let { "To $it" } ?: ""
            "Payment" -> extractMerchant(body) ?: ""
            "Recharge" -> extractPhone(body)?.let { "For $it" } ?: ""
            "DPS" -> extractMerchant(body) ?: "DPS Payment"
            "Loan Repayment" -> ""
            "Loan Received" -> extractLender(body) ?: ""
            "Add Money" -> "From Card"
            "Cashback" -> ""
            "Refund" -> extractPhone(body)?.let { "From $it" } ?: ""
            else -> ""
        }
    }

    private fun extractPhone(body: String): String? {
        return PHONE_PATTERN.find(body)?.value
    }

    private fun extractMerchant(body: String): String? {
        // "Payment of Tk X to MERCHANT_NAME is successful"
        val paymentTo = Regex("(?i)(?:payment of .+? to|payment to)\\s+(.+?)(?:\\s+is\\s+successful|\\s*\\.)", RegexOption.DOT_MATCHES_ALL)
        val match = paymentTo.find(body)
        val merchant = match?.groupValues?.getOrNull(1)?.trim()
        // Clean up merchant name - remove RM codes
        return merchant?.replace(Regex("-RM\\d+"), "")?.trim()?.take(40)
    }

    private fun extractLender(body: String): String? {
        val match = Regex("(?i)from\\s+(.+?)\\s*\\.").find(body)
        return match?.groupValues?.getOrNull(1)?.trim()?.take(30)
    }

    private fun parseFee(body: String): Double {
        val match = FEE_PATTERN.find(body) ?: return 0.0
        return match.groupValues[1].replace(",", "").toDoubleOrNull() ?: 0.0
    }

    private fun parseBalance(body: String): Double? {
        val match = BALANCE_PATTERN.find(body) ?: return null
        return match.groupValues[1].replace(",", "").toDoubleOrNull()
    }

    fun isOtpOrPromo(body: String): Boolean {
        val lower = body.lowercase()
        if (OTP_KEYWORDS.any { lower.contains(it) }) return true
        if (PROMO_KEYWORDS.any { lower.contains(it) }) return true
        if (INFO_KEYWORDS.any { lower.contains(it) }) return true
        if (!hasTransactionSignals(lower) && body.any { it.code in 0x0980..0x09FF }) return true
        return false
    }

    fun isBkashSender(sender: String): Boolean {
        val normalized = normalizeSender(sender)
        return BKASH_SENDERS.any { normalized.contains(it) }
    }

    fun isBankSms(message: SmsMessage): Boolean {
        val body = message.body.lowercase()
        val senderMatch = if (config.hasAllowedSenders()) {
            val normalized = normalizeSender(message.address)
            config.getAllowedSenders().any { allowed ->
                normalized.contains(normalizeSender(allowed))
            }
        } else {
            false
        }
        return senderMatch || hasTransactionSignals(body)
    }

    private fun parseAmount(text: String): Double? {
        for (pattern in AMOUNT_PATTERNS) {
            val match = pattern.find(text) ?: continue
            return match.groupValues[1].replace(",", "").toDoubleOrNull()
        }
        return null
    }

    private fun parseType(text: String): String? {
        val lower = text.lowercase()
        val incomeKeywords = listOf(
            "credit", "credited", "deposit", "deposited", "received", "added",
            "cash in", "salary", "cashback", "reversal", "returned", "refunded"
        )
        val expenseKeywords = listOf(
            "debit", "debited", "withdrawn", "withdrawal", "purchase", "spent",
            "paid", "payment", "sent", "send money", "transfer", "transferred",
            "deducted", "repayment", "cash out", "recharge", "dps payment"
        )

        if (lower.contains("reversal") && lower.contains("credited")) return "Income"
        if (lower.contains("returned") && lower.contains("unsuccessful")) return "Income"
        if (incomeKeywords.any { lower.contains(it) }) return "Income"
        if (expenseKeywords.any { lower.contains(it) }) return "Expense"
        return null
    }

    private fun parseTransactionId(text: String): String? {
        return TXN_ID_PATTERNS.asSequence()
            .mapNotNull { it.find(text)?.groupValues?.getOrNull(1)?.trim() }
            .firstOrNull { it.isNotBlank() }
    }

    private fun parseAccountNumbers(text: String): Set<String> {
        val matches = linkedSetOf<String>()
        for (pattern in ACCOUNT_PATTERNS) {
            pattern.findAll(text).forEach { match ->
                val candidate = match.groupValues.getOrNull(1)?.trim().orEmpty()
                if (candidate.isNotBlank()) matches.add(candidate)
            }
        }
        CARD_PATTERN.findAll(text).forEach { match ->
            val cardLast4 = match.groupValues.getOrNull(1)?.trim().orEmpty()
            if (cardLast4.isNotBlank()) matches.add(cardLast4)
        }
        return matches
    }

    private fun hasTransactionSignals(lowerBody: String): Boolean {
        val signals = listOf(
            "trxid", "txnid", "payment", "paid", "deposit", "deposited", "received",
            "cash in", "cash out", "withdrawn", "withdrawal", "debited", "credited",
            "transacted", "transfer", "transferred", "dps", "loan repayment",
            "send money", "recharge"
        )
        return signals.any { lowerBody.contains(it) }
    }

    private fun normalizeSender(value: String): String {
        return value.replace(SENDER_NORMALIZE_REGEX, "").uppercase()
    }
}

data class ParsedBankTransaction(
    val amount: Double,
    val type: String,
    val date: Long,
    val category: String,
    val note: String,
    val transactionId: String? = null,
    val accountNumbers: Set<String> = emptySet(),
    val sender: String = "",
    val fee: Double = 0.0,
    val balanceAfter: Double? = null
)
