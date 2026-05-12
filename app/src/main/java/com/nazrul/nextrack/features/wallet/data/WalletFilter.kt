package com.nazrul.nextrack.features.wallet.data

data class WalletFilter(
    val query: String = "",
    val categories: Set<String> = emptySet(),
    val dateRange: DateRange? = null,
    val transactionTypes: Set<String> = emptySet(),
    val walletIds: Set<Long> = emptySet(),
    val minAmount: Double? = null,
    val maxAmount: Double? = null,
    val sortType: WalletSortType = WalletSortType.NEWEST,
    val viewType: TransactionViewType = TransactionViewType.ALL
)

enum class WalletSortType {
    NEWEST,
    OLDEST,
    HIGHEST_AMOUNT,
    LOWEST_AMOUNT
}

enum class TransactionViewType {
    ALL,
    INCOME,
    EXPENSE,
    TRANSFER
}

data class DateRange(
    val start: Long,
    val end: Long,
    val label: String
)
