package com.nazrul.nextrack.core.automation.sms

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BankSmsParser @Inject constructor(
    private val config: BankSmsConfig
) {
    fun hasAllowedSenders(): Boolean = config.hasAllowedSenders()

    fun parse(message: SmsMessage): ParsedBankTransaction? {
        if (!isBankSms(message)) {
            return null
        }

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
            accountNumbers = accountNumbers
        )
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
        val trimmedBody = message.body.replace(Regex("\\s+"), " ").trim()
        val snippet = if (trimmedBody.length > 140) trimmedBody.substring(0, 140) else trimmedBody
        return "From ${message.address}: $snippet"
    }

    private fun parseAmount(text: String): Double? {
        val patterns = listOf(
            Regex("(?i)(?:BDT|Tk)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)"),
            Regex("([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*(?:BDT|Tk)")
        )

        for (pattern in patterns) {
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
        val patterns = listOf(
            Regex("(?i)\\bTrxID[:\\s]*([A-Za-z0-9-]+)"),
            Regex("(?i)\\bTxnId[:\\s]*([A-Za-z0-9-]+)")
        )

        return patterns.asSequence()
            .mapNotNull { pattern -> pattern.find(text)?.groupValues?.getOrNull(1)?.trim() }
            .firstOrNull { it.isNotBlank() }
    }

    private fun parseAccountNumbers(text: String): Set<String> {
        val patterns = listOf(
            Regex("(?i)\\bA/C(?:\\s*#|\\s*No\\.?|\\s*number)?\\s*[:#]?\\s*([0-9*]{4,})"),
            Regex("(?i)\\b(?:account(?:\\s*no\\.?|\\s*number)?|a/c)\\s*(?:is|:)?\\s*([0-9*]{4,})"),
            Regex("(?i)\\bwallet\\s*[:#]?\\s*([0-9*]{4,})"),
            Regex("(?i)\\bbkash wallet\\s*[:#]?\\s*([0-9*]{4,})"),
            Regex("(?i)\\bto\\s+(?:your\\s+)?(?:bbl\\s+)?A/C:\\s*([0-9*]{4,})"),
            Regex("(?i)\\bfrom\\s+(?:your\\s+)?(?:bbl\\s+)?A/C:\\s*([0-9*]{4,})")
        )

        val matches = linkedSetOf<String>()
        for (pattern in patterns) {
            pattern.findAll(text).forEach { match ->
                val candidate = match.groupValues.getOrNull(1)?.trim().orEmpty()
                if (candidate.isNotBlank()) {
                    matches.add(candidate)
                }
            }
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
        return value.replace(Regex("[^A-Za-z0-9]"), "").uppercase()
    }
}

data class ParsedBankTransaction(
    val amount: Double,
    val type: String,
    val date: Long,
    val category: String,
    val note: String,
    val transactionId: String? = null,
    val accountNumbers: Set<String> = emptySet()
)

