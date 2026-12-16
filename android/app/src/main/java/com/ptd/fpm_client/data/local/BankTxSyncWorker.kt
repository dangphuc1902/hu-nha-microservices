package com.ptd.fpm_client.data.local

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ptd.fpm_client.data.local.entities.PendingBankTx
import com.ptd.fpm_client.di.NetworkModule
import kotlinx.coroutines.flow.first
import java.math.BigDecimal
import java.util.concurrent.TimeUnit

/**
 * Muc 3: gui lai cac giao dich ngan hang chua len duoc may chu. Chay khi co mang, lui dan thoi gian giua cac lan.
 * Mot giao dich that bai qua MAX_ATTEMPTS lan (vd. may chu tu choi) thi bo, tranh ket hang doi mai.
 */
class BankTxSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val dao = AppDatabase.getDatabase(applicationContext).pendingBankTxDao()
        val userId = TokenManager(applicationContext).getUserId().first()?.toLongOrNull()
            ?: return Result.success() // chua dang nhap: giu hang doi, lan dang nhap sau se gui
        NetworkModule.initialize(applicationContext)

        var failed = false
        for (item in dao.oldest()) {
            NetworkModule.remoteRepository.receiveBankNotification(userId, item.toParsed())
                .onSuccess { dao.delete(item.checksum) }
                .onFailure {
                    if (item.attempts + 1 >= MAX_ATTEMPTS) {
                        Log.w(TAG, "Drop queued bank transaction after $MAX_ATTEMPTS attempts (${item.bankName})")
                        dao.delete(item.checksum)
                    } else {
                        dao.bumpAttempts(item.checksum)
                        failed = true
                    }
                }
        }
        return if (failed) Result.retry() else Result.success()
    }

    companion object {
        private const val TAG = "BankTxSyncWorker"
        private const val WORK_NAME = "bank_tx_sync"
        private const val MAX_ATTEMPTS = 10

        suspend fun enqueue(context: Context, parsed: BankNotificationParser.ParsedBankTransaction) {
            AppDatabase.getDatabase(context).pendingBankTxDao().insert(parsed.toPending())
            schedule(context)
        }

        /** Goi khi mo app / dang nhap de gui not phan con ton. */
        fun schedule(context: Context) {
            val request = OneTimeWorkRequestBuilder<BankTxSyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }

        private fun BankNotificationParser.ParsedBankTransaction.toPending() = PendingBankTx(
            checksum = checksum, bankName = bankName, amount = amount.toPlainString(), type = type,
            accountLast4 = accountLast4, transactionRef = transactionRef, note = note, transactionTime = transactionTime
        )

        private fun PendingBankTx.toParsed() = BankNotificationParser.ParsedBankTransaction(
            bankName = bankName, amount = BigDecimal(amount), type = type, accountLast4 = accountLast4,
            transactionRef = transactionRef, note = note, transactionTime = transactionTime, checksum = checksum
        )
    }
}
