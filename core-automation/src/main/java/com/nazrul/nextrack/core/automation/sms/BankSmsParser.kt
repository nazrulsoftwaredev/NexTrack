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

        // OTP/verification patterns
        private val OTP_KEYWORDS = listOf(
            "verification code", "otp", "security code", "pin reset code",
            "re-activation code", "binding", "do not share", "never share",
            "will expire in", "expiry:"
        )
        // Promo/spam patterns (Bengali + English)
        private val PROMO_KEYWORDS = listOf(
            "ছাড়", "ডিসকাউন্ট", "ক্যাশব্যাক", "ফ্রি", "ইন্সট্যান্ট লোন",
            "ব্যালেন্স কম", "ব্যালেন্স রাখুন", "tinyurl.com", "bit.ly",
            "eid mubarak", "will be unavailable", "password will expire",
            "password has been changed", "has been registered", "has been closed",
            "service request", "ticket no", "চেকবই"
        )
        // Non-transaction informational patterns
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

        return ParsedBankTransaction(
            amount = amount,
            type = type,
            date = message.date,
            category = com.nazrul.nextrack.core.automation.AutomationManager.autoCategorize(message.body),
            note = buildNote(message),
            transactionId = transactionId,
            accountNumbers = accountNumbers,
            sender = message.address
        )
    }

    fun isOtpOrPromo(body: String): Boolean {
        val lower = body.lowercase()
        if (OTP_KEYWORDS.any { lower.contains(it) }) return true
        if (PROMO_KEYWORDS.any { lower.contains(it) }) return true
        if (INFO_KEYWORDS.any { lower.contains(it) }) return true
        // Pure Bengali text with no transaction signals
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
                val normalizedAllowed = normalizeSender(allowed)
                normalized.contains(normalizedAllowed)
            }
        } else {
            false
        }

        return senderMatch || hasTransactionSignals(body)
    }

    private fun buildNote(message: SmsMessage): String {
        val trimmedBody = message.body.replace(WHITESPACE_REGEX, " ").trim()
        val snippet = if (trimmedBody.length > 140) trimmedBody.substring(0, 140) else trimmedBody
        return "From ${message.address}: $snippet"
    }

    private fun parseAmount(text: String): Double? {
        for (pattern in AMOUNT_PATTERNS) {
            val match = pattern.find(text) ?: continue
            val raw = match.groupValues[1]
            val normalized = raw.replace(",", "")
            return normalized.toDoubleOrNull()
        }

        return null
    }

    private fun parseType(text: String): String? {
        val lower = text.lowercase()
        val reversalKeywords = listOf("reversal", "returned", "refunded")
        val expenseKeywords = listOf(
            "debit", "debited", "withdrawn", "withdrawal", "purchase", "spent", "paid", "payment",
            "sent", "transfer", "transferred", "deducted", "repayment", "cash out"
        )
        val incomeKeywords = listOf(
            "credit", "credited", "deposit", "deposited", "received", "added", "cash in", "salary",
            "cashback", "reversal"
        )

        if (reversalKeywords.any { lower.contains(it) } && lower.contains("credited")) {
            return "Income"
        }

        if (incomeKeywords.any { lower.contains(it) }) {
            return "Income"
        }
        if (expenseKeywords.any { lower.contains(it) }) {
            return "Expense"
        }

        return null
    }

    private fun parseTransactionId(text: String): String? {
        return TXN_ID_PATTERNS.asSequence()
            .mapNotNull { pattern -> pattern.find(text)?.groupValues?.getOrNull(1)?.trim() }
            .firstOrNull { it.isNotBlank() }
    }

    private fun parseAccountNumbers(text: String): Set<String> {
        val matches = linkedSetOf<String>()
        for (pattern in ACCOUNT_PATTERNS) {
            pattern.findAll(text).forEach { match ->
                val candidate = match.groupValues.getOrNull(1)?.trim().orEmpty()
                if (candidate.isNotBlank()) {
                    matches.add(candidate)
                }
            }
        }
        // Also extract card last 4 digits (e.g., card#***3390)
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
            "transacted", "transfer", "transferred", "dps", "loan repayment"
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
    val sender: String = ""
)

