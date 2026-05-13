package com.nazrul.nextrack.features.wallet.data

data class WalletFilter(
    val query: String = "",
    val categories: Set<String> = emptySet(),
    val startDate: Long? = null,
    val endDate: Long? = null,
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
