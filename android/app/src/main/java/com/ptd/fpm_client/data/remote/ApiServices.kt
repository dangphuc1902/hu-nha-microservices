package com.ptd.fpm_client.data.remote

import com.ptd.fpm_client.data.remote.models.*
import retrofit2.Response
import retrofit2.http.*

// ============================================================
// Wallet Service  →  wallet-service (Port 8082)
// Via API Gateway: http://{gateway}/api/v1/wallets
// ============================================================
interface WalletService {

    @GET("wallets")
    suspend fun getWallets(): Response<ApiResponse<List<WalletDto>>>

    @GET("wallets/{id}")
    suspend fun getWalletById(@Path("id") id: Long): Response<ApiResponse<WalletDto>>

    @POST("wallets")
    suspend fun createWallet(@Body request: CreateWalletRequest): Response<ApiResponse<WalletDto>>

    @DELETE("wallets/{id}")
    suspend fun deleteWallet(@Path("id") id: Long): Response<Unit> // ApiResponse<Void> lam Moshi loi -> request khong bao gio duoc gui

    @PATCH("wallets/{id}/toggle")
    suspend fun toggleWalletActive(@Path("id") id: Long): Response<ApiResponse<WalletDto>>

    @POST("wallets/{id}/share")
    suspend fun shareWallet(
        @Path("id") id: Long,
        @Body request: ShareWalletRequest
    ): Response<ApiResponse<WalletPermissionDto>>

    @GET("wallets/{id}/shares")
    suspend fun getSharedUsers(@Path("id") id: Long): Response<ApiResponse<List<WalletPermissionDto>>>

    @DELETE("wallets/{id}/share/{uid}")
    suspend fun removeShare(
        @Path("id") id: Long,
        @Path("uid") targetUserId: Long
    ): Response<Unit> // ApiResponse<Void> lam Moshi loi -> request khong bao gio duoc gui

    @GET("wallets/shared")
    suspend fun getSharedWallets(): Response<ApiResponse<List<WalletDto>>>

    @GET("wallets/total-balance")
    suspend fun getTotalBalance(): Response<ApiResponse<Double>>

    @GET("wallets/count")
    suspend fun getWalletCount(): Response<ApiResponse<Long>>
}

// ============================================================
// Family Service  →  user-auth-service (Port 8081)
// Via API Gateway: http://{gateway}/api/v1/families
// ============================================================
interface FamilyService {

    @POST("families")
    suspend fun createFamily(@Body request: CreateFamilyRequest): Response<ApiResponse<FamilyDto>>

    @GET("families")
    suspend fun getFamilies(): Response<ApiResponse<List<FamilyDto>>>

    @GET("families/{id}/members")
    suspend fun getFamilyMembers(@Path("id") id: Long): Response<ApiResponse<List<FamilyMemberDto>>>

    @POST("families/{id}/invite")
    suspend fun inviteMember(
        @Path("id") id: Long,
        @Body request: InviteMemberRequest
    ): Response<Unit> // ApiResponse<Void> lam Moshi loi -> request khong bao gio duoc gui

    @GET("families/invitations")
    suspend fun getInvitations(@Query("email") email: String): Response<ApiResponse<List<FamilyInvitationDto>>>

    @POST("families/invitations/{id}/accept")
    suspend fun acceptInvitation(
        @Path("id") id: Long,
        @Query("email") email: String
    ): Response<Unit> // ApiResponse<Void> lam Moshi loi -> request khong bao gio duoc gui

    @POST("families/invitations/{id}/reject")
    suspend fun rejectInvitation(
        @Path("id") id: Long,
        @Query("email") email: String
    ): Response<Unit> // ApiResponse<Void> lam Moshi loi -> request khong bao gio duoc gui
}

// ============================================================
// Transaction Service  →  transaction-service (Port 8083)
// Via API Gateway: http://{gateway}/api/v1/transactions
// ============================================================
interface TransactionService {

