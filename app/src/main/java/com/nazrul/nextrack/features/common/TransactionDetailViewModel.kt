package com.nazrul.nextrack.features.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.repository.NetworkRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val networkRepository: NetworkRepository
) : ViewModel() {

    private val _wallet = MutableStateFlow<Wallet?>(null)
    val wallet = _wallet.asStateFlow()

    private val _networkEntity = MutableStateFlow<NetworkEntity?>(null)
    val networkEntity = _networkEntity.asStateFlow()

    fun loadDetails(walletId: Long, networkEntityId: Long?) {
        viewModelScope.launch {
            _wallet.value = walletRepository.getWalletById(walletId)
            _networkEntity.value = networkEntityId?.let { networkRepository.getEntityById(it) }
        }
    }
}
