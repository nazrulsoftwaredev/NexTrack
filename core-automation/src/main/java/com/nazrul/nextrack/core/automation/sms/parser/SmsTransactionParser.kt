package com.nazrul.nextrack.core.automation.sms.parser

import com.nazrul.nextrack.core.automation.sms.ParsedBankTransaction
import com.nazrul.nextrack.core.automation.sms.SmsContext
import com.nazrul.nextrack.core.automation.sms.SmsTransactionCategory
import com.nazrul.nextrack.core.automation.sms.SmsTransactionType

/**
 * Interface for sender-specific SMS parsers.
 */
interface SmsTransactionParser {
    fun parse(context: SmsContext): ParsedBankTransaction?
}

/**
 * Fix 16: Manual money parser to avoid floating point entirely.
 * Parses "1,234.56" → 123456 paisa without intermediate Double.
 */
object MoneyParser {
    fun toPaisa(value: String): Long? {
        val cleaned = value.replace(",", "").trim()
        if (cleaned.isEmpty()) return null
        val dotIndex = cleaned.indexOf('.')
        return if (dotIndex < 0) {
            cleaned.toLongOrNull()?.times(100)
        } else {
            val intPart = cleaned.substring(0, dotIndex).toLongOrNull() ?: return null
            val fracStr = cleaned.substring(dotIndex + 1).take(2).padEnd(2, '0')
            val fracPart = fracStr.toLongOrNull() ?: return null
            intPart * 100 + fracPart
        }
    }
}

/**
 * Shared regex extractors used by all parsers.
 */
object SmsExtractors {
    val AMOUNT_PATTERNS = listOf(
        Regex("(?:BDT|Tk\\.?|Amt|Amount|Sum)[:\\s]*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE),
        Regex("([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*(?:BDT|Tk\\.?)", RegexOption.IGNORE_CASE)
    )
    val TXN_ID_PATTERN = Regex("(?:TrxID|TxnId|Ref)[:\\s]*([A-Za-z0-9-]+)", RegexOption.IGNORE_CASE)
    val BALANCE_PATTERN = Regex("(?:(?:Available|New)?\\s*Balance|NetBal|Net\\s*Bal)(?:\\s+is)?[:\\s]*(?:Tk\\.?)?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)
    val FEE_PATTERN = Regex("(?:Fee|Charge)\\s*(?:Tk\\.?)?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)
    val PHONE_PATTERN = Regex("\\b(01[3-9]\\d{8})\\b")
    val ACCOUNT_PATTERNS = listOf(
        Regex("A/C\\.?\\s*(?:#|No\\.?|number)?\\s*[:#]?\\s*([0-9*][0-9.*-]{3,})", RegexOption.IGNORE_CASE),
        Regex("(?:account(?:\\s*no\\.?)?|a/c)\\s*(?:is|:)?\\s*([0-9*][0-9.*-]{3,})", RegexOption.IGNORE_CASE),
        Regex("(?:wallet|rocket|nexuspay|instrument)\\s*(?:a/c)?[:#]?\\s*([0-9*][0-9.*-]{3,})", RegexOption.IGNORE_CASE)
    )
    val CARD_PATTERN = Regex("card#\\*{0,3}(\\d{4})", RegexOption.IGNORE_CASE)

    /** Fix 16: Uses MoneyParser to avoid floating point */
    fun extractAmount(raw: String): Long? {
        for (pattern in AMOUNT_PATTERNS) {
            val match = pattern.find(raw) ?: continue
            return MoneyParser.toPaisa(match.groupValues[1]) ?: continue
        }
        return null
    }

    fun extractTxnId(raw: String): String? =
        TXN_ID_PATTERN.find(raw)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }

    fun extractBalance(raw: String): Long? {
        val match = BALANCE_PATTERN.find(raw) ?: return null
        return MoneyParser.toPaisa(match.groupValues[1])
    }

    fun extractFee(raw: String): Long {
        val match = FEE_PATTERN.find(raw) ?: return 0L
        return MoneyParser.toPaisa(match.groupValues[1]) ?: 0L
    }

    fun extractPhone(raw: String): String? = PHONE_PATTERN.find(raw)?.value

    fun extractAccounts(raw: String): Set<String> {
        val matches = linkedSetOf<String>()
        for (pattern in ACCOUNT_PATTERNS) {
            pattern.findAll(raw).forEach { m ->
                m.groupValues.getOrNull(1)?.trim()?.trimEnd('.', ',')?.takeIf { it.isNotBlank() }?.let { matches.add(it) }
            }
        }
        CARD_PATTERN.findAll(raw).forEach { m ->
            m.groupValues.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }?.let { matches.add(it) }
        }
        return matches
    }
}

/**
 * Fix 9: Dynamic confidence scoring helper.
 */
object ConfidenceScorer {
    fun compute(
        amountFound: Boolean,
        txnIdFound: Boolean,
        accountFound: Boolean,
        senderSpecificParser: Boolean,
        balanceFound: Boolean = false
    ): Float {
        var confidence = 0.3f
        if (amountFound) confidence += 0.25f
        if (txnIdFound) confidence += 0.2f
        if (accountFound) confidence += 0.1f
        if (senderSpecificParser) confidence += 0.1f
        if (balanceFound) confidence += 0.05f
        return confidence.coerceAtMost(1.0f)
    }
}

/**
 * Fix 4: Precomputed category keyword signal map for bKash.
 */
object BkashParser : SmsTransactionParser {
    // Fix 4: Precomputed category keywords
    private val CATEGORY_KEYWORDS = arrayOf(
        SmsTransactionCategory.SEND_MONEY to arrayOf("send money"),
        SmsTransactionCategory.CASH_IN to arrayOf("cash in"),
        SmsTransactionCategory.CASH_OUT to arrayOf("cash out"),
        SmsTransactionCategory.PAYMENT to arrayOf("payment"),
        SmsTransactionCategory.RECHARGE to arrayOf("recharge"),
        SmsTransactionCategory.CASHBACK to arrayOf("cashback"),
        SmsTransactionCategory.DPS to arrayOf("dps payment"),
        SmsTransactionCategory.LOAN_REPAYMENT to arrayOf("loan repayment", "digital loan repayment"),
        SmsTransactionCategory.RECEIVE_MONEY to arrayOf("received")
    )

