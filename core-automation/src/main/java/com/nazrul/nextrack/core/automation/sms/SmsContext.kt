package com.nazrul.nextrack.core.automation.sms

/**
 * Pre-normalized SMS context. Fix 11: Lazy normalization to reduce allocations.
 */
data class SmsContext(
    val raw: String,
    val sender: String,
    val normalizedSender: String,
    val date: Long,
    val id: Long
) {
    /** Fix 11: Lazy normalization — only allocates when actually accessed */
    val normalized: String by lazy(LazyThreadSafetyMode.NONE) {
        raw.lowercase()
    }

    companion object {
        private val SENDER_NORMALIZE_REGEX = Regex("[^A-Za-z0-9]")

        fun from(message: SmsMessage): SmsContext = SmsContext(
            raw = message.body,
            sender = message.address,
            normalizedSender = message.address.replace(SENDER_NORMALIZE_REGEX, "").uppercase(),
            date = message.date,
            id = message.id
        )
    }
}
