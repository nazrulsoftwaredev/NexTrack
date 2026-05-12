package com.nazrul.nextrack.core.automation.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nazrul.nextrack.core.database.dao.WalletDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import timber.log.Timber
import kotlin.math.abs

@HiltWorker
class BalanceReconciliationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val walletDao: WalletDao
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val wallets = walletDao.getAllWallets().first()
            val computedBalances = walletDao.getComputedBalances().first().associateBy { it.id }

            var correctedCount = 0
            wallets.forEach { wallet ->
                val computed = computedBalances[wallet.id]?.computedBalance ?: return@forEach
                if (abs(wallet.balance - computed) > 0.01) {
                    Timber.w("Balance drift detected for wallet ${wallet.name} (id: ${wallet.id}). Current: ${wallet.balance}, Computed: $computed. Correcting...")
                    walletDao.updateWallet(wallet.copy(balance = computed))
                    correctedCount++
                }
            }

            if (correctedCount > 0) {
                Timber.i("Balance reconciliation completed. Corrected $correctedCount wallets.")
            } else {
                Timber.d("Balance reconciliation completed. No drift detected.")
            }

            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "Error during balance reconciliation")
            Result.retry()
        }
    }
}
