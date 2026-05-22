package com.nazrul.nextrack.features.settings.smstest

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.automation.sms.BankSmsParser
import com.nazrul.nextrack.core.automation.sms.SmsAccountMatcher
import com.nazrul.nextrack.core.automation.sms.SmsMessage
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.WalletRepository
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
    val details: String,
    val debug: String = ""
)

data class TestStats(val total: Int = 0, val passed: Int = 0, val failed: Int = 0, val filtered: Int = 0)

@HiltViewModel
class SmsTestViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val parser: BankSmsParser,
    private val walletRepository: WalletRepository
) : ViewModel() {

    private val _results = MutableStateFlow<List<SmsTestResult>>(emptyList())
    val results: StateFlow<List<SmsTestResult>> = _results.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    val stats: StateFlow<TestStats> = _results.map { list ->
        TestStats(
            total = list.size,
            passed = list.count { it.success && !it.label.startsWith("⊘") },
            failed = list.count { !it.success },
            filtered = list.count { it.success && it.label.startsWith("⊘") }
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TestStats())

    // ─── Provider Test Messages ───

    private data class TestCase(val sender: String, val body: String, val expectParsed: Boolean = true)

    private val bkashTests = listOf(
        TestCase("bKash", "Congratulations! DPS Payment of Tk 250.00 to IDLC Finance PLC is successful. Balance Tk 62.62. TrxID DEA42FUKHK at 10/05/2026 12:54"),
        TestCase("16247", "You have received Tk 500.00 from 01712345678. Fee Tk 0.00. Balance Tk 1,200.00. TrxID ABC1234567 at 20/05/2026 10:30"),
        TestCase("bKash", "Cash Out Tk 1,000.00 from 01712345678. Fee Tk 18.50. Balance Tk 200.00. TrxID XYZ9876543 at 20/05/2026 11:00"),
        TestCase("bKash", "Payment of Tk 350.00 to Merchant. Fee Tk 0.00. Balance Tk 850.00. TrxID PAY1234567 at 20/05/2026 12:00"),
        TestCase("bKash", "Send Money Tk 2,000.00 to 01898765432. Fee Tk 5.00. Balance Tk 3,000.00. TrxID SND7654321 at 20/05/2026 14:00"),
        TestCase("bKash", "Cash In Tk 5,000.00 from 01612345678. Fee Tk 0.00. Balance Tk 5,200.00. TrxID CIN1234567 at 20/05/2026 09:00"),
        TestCase("bKash", "Recharge of Tk 100.00 to 01712345678 is successful. Balance Tk 900.00. TrxID RCH1234567 at 20/05/2026 15:00")
    )

    private val nagadTests = listOf(
        TestCase("Nagad", "You have received Tk 1,500.00 from 01812345678. Fee Tk 0.00. Balance Tk 2,500.00. TrxID NAG1234567 at 20/05/2026 10:00"),
        TestCase("16167", "Cash Out Tk 3,000.00 to 01912345678. Fee Tk 22.50. Balance Tk 500.00. TrxID NAG7654321 at 20/05/2026 11:30"),
        TestCase("Nagad", "Send Money Tk 800.00 to 01712345678. Fee Tk 5.00. Balance Tk 1,700.00. TrxID NAG2345678 at 20/05/2026 13:00"),
        TestCase("Nagad", "Payment of Tk 450.00 to Shop. Fee Tk 0.00. Balance Tk 1,250.00. TrxID NAG3456789 at 20/05/2026 14:30"),
        TestCase("Nagad", "Cash In Tk 2,000.00 from 01612345678. Fee Tk 0.00. Balance Tk 3,250.00. TrxID NAG4567890 at 20/05/2026 08:00")
    )

    private val dbblTests = listOf(
        TestCase("16216", "Dear Sir, your A/C ***7096 credited (Cash Deposit) by Tk80,000.00 on 22-04-2026 10:58:52 AM C/B Tk85,085.00. NexusPay https://bit.ly/nexuspay"),
        TestCase("16216", "Dear Sir, your A/C ***7096 debited (Cheque Withdrawal) by Tk50,000.00 on 03-05-2026 12:09:18 PM C/B Tk2,85,085.00. NexusPay https://bit.ly/nexuspay"),
        TestCase("16216", "Dear Sir, your A/C ***7096 credited (Fund Transfer) by Tk52,300.00 on 11-05-2026 12:00:14 PM C/B Tk3,97,365.01. NexusPay https://bit.ly/nexuspay"),
        TestCase("16216", "Dear Sir, your A/C ***7096 debited (NPSB Acc to Acc Txn) by Tk15,000.00 on 16-05-2026 01:47:13 PM C/B Tk3,82,355.01. NexusPay https://bit.ly/nexuspay"),
        TestCase("16216", "Tk1.00 paid through e-Commerce gateway. NetBal: Tk19.00 TxnId: 6377071962 Date:09-APR-26 05:34:12 pm. Don't share your PIN with anybody"),
        TestCase("DBBL", "Tk5,000.00 withdrawn from ATM. NetBal: Tk15,000.00 TxnId: 9988776655 Date:10-MAY-26 03:00:00 pm."),
        TestCase("16216", "Your A/C has been credited for reversal by Tk 1.00; NetBal: Tk20.00; TxnId: 6377072122.")
    )

    private val bracTests = listOf(
        TestCase("BRAC-BANK", "Tk 4,350.00 has been transferred from your BBL A/C: 1**0001 to BKASH wallet: 01759681631. Available balance is Tk 279,497.51. Queries: call 16221."),
        TestCase("16221", "Tk 25,000.00 has been deposited to your BBL A/C: 1**0001. Available balance is Tk 304,497.51. Queries: call 16221."),
        TestCase("BRAC-BANK", "Tk 10,000.00 has been withdrawn from your BBL A/C: 1**0001 via ATM. Available balance is Tk 294,497.51. Queries: call 16221."),
        TestCase("ASTHA", "Your salary of Tk 85,000.00 has been credited to A/C: 1**0001. Balance Tk 379,497.51. BRAC Bank.")
    )

    private val otpAndPromoTests = listOf(
        TestCase("16216", "Dear Sir/Madam, your Security Code: 401614. NEVER share Code/PIN with anyone. DBBL will never ask for it. Helpline 16216", expectParsed = false),
        TestCase("16216", "<#> Dear MD. NAZRUL ISLAM, Your NexusPay Wallet PIN reset code is: 654920. Thank You. UID:rVXaKdX4hlR", expectParsed = false),
        TestCase("16216", "Congratulations! Welcome to DBBL Family. Your account no is 2701570487096. Call 16216 for any support.", expectParsed = false),
        TestCase("bKash", "আপনার bKash অ্যাকাউন্টে ইন্সট্যান্ট লোন পাওয়া যাচ্ছে! tinyurl.com/bkash-loan", expectParsed = false)
    )

    fun runAllTests() {
        viewModelScope.launch(Dispatchers.Default) {
            _isRunning.value = true
            _results.value = emptyList()
            val wallets = getAllWallets()
            val all = bkashTests + nagadTests + dbblTests + bracTests + otpAndPromoTests
            _results.value = all.map { testCase -> runSingleTest(testCase, wallets) }
            _isRunning.value = false
        }
    }

    fun runProviderTest(provider: String) {
        viewModelScope.launch(Dispatchers.Default) {
            _isRunning.value = true
            _results.value = emptyList()
            val wallets = getAllWallets()
            val tests = when (provider) {
                "bKash" -> bkashTests
                "Nagad" -> nagadTests
                "DBBL" -> dbblTests
                "BRAC" -> bracTests
                "OTP" -> otpAndPromoTests
                else -> emptyList()
            }
            _results.value = tests.map { testCase -> runSingleTest(testCase, wallets) }
            _isRunning.value = false
        }
    }

    fun runInboxScan() {
        viewModelScope.launch(Dispatchers.IO) {
            _isRunning.value = true
            _results.value = emptyList()
            val wallets = getAllWallets()
            val resultList = mutableListOf<SmsTestResult>()

            try {
                val cursor = context.contentResolver.query(
                    Uri.parse("content://sms/inbox"),
                    arrayOf("_id", "address", "body", "date"),
                    null, null, "date DESC LIMIT 30"
                )
                cursor?.use {
                    while (it.moveToNext()) {
                        val address = it.getString(1) ?: continue
                        val body = it.getString(2) ?: continue
                        val msg = SmsMessage(id = it.getLong(0), address = address, body = body, date = it.getLong(3))
                        val startTime = System.nanoTime()
                        val parsed = parser.parse(msg)
                        val elapsed = (System.nanoTime() - startTime) / 1_000_000.0

                        if (parsed != null) {
                            val wallet = SmsAccountMatcher.resolveWallet(wallets, parsed, parser)
                            resultList.add(SmsTestResult(
                                label = "✓ ${parsed.typeString} ${parsed.categoryString}",
                                smsPreview = body.take(90),
                                success = true,
                                details = "৳${parsed.amount} | Bal: ৳${parsed.balanceAfter ?: "?"} | Wallet: ${wallet?.name ?: "No match"}",
                                debug = "Sender: $address | TxnID: ${parsed.transactionId ?: "—"} | Accounts: ${parsed.accountNumbers.joinToString()} | Confidence: ${(parsed.confidence * 100).toInt()}% | Time: ${"%.1f".format(elapsed)}ms"
                            ))
                        } else {
                            val filtered = parser.isOtpOrPromo(body.lowercase())
                            resultList.add(SmsTestResult(
                                label = if (filtered) "⊘ Filtered" else "— Not financial",
                                smsPreview = body.take(90),
                                success = filtered,
                                details = "From: $address",
                                debug = "Filtered: $filtered | Time: ${"%.1f".format(elapsed)}ms"
                            ))
                        }
                    }
                } ?: resultList.add(SmsTestResult("⚠️ No access", "", false, "Cannot read SMS inbox", "Check READ_SMS permission in app settings"))
            } catch (e: Exception) {
                resultList.add(SmsTestResult("⚠️ Error", "", false, e.message ?: "Unknown", e.stackTraceToString().take(200)))
            }

            _results.value = resultList
            _isRunning.value = false
        }
    }

    fun testCustomSms(body: String, sender: String) {
        viewModelScope.launch(Dispatchers.Default) {
            _isRunning.value = true
            val wallets = getAllWallets()
            val msg = SmsMessage(id = 0, address = sender, body = body, date = System.currentTimeMillis())
            val startTime = System.nanoTime()
            val parsed = parser.parse(msg)
            val elapsed = (System.nanoTime() - startTime) / 1_000_000.0

            val result = if (parsed != null) {
                val wallet = SmsAccountMatcher.resolveWallet(wallets, parsed, parser)
                SmsTestResult(
                    label = "✓ ${parsed.typeString} ${parsed.categoryString}",
                    smsPreview = body.take(90),
                    success = true,
                    details = "৳${parsed.amount} | Fee: ৳${parsed.fee} | Bal: ৳${parsed.balanceAfter ?: "?"}",
                    debug = "Sender: $sender | TxnID: ${parsed.transactionId ?: "—"} | Accounts: ${parsed.accountNumbers.joinToString()} | Wallet: ${wallet?.name ?: "No match"} | Confidence: ${(parsed.confidence * 100).toInt()}% | Time: ${"%.1f".format(elapsed)}ms"
                )
            } else {
                val filtered = parser.isOtpOrPromo(body.lowercase())
                SmsTestResult(
                    label = if (filtered) "⊘ Filtered as OTP/promo" else "✗ Not recognized",
                    smsPreview = body.take(90),
                    success = false,
                    details = if (filtered) "Identified as non-transaction" else "Parser returned null",
                    debug = "Sender: $sender | isOTP: $filtered | Time: ${"%.1f".format(elapsed)}ms | Hint: ${if (!filtered) "Check if sender is in allowed list and message has amount + type keywords" else "OTP/promo keywords detected"}"
                )
            }

            _results.value = listOf(result) + _results.value
            _isRunning.value = false
        }
    }

    private fun runSingleTest(testCase: TestCase, wallets: List<Wallet>): SmsTestResult {
        val msg = SmsMessage(id = 0, address = testCase.sender, body = testCase.body, date = System.currentTimeMillis())
        val startTime = System.nanoTime()
        val parsed = parser.parse(msg)
        val elapsed = (System.nanoTime() - startTime) / 1_000_000.0

        return if (testCase.expectParsed) {
            if (parsed != null) {
                val wallet = SmsAccountMatcher.resolveWallet(wallets, parsed, parser)
                SmsTestResult(
                    label = "✓ ${parsed.typeString} ${parsed.categoryString}",
                    smsPreview = testCase.body.take(90),
                    success = true,
                    details = "৳${parsed.amount} | Bal: ৳${parsed.balanceAfter ?: "?"} | Wallet: ${wallet?.name ?: "No match"}",
                    debug = "Sender: ${testCase.sender} | TxnID: ${parsed.transactionId ?: "—"} | Accounts: ${parsed.accountNumbers.joinToString()} | Confidence: ${(parsed.confidence * 100).toInt()}% | Fee: ৳${parsed.fee} | Time: ${"%.1f".format(elapsed)}ms"
                )
            } else {
                SmsTestResult(
                    label = "✗ FAILED — expected parse",
                    smsPreview = testCase.body.take(90),
                    success = false,
                    details = "Parser returned null for a transaction message",
                    debug = "Sender: ${testCase.sender} | isOTP: ${parser.isOtpOrPromo(testCase.body.lowercase())} | Time: ${"%.1f".format(elapsed)}ms"
                )
            }
        } else {
            SmsTestResult(
                label = if (parsed == null) "⊘ Correctly filtered" else "✗ Should be filtered!",
                smsPreview = testCase.body.take(90),
                success = parsed == null,
                details = if (parsed == null) "OTP/promo correctly rejected" else "Incorrectly parsed as: ${parsed.typeString} ৳${parsed.amount}",
                debug = "Sender: ${testCase.sender} | isOTP: ${parser.isOtpOrPromo(testCase.body.lowercase())} | Time: ${"%.1f".format(elapsed)}ms"
            )
        }
    }

    private suspend fun getAllWallets(): List<Wallet> {
        var wallets = emptyList<Wallet>()
        walletRepository.getAllWallets().first { wallets = it; true }
        return wallets
    }
}
