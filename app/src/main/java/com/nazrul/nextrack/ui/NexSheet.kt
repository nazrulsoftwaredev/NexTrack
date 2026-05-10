package com.nazrul.nextrack.ui

sealed interface NexSheet {
    data object None : NexSheet
    data class AddTransaction(val type: String) : NexSheet
    data class AddWork(val date: Long) : NexSheet
    data object AddDue : NexSheet
    data object AddWallet : NexSheet
    data object AddNetwork : NexSheet
    data object QuickTransfer : NexSheet
}
