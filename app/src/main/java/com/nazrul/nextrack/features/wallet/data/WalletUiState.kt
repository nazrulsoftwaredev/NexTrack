package com.nazrul.nextrack.features.wallet.data

import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet

data class WalletUiState(
    val wallets: List<Wallet> = emptyList(),
    val selectedWallet: Wallet? = null,
    val totalBalance: Double = 0.0,
    val recentTransactions: List<Transaction> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)
