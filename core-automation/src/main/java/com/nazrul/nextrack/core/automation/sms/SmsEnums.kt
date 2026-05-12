package com.nazrul.nextrack.core.automation.sms

enum class SmsTransactionType(val displayName: String) {
    INCOME("Income"),
    EXPENSE("Expense");

    companion object {
        fun fromString(value: String): SmsTransactionType? = when (value.lowercase()) {
            "income" -> INCOME
            "expense" -> EXPENSE
            else -> null
        }
    }
}

enum class SmsTransactionCategory(val displayName: String) {
    SEND_MONEY("Send Money"),
    CASH_IN("Cash In"),
    CASH_OUT("Cash Out"),
    PAYMENT("Payment"),
    RECHARGE("Recharge"),
    SALARY("Salary"),
    REFUND("Refund"),
    TRANSFER("Transfer"),
    WITHDRAWAL("Withdrawal"),
    DEPOSIT("Deposit"),
    PURCHASE("Purchase"),
    LOAN_REPAYMENT("Loan Repayment"),
    LOAN_RECEIVED("Loan Received"),
    CASHBACK("Cashback"),
    ADD_MONEY("Add Money"),
    RECEIVE_MONEY("Receive Money"),
    DPS("DPS"),
    TRANSACTION("Transaction")
}