    /**
     * GET /api/v1/transactions?page=0&size=20&startDate=&endDate=&type=&category=
     */
    @GET("transactions")
    suspend fun getTransactions(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null,
        @Query("type") type: String? = null,
        @Query("category") category: String? = null
    ): Response<ApiResponse<PagedResponse<TransactionDto>>>

    @POST("transactions")
    suspend fun createTransaction(@Body request: CreateTransactionRequest): Response<ApiResponse<TransactionDto>>

    @PUT("transactions/{id}")
    suspend fun updateTransaction(
        @Path("id") id: Long,
        @Body request: CreateTransactionRequest
    ): Response<ApiResponse<TransactionDto>>

    @DELETE("transactions/{id}")
    suspend fun deleteTransaction(@Path("id") id: Long): Response<Unit> // ApiResponse<Void> lam Moshi loi -> request khong bao gio duoc gui

    /** Muc 3: giao dich tu ghi tu thong bao ngan hang, chua xac nhan */
    @GET("transactions/pending")
    suspend fun getPending(): Response<ApiResponse<List<TransactionDto>>>

    @POST("transactions/{id}/confirm")
    suspend fun confirmTransaction(
        @Path("id") id: Long,
        @Body request: ConfirmTransactionRequest
    ): Response<ApiResponse<TransactionDto>>

    /** Muc 7: SHARED | PRIVATE | TOTAL_ONLY */
    @PATCH("transactions/{id}/visibility")
    suspend fun setVisibility(
        @Path("id") id: Long,
        @Body request: VisibilityRequest
    ): Response<ApiResponse<TransactionDto>>

    /** Muc 7: Ví Đôi, month = YYYY-MM */
    @GET("couple/overview")
    suspend fun getCoupleOverview(@Query("month") month: String? = null): Response<ApiResponse<CoupleOverviewDto>>


    @Multipart
    @POST("transactions/{id}/attachments")
    suspend fun uploadAttachment(
        @Path("id") id: Long,
        @Part file: okhttp3.MultipartBody.Part
    ): Response<ApiResponse<TransactionAttachmentDto>>

    @DELETE("transactions/{id}/attachments/{attachId}")
    suspend fun deleteAttachment(
        @Path("id") id: Long,
        @Path("attachId") attachId: Long
    ): Response<Unit> // ApiResponse<Void> lam Moshi loi -> request khong bao gio duoc gui
}

// ============================================================
// Budget Service  →  reporting-service (Port 8085)
// Vai API Gateway: http://{gateway}/api/v1/budgets
// ============================================================
interface BudgetApiService {

    @GET("budgets")
    suspend fun getBudgets(): Response<ApiResponse<List<BudgetDto>>>

    @POST("budgets")
    suspend fun createBudget(@Body request: CreateBudgetRequest): Response<ApiResponse<BudgetDto>>

    @GET("budgets/{id}")
    suspend fun getBudgetById(@Path("id") id: Long): Response<ApiResponse<BudgetDto>>

    @PUT("budgets/{id}")
    suspend fun updateBudget(@Path("id") id: Long, @Body request: CreateBudgetRequest): Response<ApiResponse<BudgetDto>>

    @DELETE("budgets/{id}")
    suspend fun deleteBudget(@Path("id") id: Long): Response<Unit> // ApiResponse<Void> lam Moshi loi -> request khong bao gio duoc gui

    @GET("budgets/summary")
    suspend fun getBudgetSummary(@Query("yearMonth") yearMonth: String? = null): Response<ApiResponse<Any>>
}

// ============================================================
// Reporting Service  →  reporting-service (Port 8085)
// Via API Gateway: http://{gateway}/api/v1/reports
// ============================================================
interface ReportingService {

    /**
     * GET /api/v1/reports/spending-by-category?yearMonth=2025-03&type=EXPENSE
     * Returns: Pie Chart data
     */
    @GET("reports/spending-by-category")
    suspend fun getSpendingByCategory(
        @Query("yearMonth") yearMonth: String? = null,
        @Query("type") type: String = "EXPENSE"
    ): Response<ApiResponse<ChartDataResponse>>

