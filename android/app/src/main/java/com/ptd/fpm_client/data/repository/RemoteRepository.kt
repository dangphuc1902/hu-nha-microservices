package com.ptd.fpm_client.data.repository

import com.ptd.fpm_client.data.remote.*
import com.ptd.fpm_client.data.remote.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Repository gọi backend REST API.
 * Mỗi method trả về Result<T> để ViewModel xử lý lỗi dễ dàng.
 *
 * Strategy: Network-first, fallback không cần local cache vì Room đã xử lý offline.
 */
class RemoteRepository(
    private val familyService: FamilyService,
    private val walletService: WalletService,
    private val transactionService: TransactionService,
    private val reportingService: ReportingService,
    private val notificationService: NotificationApiService,
    private val ocrService: OcrApiService,
    private val aiService: AiApiService,
    private val budgetService: BudgetApiService,
    private val userService: UserService
) {

    // ============================================================
    // PREFERENCES
    // ============================================================

    suspend fun getPreferences(): Result<Map<String, String>> = apiCall {
        val resp = userService.getPreferences()
        require(resp.isSuccessful) { "Get preferences failed" }
        resp.body() ?: emptyMap()
    }

    suspend fun updatePreferences(pref: Map<String, String>): Result<Map<String, String>> = apiCall {
        val resp = userService.updatePreferences(pref)
        require(resp.isSuccessful) { "Update preferences failed" }
        resp.body() ?: emptyMap()
    }

    // ============================================================
    // FAMILY
    // ============================================================

    suspend fun createFamily(request: CreateFamilyRequest): Result<FamilyDto> = apiCall {
        val resp = familyService.createFamily(request)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Create family failed" }
        resp.body()?.data ?: throw Exception("Empty response")
    }

    suspend fun getFamilies(): Result<List<FamilyDto>> = apiCall {
        val resp = familyService.getFamilies()
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get families failed" }
        resp.body()?.data ?: emptyList()
    }

    suspend fun getFamilyMembers(id: Long): Result<List<FamilyMemberDto>> = apiCall {
        val resp = familyService.getFamilyMembers(id)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get family members failed" }
        resp.body()?.data ?: emptyList()
    }

    suspend fun inviteMember(id: Long, request: InviteMemberRequest): Result<Unit> = apiCall {
        val resp = familyService.inviteMember(id, request)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Invite member failed" }
    }

    suspend fun getInvitations(email: String): Result<List<FamilyInvitationDto>> = apiCall {
        val resp = familyService.getInvitations(email)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get invitations failed" }
        resp.body()?.data ?: emptyList()
    }

    suspend fun acceptInvitation(id: Long, email: String): Result<Unit> = apiCall {
        val resp = familyService.acceptInvitation(id, email)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Accept invitation failed" }
    }

    suspend fun rejectInvitation(id: Long, email: String): Result<Unit> = apiCall {
        val resp = familyService.rejectInvitation(id, email)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Reject invitation failed" }
    }

    // ============================================================
    // WALLET
    // ============================================================

    suspend fun getWallets(): Result<List<WalletDto>> = apiCall {
        val resp = walletService.getWallets()
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get wallets failed" }
        resp.body()?.data ?: emptyList()
    }

    suspend fun createWallet(request: CreateWalletRequest): Result<WalletDto> = apiCall {
        val resp = walletService.createWallet(request)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Create wallet failed" }
        resp.body()?.data ?: throw Exception("Empty response")
    }

    suspend fun deleteWallet(id: Long): Result<Unit> = apiCall {
        val resp = walletService.deleteWallet(id)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Delete wallet failed" }
    }

    suspend fun toggleWalletActive(id: Long): Result<WalletDto> = apiCall {
        val resp = walletService.toggleWalletActive(id)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Toggle wallet failed" }
        resp.body()?.data ?: throw Exception("Empty response")
    }

    suspend fun shareWallet(id: Long, request: ShareWalletRequest): Result<WalletPermissionDto> = apiCall {
        val resp = walletService.shareWallet(id, request)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Share wallet failed" }
        resp.body()?.data ?: throw Exception("Empty response")
    }

    suspend fun getSharedUsers(id: Long): Result<List<WalletPermissionDto>> = apiCall {
        val resp = walletService.getSharedUsers(id)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get shared users failed" }
        resp.body()?.data ?: emptyList()
    }

    suspend fun removeShare(id: Long, targetUserId: Long): Result<Unit> = apiCall {
        val resp = walletService.removeShare(id, targetUserId)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Remove share failed" }
    }

    suspend fun getSharedWallets(): Result<List<WalletDto>> = apiCall {
        val resp = walletService.getSharedWallets()
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get shared wallets failed" }
        resp.body()?.data ?: emptyList()
    }

    suspend fun getTotalBalance(): Result<Double> = apiCall {
        val resp = walletService.getTotalBalance()
        require(resp.isSuccessful) { "Get total balance failed" }
        resp.body()?.data ?: 0.0
    }

    // ============================================================
    // TRANSACTION
    // ============================================================

    suspend fun getTransactions(
        page: Int = 0,
        size: Int = 20,
        startDate: String? = null,
        endDate: String? = null,
        type: String? = null,
        category: String? = null
    ): Result<PagedResponse<TransactionDto>> = apiCall {
        val resp = transactionService.getTransactions(page, size, startDate, endDate, type, category)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get transactions failed" }
        resp.body()?.data ?: PagedResponse()
    }

    suspend fun createTransaction(request: CreateTransactionRequest): Result<TransactionDto> = apiCall {
        val resp = transactionService.createTransaction(request)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Create transaction failed" }
        resp.body()?.data ?: throw Exception("Empty response")
    }

    suspend fun updateTransaction(id: Long, request: CreateTransactionRequest): Result<TransactionDto> = apiCall {
        val resp = transactionService.updateTransaction(id, request)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Update transaction failed" }
        resp.body()?.data ?: throw Exception("Empty response")
    }

    // Muc 3: giao dich tu ghi cho xac nhan
    suspend fun getPendingTransactions(): Result<List<TransactionDto>> = apiCall {
        val resp = transactionService.getPending()
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get pending failed" }
        resp.body()?.data ?: emptyList()
    }

    suspend fun confirmTransaction(id: Long, request: ConfirmTransactionRequest): Result<TransactionDto> = apiCall {
        val resp = transactionService.confirmTransaction(id, request)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Confirm failed" }
        resp.body()?.data ?: throw Exception("Empty response")
    }

    // Muc 7: muc hien thi + Ví Đôi
    suspend fun setVisibility(id: Long, visibility: String): Result<TransactionDto> = apiCall {
        val resp = transactionService.setVisibility(id, VisibilityRequest(visibility))
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Set visibility failed" }
        resp.body()?.data ?: throw Exception("Empty response")
    }

    suspend fun getCoupleOverview(month: String? = null): Result<CoupleOverviewDto> = apiCall {
        val resp = transactionService.getCoupleOverview(month)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get couple overview failed" }
        resp.body()?.data ?: CoupleOverviewDto()
    }

    suspend fun deleteTransaction(id: Long): Result<Unit> = apiCall {
        val resp = transactionService.deleteTransaction(id)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Delete transaction failed" }
    }

    suspend fun uploadAttachment(txId: Long, filePart: okhttp3.MultipartBody.Part): Result<TransactionAttachmentDto> = apiCall {
        val resp = transactionService.uploadAttachment(txId, filePart)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Upload failed" }
        resp.body()?.data ?: throw Exception("Empty response")
    }

    // ============================================================
    // REPORT & DASHBOARD
    // ============================================================

    suspend fun getDashboard(): Result<DashboardResponse> = apiCall {
        val resp = reportingService.getDashboard()
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get dashboard failed" }
        resp.body()?.data ?: DashboardResponse()
    }

    suspend fun getSpendingByCategory(
        yearMonth: String? = null,
        type: String = "EXPENSE"
    ): Result<ChartDataResponse> = apiCall {
        val resp = reportingService.getSpendingByCategory(yearMonth, type)
        require(resp.isSuccessful) { parseError(resp.errorBody()?.string(), "Get spending failed") }
        resp.body()?.data ?: ChartDataResponse()
    }

    suspend fun getTrends(months: Int = 6): Result<ChartDataResponse> = apiCall {
        val resp = reportingService.getTrends(months)
        require(resp.isSuccessful) { parseError(resp.errorBody()?.string(), "Get trends failed") }
        resp.body()?.data ?: ChartDataResponse()
    }

    suspend fun getBudgetComparison(yearMonth: String? = null): Result<List<BudgetComparisonDto>> = apiCall {
        val resp = reportingService.getBudgetComparison(yearMonth)
        require(resp.isSuccessful) { parseError(resp.errorBody()?.string(), "Get budget comparison failed") }
        resp.body()?.data ?: emptyList()
    }

    suspend fun exportPdf(month: String): Result<okhttp3.ResponseBody> = apiCall {
        val resp = reportingService.exportPdf(month)
        require(resp.isSuccessful) { "PDF export failed" }
        resp.body() ?: throw Exception("Empty PDF response")
    }

    suspend fun exportExcel(month: String): Result<okhttp3.ResponseBody> = apiCall {
        val resp = reportingService.exportExcel(month)
        require(resp.isSuccessful) { "Excel export failed" }
        resp.body() ?: throw Exception("Empty Excel response")
    }

    // ============================================================
    // BUDGET
    // ============================================================

    suspend fun getBudgets(): Result<List<BudgetDto>> = apiCall {
        val resp = budgetService.getBudgets()
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get budgets failed" }
        resp.body()?.data ?: emptyList()
    }

    suspend fun createBudget(request: CreateBudgetRequest): Result<BudgetDto> = apiCall {
        val resp = budgetService.createBudget(request)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Create budget failed" }
        resp.body()?.data ?: throw Exception("Empty response")
    }

    suspend fun updateBudget(id: Long, request: CreateBudgetRequest): Result<BudgetDto> = apiCall {
        val resp = budgetService.updateBudget(id, request)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Update budget failed" }
        resp.body()?.data ?: throw Exception("Empty response")
    }

    suspend fun deleteBudget(id: Long): Result<Unit> = apiCall {
        val resp = budgetService.deleteBudget(id)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Delete budget failed" }
    }

    // ============================================================
    // HIGH-TECH (AI & OCR)
    // ============================================================

    suspend fun extractReceipt(filePart: okhttp3.MultipartBody.Part): Result<OcrResponse> = apiCall {
        val resp = ocrService.extractReceipt(filePart)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "OCR failed" }
        resp.body() ?: throw Exception("Empty response")
    }

    suspend fun processNlp(text: String): Result<AiResponse> = apiCall {
        val resp = aiService.processNlp(AiRequest(text))
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "AI NLP failed" }
        resp.body() ?: throw Exception("Empty response")  // API AI tra JSON khong boc "data"
    }

    suspend fun chatAi(text: String): Result<AiResponse> = apiCall {
        val resp = aiService.chat(AiRequest(text))
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "AI Chat failed" }
        resp.body() ?: throw Exception("Empty response")  // API AI tra JSON khong boc "data"
    }

    // ============================================================
    // NOTIFICATION
    // ============================================================

    suspend fun registerFcmToken(userId: Long, deviceId: String, fcmToken: String): Result<Unit> = apiCall {
        val resp = notificationService.registerFcmToken(userId, FcmRegisterRequest(
            userId = userId,
            deviceId = deviceId,
            fcmToken = fcmToken,
            deviceType = "ANDROID"
        ))
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "FCM register failed" }
    }

    suspend fun getNotificationHistory(userId: Long, page: Int = 0): Result<NotificationHistoryResponse> = apiCall {
        val resp = notificationService.getHistory(userId, page)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get history failed" }
        resp.body() ?: NotificationHistoryResponse()
    }

    suspend fun getUnreadCount(userId: Long): Result<Long> = apiCall {
        val resp = notificationService.getUnreadCount(userId)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Get unread count failed" }
        val map = resp.body()
        val countVal = map?.get("unreadCount")
        when (countVal) {
            is Number -> countVal.toLong()
            is String -> countVal.toLongOrNull() ?: 0L
            else -> 0L
        }
    }

    suspend fun markAllNotificationsRead(userId: Long): Result<Unit> = apiCall {
        val resp = notificationService.markAllAsRead(userId)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Mark read failed" }
    }

    suspend fun markNotificationRead(userId: Long, id: Long): Result<Unit> = apiCall {
        val resp = notificationService.markAsRead(userId, id)
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Mark read failed" }
    }

    suspend fun receiveBankNotification(
        userId: Long,
        parsed: com.ptd.fpm_client.data.local.BankNotificationParser.ParsedBankTransaction
    ): Result<Unit> = apiCall {
        val resp = notificationService.receiveBankNotification(userId, BankNotifReceiveRequest(
            bankName = parsed.bankName,
            amount = parsed.amount.setScale(0, java.math.RoundingMode.HALF_UP).toLong(),
            type = parsed.type,
            accountLast4 = parsed.accountLast4,
            transactionRef = parsed.transactionRef,
            note = parsed.note,
            transactionTime = parsed.transactionTime,
            checksum = parsed.checksum
        ))
        require(resp.isSuccessful) { resp.errorBody()?.string() ?: "Bank notification sync failed" }
    }

    // ============================================================
    // Helper
    // ============================================================

    private fun parseError(errorJson: String?, defaultMsg: String): String {
        if (errorJson.isNullOrBlank()) return defaultMsg
        return try {
            val obj = JSONObject(errorJson)
            obj.optString("message", obj.optString("error", defaultMsg))
        } catch (e: Exception) {
            val lower = errorJson.lowercase()
            if (lower.contains("503") || lower.contains("service unavailable")) {
                "Lỗi 503: Dịch vụ hiện không khả dụng."
            } else if (lower.contains("404") || lower.contains("not found")) {
                "Lỗi 404: Không tìm thấy tài nguyên."
            } else {
                defaultMsg
            }
        }
    }

    private suspend fun <T> apiCall(block: suspend () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(block())
            } catch (e: Exception) {
                android.util.Log.e("RemoteRepository", "API call failed: ${e.message}", e)
                Result.failure(if (e is java.io.IOException) networkFriendly(e) else Exception(friendlyApiError(e.message), e))
            }
        }
}

/** Loi mang (khong ket noi duoc may chu, het thoi gian cho) -> thong bao tieng Viet thay vi thong diep ky thuat cua OkHttp. */
fun networkFriendly(e: Exception): Exception = when (e) {
    is java.net.SocketTimeoutException ->
        Exception("Máy chủ phản hồi quá lâu. Vui lòng thử lại.", e)
    is java.io.IOException ->
        Exception("Không kết nối được máy chủ. Kiểm tra điện thoại và máy chủ có cùng mạng Wi-Fi.", e)
    else -> e
}

/** Cac lenh goi API dua nguyen body loi vao exception; man hinh chi nen hien thong diep trong do. */
fun friendlyApiError(rawError: String?): String {
    if (rawError.isNullOrBlank()) return "Có lỗi xảy ra, vui lòng thử lại"
    if (!rawError.trimStart().startsWith("{")) return rawError
    val body = try {
        com.squareup.moshi.Moshi.Builder().build().adapter(Map::class.java).fromJson(rawError)
    } catch (e: Exception) {
        null
    }
    return (body?.get("message") ?: body?.get("error")) as? String ?: "Có lỗi xảy ra, vui lòng thử lại"
}