    private val INCOME_SIGNALS = arrayOf("cash in", "received", "cashback")
    private val EXPENSE_SIGNALS = arrayOf("send money", "cash out", "payment", "recharge", "dps payment", "repayment")

    override fun parse(context: SmsContext): ParsedBankTransaction? {
        val amount = SmsExtractors.extractAmount(context.raw) ?: return null
        val type = classifyType(context.normalized) ?: return null
        val category = classifyCategory(context.normalized)
        val txnId = SmsExtractors.extractTxnId(context.raw)
        val accounts = SmsExtractors.extractAccounts(context.raw)
        val balance = SmsExtractors.extractBalance(context.raw)

        return ParsedBankTransaction(
            amountInPaisa = amount,
            feeInPaisa = SmsExtractors.extractFee(context.raw),
            balanceAfterInPaisa = balance,
            type = type,
            category = category,
            note = buildNote(context, category),
            sender = context.sender,
            date = context.date,
            transactionId = txnId,
            accountNumbers = accounts,
            confidence = ConfidenceScorer.compute(
                amountFound = true,
                txnIdFound = txnId != null,
                accountFound = accounts.isNotEmpty(),
                senderSpecificParser = true,
                balanceFound = balance != null
            )
        )
    }

    private fun classifyType(normalized: String): SmsTransactionType? = when {
        EXPENSE_SIGNALS.any { normalized.contains(it) } -> SmsTransactionType.EXPENSE
        INCOME_SIGNALS.any { normalized.contains(it) } -> SmsTransactionType.INCOME
        else -> null
    }

    private fun classifyCategory(normalized: String): SmsTransactionCategory {
        for ((category, keywords) in CATEGORY_KEYWORDS) {
            if (keywords.any { normalized.contains(it) }) return category
        }
        return SmsTransactionCategory.TRANSACTION
    }