    /**
     * GET /api/v1/reports/trends?months=6
     * Returns: Line Chart (income vs expense by month)
     */
    @GET("reports/trends")
    suspend fun getTrends(
        @Query("months") months: Int = 6
    ): Response<ApiResponse<ChartDataResponse>>

    /**
     * GET /api/v1/reports/budget-comparison?yearMonth=2025-03
     * Returns: List of budget vs actual spending
     */
    @GET("reports/budget-comparison")
    suspend fun getBudgetComparison(
        @Query("yearMonth") yearMonth: String? = null
    ): Response<ApiResponse<List<BudgetComparisonDto>>>

    @GET("dashboard")
    suspend fun getDashboard(): Response<ApiResponse<DashboardResponse>>

    @Streaming
    @GET("reports/export/pdf")
    suspend fun exportPdf(
        @Query("month") yearMonth: String
    ): Response<okhttp3.ResponseBody>

    @Streaming
    @GET("reports/export/excel")
    suspend fun exportExcel(
        @Query("month") yearMonth: String
    ): Response<okhttp3.ResponseBody>
}

// ============================================================
// OCR Service  →  ocr-service (Port 8086)
// ============================================================
interface OcrApiService {
    @Multipart
    @POST("ocr/extract")
    suspend fun extractReceipt(
        @Part file: okhttp3.MultipartBody.Part
    ): Response<OcrResponse> // API OCR tra JSON khong boc "data"
}

// ============================================================
// AI Service  →  ai-service (Port 8087)
// ============================================================
interface AiApiService {
    @POST("ai/nlp")
    suspend fun processNlp(@Body request: AiRequest): Response<AiResponse>

    @POST("ai/anomaly")
    suspend fun checkAnomaly(@Body request: AiRequest): Response<AiResponse>

    @POST("ai/chat")
    suspend fun chat(@Body request: AiRequest): Response<AiResponse>
}

// ============================================================
// Notification Service  →  notification-service (Port 8086)
// Via API Gateway: http://{gateway}/api/v1/notifications
// ============================================================
interface NotificationApiService {

    /**
     * POST /api/v1/notifications/receive
     * Android gui giao dich DA BOC TACH tren may (khong gui noi dung thong bao goc)
     */
    @POST("notifications/receive")
    suspend fun receiveBankNotification(
        @Header("X-User-Id") userId: Long,
        @Body request: BankNotifReceiveRequest
    ): Response<Map<String, Any>>

    /**
     * POST /api/v1/notifications/fcm/register
     * Đăng ký FCM token khi app khởi động
     */
    @POST("notifications/fcm/register")
    suspend fun registerFcmToken(
        @Header("X-User-Id") userId: Long,
        @Body request: FcmRegisterRequest
    ): Response<Map<String, Any>>

    /**
     * GET /api/v1/notifications/history?page=0&size=20
     */
    @GET("notifications/history")
    suspend fun getHistory(
        @Header("X-User-Id") userId: Long,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): Response<NotificationHistoryResponse>

    /**
     * GET /api/v1/notifications/unread-count
     */
    @GET("notifications/unread-count")
    suspend fun getUnreadCount(
        @Header("X-User-Id") userId: Long
    ): Response<Map<String, Any>>

    /**
     * PATCH /api/v1/notifications/{id}/read
     */
    @PATCH("notifications/{id}/read")
    suspend fun markAsRead(
        @Header("X-User-Id") userId: Long,
        @Path("id") id: Long
    ): Response<Void>

    /**
     * PATCH /api/v1/notifications/read-all
     */
    @PATCH("notifications/read-all")
    suspend fun markAllAsRead(
        @Header("X-User-Id") userId: Long
    ): Response<Void>
}
// ============================================================
// User Service  →  user-auth-service (Port 8081)
// Via API Gateway: http://{gateway}/api/v1/users/preferences
// ============================================================
interface UserService {
    @GET("users/preferences")
    suspend fun getPreferences(): Response<Map<String, String>>

    @PUT("users/preferences")
    suspend fun updatePreferences(@Body preferences: Map<String, String>): Response<Map<String, String>>
}
