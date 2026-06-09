package com.nazrul.nextrack.features.debug

import android.content.Context
import android.database.Cursor
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.automation.sms.BankSmsParser
import com.nazrul.nextrack.core.automation.sms.SmsAccountMatcher
import com.nazrul.nextrack.core.automation.sms.SmsMessage
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.features.dashboard.formatToBDT
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SmsTestResult(
    val label: String,
    val smsPreview: String,
    val success: Boolean,
    val details: String
)

@HiltViewModel
class SmsDebugViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val parser: BankSmsParser,
    private val walletRepository: WalletRepository
) : ViewModel() {

    private val _results = MutableStateFlow<List<SmsTestResult>>(emptyList())
    val results: StateFlow<List<SmsTestResult>> = _results.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val testMessages = listOf(
        "Dear Sir, your A/C ***7096 credited (Cash Deposit) by Tk80,000.00 on 22-04-2026 10:58:52 AM C/B Tk85,085.00. NexusPay https://bit.ly/nexuspay",
        "Dear Sir, your A/C ***7096 debited (Cheque Withdrawal) by Tk50,000.00 on 03-05-2026 12:09:18 PM C/B Tk2,85,085.00. NexusPay https://bit.ly/nexuspay",
        "Dear Sir, your A/C ***7096 credited (Fund Transfer) by Tk52,300.00 on 11-05-2026 12:00:14 PM C/B Tk3,97,365.01. NexusPay https://bit.ly/nexuspay",
        "Dear Sir, your A/C ***7096 debited (NPSB Acc to Acc Txn) by Tk15,000.00 on 16-05-2026 01:47:13 PM C/B Tk3,82,355.01. NexusPay https://bit.ly/nexuspay",
        "Dear Sir, your A/C ***7096 debited CHARGE FOR AGENT BANKING by Tk20.00 on 10-05-2026 07:14:08 PM C/B Tk2,95,065.01. NexusPay https://bit.ly/nexuspay",
        "Tk1.00 paid through e-Commerce gateway. NetBal: Tk19.00 TxnId: 6377071962 Date:09-APR-26 05:34:12 pm. Don't share your PIN with anybody",
        "Your A/C has been credited for reversal by Tk 1.00; NetBal: Tk20.00; TxnId: 6377072122.",
        // These should be FILTERED (OTP/promo):
        "Dear Sir/Madam, your Security Code: 401614. NEVER share Code/PIN with anyone. DBBL will never ask for it. Helpline 16216",
        "<#> Dear MD. NAZRUL ISLAM, Your NexusPay Wallet PIN reset code is: 654920. Thank You. UID:rVXaKdX4hlR",
        "Congratulations! Welcome to DBBL Family. Your account no is 2701570487096. Call 16216 for any support."
    )

    fun runDbblTest() {
        viewModelScope.launch(Dispatchers.Default) {
            _isRunning.value = true
            _results.value = emptyList()

            val wallets = walletRepository.getWalletById(0) // just need list
            val allWallets = getAllWallets()
            val resultList = mutableListOf<SmsTestResult>()

            testMessages.forEachIndexed { index, body ->
                val msg = SmsMessage(id = index.toLong(), address = "16216", body = body, date = System.currentTimeMillis())
                val parsed = parser.parse(msg)
                val isOtp = index >= 7 // last 3 are OTP/info

                if (isOtp) {
                    resultList.add(SmsTestResult(
                        label = if (parsed == null) "✓ Correctly filtered" else "✗ Should be filtered!",
                        smsPreview = body.take(80),
                        success = parsed == null,
                        details = if (parsed != null) "Parsed as: ${parsed.typeString} ${parsed.amount.formatToBDT()}" else "Filtered as OTP/promo"
                    ))
                } else {
                    if (parsed != null) {
                        val wallet = SmsAccountMatcher.resolveWallet(allWallets, parsed, parser)
                        resultList.add(SmsTestResult(
                            label = "✓ Parsed: ${parsed.typeString}",
                            smsPreview = body.take(80),
                            success = true,
                            details = "Amount: ${parsed.amount.formatToBDT()} | Balance: ${parsed.balanceAfter?.formatToBDT() ?: "?"} | " +
                                    "Category: ${parsed.categoryString} | Accounts: ${parsed.accountNumbers} | " +
                                    "TxnId: ${parsed.transactionId ?: "none"} | Confidence: ${(parsed.confidence * 100).toInt()}% | " +
                                    "Wallet: ${wallet?.name ?: "NO MATCH ⚠️"}"
                        ))
                    } else {
                        resultList.add(SmsTestResult(
                            label = "✗ FAILED to parse",
                            smsPreview = body.take(80),
                            success = false,
                            details = "Parser returned null — check amount extraction or type classification"
                        ))
                    }
                }
            }

            _results.value = resultList
            _isRunning.value = false
        }
    }

    fun runInboxScan() {
        viewModelScope.launch(Dispatchers.IO) {
            _isRunning.value = true
            _results.value = emptyList()

            val allWallets = getAllWallets()
            val resultList = mutableListOf<SmsTestResult>()

            try {
                val cursor: Cursor? = context.contentResolver.query(
                    Uri.parse("content://sms/inbox"),
                    arrayOf("_id", "address", "body", "date"),
                    "address LIKE ?",
                    arrayOf("%16216%"),
                    "date DESC LIMIT 20"
                )

                cursor?.use {
                    while (it.moveToNext()) {
                        val id = it.getLong(0)
                        val address = it.getString(1) ?: "16216"
                        val body = it.getString(2) ?: continue
                        val date = it.getLong(3)

                        val msg = SmsMessage(id = id, address = address, body = body, date = date)
                        val parsed = parser.parse(msg)

                        if (parsed != null) {
                            val wallet = SmsAccountMatcher.resolveWallet(allWallets, parsed, parser)
                            resultList.add(SmsTestResult(
                                label = "✓ ${parsed.typeString} ${parsed.amount.formatToBDT()}",
                                smsPreview = body.take(80),
                                success = true,
                                details = "Cat: ${parsed.categoryString} | Bal: ${parsed.balanceAfter?.formatToBDT() ?: "?"} | Wallet: ${wallet?.name ?: "NO MATCH ⚠️"}"
                            ))
                        } else {
                            val isFiltered = parser.isOtpOrPromo(body.lowercase())
                            resultList.add(SmsTestResult(
                                label = if (isFiltered) "⊘ Filtered (OTP/promo)" else "✗ Not parsed",
                                smsPreview = body.take(80),
                                success = isFiltered, // filtered is expected for OTPs
                                details = if (isFiltered) "Correctly identified as non-transaction" else "Parser returned null — needs investigation"
                            ))
                        }
                    }
                } ?: resultList.add(SmsTestResult("⚠️ No SMS access", "", false, "Could not read inbox. Check READ_SMS permission."))

            } catch (e: Exception) {
                resultList.add(SmsTestResult("⚠️ Error", "", false, e.message ?: "Unknown error"))
            }

            _results.value = resultList
            _isRunning.value = false
        }
    }

    private suspend fun getAllWallets(): List<Wallet> {
        var wallets = emptyList<Wallet>()
        walletRepository.getAllWallets().first { wallets = it; true }
        return wallets
    }
}