    private fun buildNote(context: SmsContext, category: SmsTransactionCategory): String {
        val phone = SmsExtractors.extractPhone(context.raw)
        return when (category) {
            SmsTransactionCategory.SEND_MONEY -> phone?.let { "To $it" } ?: ""
            SmsTransactionCategory.RECEIVE_MONEY, SmsTransactionCategory.CASH_IN -> phone?.let { "From $it" } ?: ""
            SmsTransactionCategory.CASH_OUT -> phone?.let { "To $it" } ?: ""
            SmsTransactionCategory.RECHARGE -> phone?.let { "For $it" } ?: ""
            else -> ""
        }
    }
}

/**
 * Fix 14: Nagad-specific parser.
 */
object NagadParser : SmsTransactionParser {
    private val INCOME_SIGNALS = arrayOf("cash in", "received", "added")
    private val EXPENSE_SIGNALS = arrayOf("send money", "cash out", "payment", "recharge")

    private val CATEGORY_KEYWORDS = arrayOf(
        SmsTransactionCategory.SEND_MONEY to arrayOf("send money"),
        SmsTransactionCategory.CASH_IN to arrayOf("cash in"),
        SmsTransactionCategory.CASH_OUT to arrayOf("cash out"),
        SmsTransactionCategory.PAYMENT to arrayOf("payment"),
        SmsTransactionCategory.RECHARGE to arrayOf("recharge"),
        SmsTransactionCategory.ADD_MONEY to arrayOf("added"),
        SmsTransactionCategory.RECEIVE_MONEY to arrayOf("received")
    )

    override fun parse(context: SmsContext): ParsedBankTransaction? {
        val amount = SmsExtractors.extractAmount(context.raw) ?: return null
        val type = classifyType(context.normalized) ?: return null
        val category = classifyCategory(context.normalized)
        val txnId = SmsExtractors.extractTxnId(context.raw)
        val accounts = SmsExtractors.extractAccounts(context.raw)
        val balance = SmsExtractors.extractBalance(context.raw)

        return ParsedBankTransaction(
            amountInPaisa = amount,
            feeInPaisa = SmsExtractors.extractFee(context.raw),
            balanceAfterInPaisa = balance,
            type = type,
            category = category,
            note = SmsExtractors.extractPhone(context.raw)?.let { "Phone: $it" } ?: "",
            sender = context.sender,
            date = context.date,
            transactionId = txnId,
            accountNumbers = accounts,
            confidence = ConfidenceScorer.compute(
                amountFound = true,
                txnIdFound = txnId != null,
                accountFound = accounts.isNotEmpty(),
                senderSpecificParser = true,
                balanceFound = balance != null
            )
        )
    }

    private fun classifyType(normalized: String): SmsTransactionType? = when {
        EXPENSE_SIGNALS.any { normalized.contains(it) } -> SmsTransactionType.EXPENSE
        INCOME_SIGNALS.any { normalized.contains(it) } -> SmsTransactionType.INCOME
        else -> null
    }

    private fun classifyCategory(normalized: String): SmsTransactionCategory {
        for ((category, keywords) in CATEGORY_KEYWORDS) {
            if (keywords.any { normalized.contains(it) }) return category
        }
        return SmsTransactionCategory.TRANSACTION
    }
}

/**
 * Fix 14: DBBL-specific parser.
 */
object DbblParser : SmsTransactionParser {
    private val INCOME_SIGNALS = arrayOf("credit", "credited", "deposit", "deposited", "received", "salary", "cash in", "added")
    private val EXPENSE_SIGNALS = arrayOf("debit", "debited", "paid", "withdrawn", "withdrawal", "purchase", "transferred", "e-commerce", "cash out", "payment", "recharge", "bill pay", "cheque withdrawal")

    private val CATEGORY_KEYWORDS = arrayOf(
        SmsTransactionCategory.SALARY to arrayOf("salary"),
        SmsTransactionCategory.WITHDRAWAL to arrayOf("withdrawal", "withdrawn", "atm", "cheque withdrawal"),
        SmsTransactionCategory.DEPOSIT to arrayOf("deposit", "deposited"),
        SmsTransactionCategory.PURCHASE to arrayOf("purchase", "e-commerce", "pos"),
        SmsTransactionCategory.TRANSFER to arrayOf("transfer", "transferred"),
        SmsTransactionCategory.PAYMENT to arrayOf("paid", "payment", "bill pay"),
        SmsTransactionCategory.CASH_IN to arrayOf("cash in"),
        SmsTransactionCategory.CASH_OUT to arrayOf("cash out"),
        SmsTransactionCategory.RECHARGE to arrayOf("recharge")
    )

