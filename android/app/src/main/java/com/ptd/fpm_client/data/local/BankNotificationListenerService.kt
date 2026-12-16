package com.ptd.fpm_client.data.local

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.ptd.fpm_client.di.NetworkModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Tu ghi giao dich tu thong bao cua app ngan hang / vi.
 *
 * Quy tac (khop voi man "Chung toi doc gi / khong doc gi"):
 *  1. Chi xu ly khi nguoi dung da dong y man cong bo (PrivacyConsent), ke ca khi quyen he thong dang bat.
 *  2. Chi doc thong bao cua app ngan hang/vi trong danh sach (BankMessageFilter.isBankPackage).
 *     Thong bao cua moi app khac bi bo qua ngay, khong doc noi dung.
 *  3. Boc tach TREN MAY; tin khuyen mai, OTP, bao tri, giao dich that bai bi loai tai cho.
 *  4. Chi gui len may chu cac truong da boc tach (so tien, thu/chi, ghi chu, ma GD, 4 so cuoi TK).
 *     Khong gui noi dung goc, khong gui so du. Khong ghi noi dung thong bao vao log.
 */
class BankNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        if (!BankMessageFilter.isBankPackage(packageName)) return
        if (!PrivacyConsent.hasBankNotificationConsent(applicationContext)) return

        val extras = sbn.notification.extras
        val title = extras.getString("android.title") ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        val bigText = extras.getCharSequence("android.bigText")?.toString() ?: ""

        // MoMo dat chieu tien o TIEU DE ("Nhan tien tu...") -> ghep tieu de + noi dung
        val body = bigText.ifEmpty { text }
        val content = if (title.isNotEmpty()) "$title\n$body" else body

        val parsed = BankNotificationParser.parseNotification(packageName, content) ?: return
        sync(parsed)
    }

    private fun sync(parsed: BankNotificationParser.ParsedBankTransaction) {
        scope.launch {
            try {
                NetworkModule.initialize(applicationContext)
                val userId = TokenManager(applicationContext).getUserId().first()?.toLongOrNull() ?: return@launch
                NetworkModule.remoteRepository.receiveBankNotification(userId, parsed)
                    .onFailure {
                        Log.w(TAG, "Sync parsed bank transaction failed (${parsed.bankName}), queued for retry")
                        BankTxSyncWorker.enqueue(applicationContext, parsed)
                    }
            } catch (e: Exception) {
                Log.w(TAG, "Sync parsed bank transaction error: ${e.javaClass.simpleName}, queued for retry")
                runCatching { BankTxSyncWorker.enqueue(applicationContext, parsed) }
            }
        }
    }

    private companion object {
        const val TAG = "BankNotifListener"
    }
}
