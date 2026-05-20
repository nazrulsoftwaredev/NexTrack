package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.automation.sms.parser.BkashParser
import com.nazrul.nextrack.core.automation.sms.parser.DbblParser
import com.nazrul.nextrack.core.automation.sms.parser.BracParser
import com.nazrul.nextrack.core.automation.sms.parser.NagadParser
import com.nazrul.nextrack.core.automation.sms.parser.GenericBankParser
import com.nazrul.nextrack.core.automation.sms.parser.SmsTransactionParser
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BankSmsParser @Inject constructor(
    private val config: BankSmsConfig
) {
    // Cache: normalized sender → is allowed
    private val senderCache = ConcurrentHashMap<String, Boolean>()

    // Thread-safe LRU parse cache (Fix 1) — pure Kotlin, works in unit tests
    private val parseCache = object : LinkedHashMap<String, ParsedBankTransaction?>(500, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ParsedBankTransaction?>?) = size > 500
    }
    private val cacheLock = Any()

    companion object {
        // Fix 3: Regex in companion to avoid reallocation
        private val NORMALIZE_REGEX = Regex("[^A-Za-z0-9]")

        private val OTP_KEYWORDS = hashSetOf(
            "verification code", "otp", "security code", "pin reset code",
            "re-activation code", "binding", "do not share", "never share",
            "will expire in", "expiry:"
        )
        private val PROMO_KEYWORDS = hashSetOf(
            "ছাড়", "ডিসকাউন্ট", "ক্যাশব্যাক", "ফ্রি", "ইন্সট্যান্ট লোন",
            "ব্যালেন্স কম", "ব্যালেন্স রাখুন", "tinyurl.com", "bit.ly",
            "eid mubarak", "will be unavailable", "password will expire",
            "password has been changed", "has been registered", "has been closed",
            "service request", "ticket no", "চেকবই"
        )
        private val INFO_KEYWORDS = hashSetOf(
            "will be deducted", "will be automatically deducted",
            "if already repaid", "please ignore",
            "welcome to", "your account no is"
        )
        private val TRANSACTION_SIGNALS = hashSetOf(
            "trxid", "txnid", "payment", "paid", "deposit", "deposited", "received",
            "cash in", "cash out", "withdrawn", "withdrawal", "debited", "credited",
            "debit", "credit", "transacted", "transfer", "transferred", "dps", 
            "loan repayment", "send money", "recharge", "atm", "pos", "purchase", 
            "spent", "salary", "added", "bill pay"
        )
        private val BKASH_SENDERS = hashSetOf("BKASH", "16247")
        private val NAGAD_SENDERS = hashSetOf("NAGAD", "16167")
        private val DBBL_SENDERS = hashSetOf("DBBL", "16216")
        private val BRAC_SENDERS = hashSetOf("BRACBANK", "BRAC", "16221", "ASTHA")
    }

    fun hasAllowedSenders(): Boolean = config.hasAllowedSenders()

    fun parse(message: SmsMessage): ParsedBankTransaction? {
        val context = SmsContext.from(message)

        // Fast sender check with cache
        if (!isAllowedSender(context.normalizedSender)) return null

        // Fix 2: Stable fingerprint cache key (sender + date + body)
        val cacheKey = "${context.sender}|${context.date}|${context.raw}".hashCode().toString()

        // Fix 1: Thread-safe cache access
        synchronized(cacheLock) {
            if (parseCache.containsKey(cacheKey)) return parseCache[cacheKey]
        }

        // Spam/OTP filter
        if (isOtpOrPromo(context.normalized)) {
            synchronized(cacheLock) { parseCache[cacheKey] = null }
            return null
        }

        // Route to sender-specific parser
        val result = resolveParser(context.normalizedSender).parse(context)
        synchronized(cacheLock) { parseCache[cacheKey] = result }
        return result
    }

    private fun resolveParser(normalizedSender: String): SmsTransactionParser = when {
        BKASH_SENDERS.any { normalizedSender.contains(it) } -> BkashParser
        NAGAD_SENDERS.any { normalizedSender.contains(it) } -> NagadParser
        DBBL_SENDERS.any { normalizedSender.contains(it) } -> DbblParser
        BRAC_SENDERS.any { normalizedSender.contains(it) } -> BracParser
        else -> GenericBankParser
    }

    private fun isAllowedSender(normalizedSender: String): Boolean {
        return senderCache.getOrPut(normalizedSender) {
            config.getAllowedSenders().any { allowed ->
                normalizedSender.contains(allowed.replace(NORMALIZE_REGEX, "").uppercase())
            }
        }
    }

    fun isOtpOrPromo(normalized: String): Boolean {
        // If message has clear transaction signals, don't filter it as OTP/promo
        val hasTransactionData = TRANSACTION_SIGNALS.any { normalized.contains(it) }
        if (hasTransactionData && OTP_KEYWORDS.any { normalized.contains(it) }) return false
        if (OTP_KEYWORDS.any { normalized.contains(it) }) return true
        if (PROMO_KEYWORDS.any { normalized.contains(it) }) return true
        if (INFO_KEYWORDS.any { normalized.contains(it) }) return true
        if (!hasTransactionData && normalized.any { it.code in 0x0980..0x09FF }) return true
        return false
    }

    fun isBkashSender(sender: String): Boolean {
        val normalized = sender.replace(NORMALIZE_REGEX, "").uppercase()
        return BKASH_SENDERS.any { normalized.contains(it) }
    }

    fun isBankSms(message: SmsMessage): Boolean {
        if (!config.hasAllowedSenders()) return false
        val normalized = message.address.replace(NORMALIZE_REGEX, "").uppercase()
        return isAllowedSender(normalized)
    }
}

/**
 * Optimized parsed result with paisa-based amounts and confidence scoring.
 */
data class ParsedBankTransaction(
    val amountInPaisa: Long,
    val feeInPaisa: Long = 0L,
    val balanceAfterInPaisa: Long? = null,
    val type: SmsTransactionType,
    val category: SmsTransactionCategory,
    val note: String,
    val sender: String,
    val date: Long,
    val transactionId: String? = null,
    val accountNumbers: Set<String> = emptySet(),
    val confidence: Float = 0.5f
) {
    /** Amount in BDT (Double) for backward compatibility with existing Transaction model */
    val amount: Double get() = amountInPaisa / 100.0
    val fee: Double get() = feeInPaisa / 100.0
    val balanceAfter: Double? get() = balanceAfterInPaisa?.let { it / 100.0 }
    val typeString: String get() = type.displayName
    val categoryString: String get() = category.displayName

    /** Fix 12: SHA-256 fingerprint for production-safe dedup */
    val fingerprint: String by lazy {
        val input = "$sender|$amountInPaisa|${date / 60000}|${transactionId.orEmpty()}|$note"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        digest.joinToString("") { "%02x".format(it) }
    }
}