    // DBBL uses "C/B" or "NetBal:" for balance
    private val DBBL_BALANCE_PATTERN = Regex("(?:C/B|NetBal|Net\\s*Bal|Balance)[:\\s]*(?:Tk\\.?)?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)
    // DBBL account pattern: A/C **1234 or A/C No. 1234567890 or NexusPay 1234
    private val DBBL_ACCOUNT_PATTERN = Regex("(?:A/C|NexusPay|Rocket|Instrument)[^0-9*]*([0-9*][0-9.*-]{3,})", RegexOption.IGNORE_CASE)

    override fun parse(context: SmsContext): ParsedBankTransaction? {
        val amount = SmsExtractors.extractAmount(context.raw) ?: return null
        val type = classifyType(context.normalized) ?: return null
        val category = classifyCategory(context.normalized)
        val txnId = SmsExtractors.extractTxnId(context.raw)
        val accounts = extractDbblAccounts(context.raw)
        val balance = extractDbblBalance(context.raw)

        return ParsedBankTransaction(
            amountInPaisa = amount,
            feeInPaisa = SmsExtractors.extractFee(context.raw),
            balanceAfterInPaisa = balance,
            type = type,
            category = category,
            note = "",
            sender = context.sender,
            date = context.date,
            transactionId = txnId,
            accountNumbers = accounts,
            confidence = ConfidenceScorer.compute(
                amountFound = true,
                txnIdFound = txnId != null,
                accountFound = accounts.isNotEmpty(),
                senderSpecificParser = true,
                balanceFound = balance != null
            )
        )
    }

    private fun extractDbblBalance(raw: String): Long? {
        val match = DBBL_BALANCE_PATTERN.find(raw) ?: return SmsExtractors.extractBalance(raw)
        return MoneyParser.toPaisa(match.groupValues[1])
    }

    private fun extractDbblAccounts(raw: String): Set<String> {
        val accounts = SmsExtractors.extractAccounts(raw).toMutableSet()
        DBBL_ACCOUNT_PATTERN.findAll(raw).forEach { m ->
            m.groupValues.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }?.let { accounts.add(it) }
        }
        return accounts
    }

    private fun classifyType(normalized: String): SmsTransactionType? = when {
        EXPENSE_SIGNALS.any { normalized.contains(it) } -> SmsTransactionType.EXPENSE
        INCOME_SIGNALS.any { normalized.contains(it) } -> SmsTransactionType.INCOME
        else -> null
    }

    private fun classifyCategory(normalized: String): SmsTransactionCategory {
        for ((category, keywords) in CATEGORY_KEYWORDS) {
            if (keywords.any { normalized.contains(it) }) return category
        }
        return SmsTransactionCategory.TRANSACTION
    }
}

/**
 * Fix 14: BRAC Bank-specific parser.
 */
object BracParser : SmsTransactionParser {
    private val INCOME_SIGNALS = arrayOf("credit", "credited", "deposit", "deposited", "received", "salary")
    private val EXPENSE_SIGNALS = arrayOf("debit", "debited", "transferred", "withdrawn", "purchase", "paid")

    private val CATEGORY_KEYWORDS = arrayOf(
        SmsTransactionCategory.SALARY to arrayOf("salary"),
        SmsTransactionCategory.TRANSFER to arrayOf("transfer", "transferred"),
        SmsTransactionCategory.WITHDRAWAL to arrayOf("withdrawal", "withdrawn"),
        SmsTransactionCategory.DEPOSIT to arrayOf("deposit", "deposited"),
        SmsTransactionCategory.PURCHASE to arrayOf("purchase"),
        SmsTransactionCategory.PAYMENT to arrayOf("paid", "payment")
    )

