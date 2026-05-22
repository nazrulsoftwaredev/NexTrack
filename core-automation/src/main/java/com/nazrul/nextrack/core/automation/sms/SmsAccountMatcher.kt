package com.nazrul.nextrack.core.automation.sms

import com.nazrul.nextrack.core.domain.model.Wallet

@Suppress("unused")
object SmsAccountMatcher {

    val BKASH_WALLET_TYPES = setOf("bkash", "mobile banking", "mobile wallet", "bkash personal", "bkash merchant")
    val NAGAD_WALLET_TYPES = setOf("nagad", "nagad personal", "nagad merchant")
    val BANK_WALLET_TYPES = setOf("bank", "savings", "current", "bank account", "dbbl", "dutch bangla", "dutch-bangla")

    private val DBBL_SENDERS = setOf("DBBL", "16216")

    /**
     * Selects the best wallet for a parsed transaction.
     * - For bKash SMS (no account number, identified by sender): matches wallets with bKash-type
     * - For Nagad SMS: matches wallets with Nagad-type
     * - For bank SMS (has account number): matches by last digits, falls back to type match
     * Returns null if no matching wallet found (transaction should be skipped).
     */
    fun resolveWallet(wallets: List<Wallet>, parsed: ParsedBankTransaction, parser: BankSmsParser): Wallet? {
        // bKash: sender-based matching
        if (parser.isBkashSender(parsed.sender) && parsed.accountNumbers.isEmpty()) {
            return wallets.firstOrNull { it.type.lowercase() in BKASH_WALLET_TYPES }
        }
        // Nagad: sender-based matching
        if (isNagadSender(parsed.sender) && parsed.accountNumbers.isEmpty()) {
            return wallets.firstOrNull { it.type.lowercase() in NAGAD_WALLET_TYPES }
        }
        // Bank: account-number-based matching first
        if (parsed.accountNumbers.isNotEmpty()) {
            val matched = selectBestWallet(wallets, parsed.accountNumbers)
            if (matched != null) return matched
        }
        // Fallback: match by sender → wallet type (DBBL sender → bank-type wallet)
        if (isDbblSender(parsed.sender)) {
            // Prefer wallet with DBBL/Dutch Bangla in name
            val dbblWallet = wallets.firstOrNull { it.name.lowercase().let { n -> n.contains("dbbl") || n.contains("dutch") } }
            if (dbblWallet != null) return dbblWallet
            return wallets.firstOrNull { it.type.lowercase() in BANK_WALLET_TYPES }
                ?: wallets.firstOrNull { it.name.lowercase().contains("bank") }
        }
        // BRAC sender fallback
        if (isBracSender(parsed.sender)) {
            val bracWallet = wallets.firstOrNull { it.name.lowercase().let { n -> n.contains("brac") || n.contains("astha") } }
            if (bracWallet != null) return bracWallet
        }
        return null
    }

    private fun isBracSender(sender: String): Boolean {
        val normalized = sender.replace(Regex("[^A-Za-z0-9]"), "").uppercase()
        return normalized.contains("BRAC") || normalized.contains("16221") || normalized.contains("ASTHA")
    }

    private fun isDbblSender(sender: String): Boolean {
        val normalized = sender.replace(Regex("[^A-Za-z0-9]"), "").uppercase()
        return DBBL_SENDERS.any { normalized.contains(it) }
    }

    private fun isNagadSender(sender: String): Boolean {
        val normalized = sender.replace(Regex("[^A-Za-z0-9]"), "").uppercase()
        return normalized.contains("NAGAD") || normalized.contains("16167")
    }

    fun selectBestWallet(wallets: List<Wallet>, accountNumbers: Set<String>): Wallet? {
        if (wallets.isEmpty() || accountNumbers.isEmpty()) {
            return null
        }

        var bestWallet: Wallet? = null
        var bestScore = 0

        for (wallet in wallets) {
            val walletScore = accountNumbers.maxOf { candidate ->
                score(wallet.accountNumber, candidate)
            }
            if (walletScore > bestScore) {
                bestScore = walletScore
                bestWallet = wallet
            }
        }

        return bestWallet
    }

    fun matches(walletAccountNumber: String?, accountNumbers: Set<String>): Boolean {
        return selectBestScore(walletAccountNumber, accountNumbers) > 0
    }

    fun selectBestScore(walletAccountNumber: String?, accountNumbers: Set<String>): Int {
        if (walletAccountNumber.isNullOrBlank() || accountNumbers.isEmpty()) {
            return 0
        }
        return accountNumbers.maxOf { candidate -> score(walletAccountNumber, candidate) }
    }

    fun score(walletAccountNumber: String?, candidateAccountNumber: String): Int {
        if (walletAccountNumber.isNullOrBlank()) {
            return 0
        }

        val wallet = AccountPattern.from(walletAccountNumber)
        val candidate = AccountPattern.from(candidateAccountNumber)

        if (wallet.digits.isBlank() || candidate.digits.isBlank()) {
            return 0
        }

        // 1. Exact match (High score)
        if (wallet.digits == candidate.digits && !wallet.masked && !candidate.masked) {
            return 10
        }

        // 2. Suffix match for unmasked numbers (Common: SMS has last 4, Wallet has full)
        if (!wallet.masked && !candidate.masked) {
            if (candidate.digits.length >= 4 && wallet.digits.endsWith(candidate.digits)) {
                return 8
            }
            if (wallet.digits.length >= 4 && candidate.digits.endsWith(wallet.digits)) {
                return 8
            }
        }

        // 3. Masked matching (e.g. A/C **1234)
        val isAnyMasked = wallet.masked || candidate.masked
        if (isAnyMasked) {
            // If both are masked, compare their visible parts
            if (wallet.masked && candidate.masked) {
                if (wallet.suffix.isNotBlank() && wallet.suffix == candidate.suffix) return 7
                if (wallet.prefix.isNotBlank() && wallet.prefix == candidate.prefix) return 5
                return 0
            }

            val masked = if (wallet.masked) wallet else candidate
            val full = if (wallet.masked) candidate else wallet

            val suffixOk = masked.suffix.isNotBlank() && full.digits.endsWith(masked.suffix)
            val prefixOk = masked.prefix.isNotBlank() && full.digits.startsWith(masked.prefix)

            if (suffixOk && prefixOk) return 9
            if (suffixOk) return 8
            if (prefixOk) return 6
        }

        return 0
    }

    private data class AccountPattern(
        val digits: String,
        val masked: Boolean,
        val prefix: String,
        val suffix: String
    ) {
        companion object {
            fun from(raw: String): AccountPattern {
                val trimmed = raw.trim()
                val digits = trimmed.filter(Char::isDigit)
                val masked = trimmed.contains('*')
                if (!masked) {
                    return AccountPattern(
                        digits = digits,
                        masked = false,
                        prefix = digits,
                        suffix = digits
                    )
                }

                // Extract visible prefix (digits before the first star)
                val prefix = trimmed.substringBefore('*').filter { it.isDigit() }
                // Extract visible suffix (digits after the last star)
                val suffix = trimmed.substringAfterLast('*').filter { it.isDigit() }

                return AccountPattern(
                    digits = digits,
                    masked = true,
                    prefix = prefix,
                    suffix = suffix
                )
            }
        }
    }
}