    override fun parse(context: SmsContext): ParsedBankTransaction? {
        val amount = SmsExtractors.extractAmount(context.raw) ?: return null
        val type = classifyType(context.normalized) ?: return null
        val category = classifyCategory(context.normalized)
        val txnId = SmsExtractors.extractTxnId(context.raw)
        val accounts = SmsExtractors.extractAccounts(context.raw)
        val balance = SmsExtractors.extractBalance(context.raw)

        return ParsedBankTransaction(
            amountInPaisa = amount,
            feeInPaisa = SmsExtractors.extractFee(context.raw),
            balanceAfterInPaisa = balance,
            type = type,
            category = category,
            note = "",
            sender = context.sender,
            date = context.date,
            transactionId = txnId,
            accountNumbers = accounts,
            confidence = ConfidenceScorer.compute(
                amountFound = true,
                txnIdFound = txnId != null,
                accountFound = accounts.isNotEmpty(),
                senderSpecificParser = true,
                balanceFound = balance != null
            )
        )
    }

    private fun classifyType(normalized: String): SmsTransactionType? = when {
        EXPENSE_SIGNALS.any { normalized.contains(it) } -> SmsTransactionType.EXPENSE
        INCOME_SIGNALS.any { normalized.contains(it) } -> SmsTransactionType.INCOME
        else -> null
    }

    private fun classifyCategory(normalized: String): SmsTransactionCategory {
        for ((category, keywords) in CATEGORY_KEYWORDS) {
            if (keywords.any { normalized.contains(it) }) return category
        }
        return SmsTransactionCategory.TRANSACTION
    }
}

/**
 * Generic bank parser for other banks. Uses Fix 4 precomputed category map.
 */
object GenericBankParser : SmsTransactionParser {
    private val INCOME_SIGNALS = arrayOf("credit", "credited", "deposit", "deposited", "received", "added", "salary", "cashback", "reversal", "returned", "refunded")
    private val EXPENSE_SIGNALS = arrayOf("debit", "debited", "withdrawn", "withdrawal", "purchase", "spent", "paid", "payment", "sent", "transfer", "transferred", "deducted")

    private val CATEGORY_KEYWORDS = arrayOf(
        SmsTransactionCategory.SALARY to arrayOf("salary"),
        SmsTransactionCategory.WITHDRAWAL to arrayOf("withdrawal", "withdrawn"),
        SmsTransactionCategory.DEPOSIT to arrayOf("deposit", "deposited"),
        SmsTransactionCategory.PURCHASE to arrayOf("purchase"),
        SmsTransactionCategory.TRANSFER to arrayOf("transfer"),
        SmsTransactionCategory.REFUND to arrayOf("refund", "reversal")
    )

    override fun parse(context: SmsContext): ParsedBankTransaction? {
        val amount = SmsExtractors.extractAmount(context.raw) ?: return null
        val type = classifyType(context.normalized) ?: return null
        val category = classifyCategory(context.normalized)
        val txnId = SmsExtractors.extractTxnId(context.raw)
        val accounts = SmsExtractors.extractAccounts(context.raw)
        val balance = SmsExtractors.extractBalance(context.raw)

        return ParsedBankTransaction(
            amountInPaisa = amount,
            feeInPaisa = SmsExtractors.extractFee(context.raw),
            balanceAfterInPaisa = balance,
            type = type,
            category = category,
            note = "",
            sender = context.sender,
            date = context.date,
            transactionId = txnId,
            accountNumbers = accounts,
            confidence = ConfidenceScorer.compute(
                amountFound = true,
                txnIdFound = txnId != null,
                accountFound = accounts.isNotEmpty(),
                senderSpecificParser = false,
                balanceFound = balance != null
            )
        )
    }

    private fun classifyType(normalized: String): SmsTransactionType? = when {
        EXPENSE_SIGNALS.any { normalized.contains(it) } -> SmsTransactionType.EXPENSE
        INCOME_SIGNALS.any { normalized.contains(it) } -> SmsTransactionType.INCOME
        else -> null
    }

    private fun classifyCategory(normalized: String): SmsTransactionCategory {
        for ((category, keywords) in CATEGORY_KEYWORDS) {
            if (keywords.any { normalized.contains(it) }) return category
        }
        return SmsTransactionCategory.TRANSACTION
    }
}
