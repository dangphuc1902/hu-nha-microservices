package com.ptd.fpm_client.data.remote.models

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// ─────────────────────────────────────────────
// Generic wrapper cho mọi API response từ backend
// ─────────────────────────────────────────────
@JsonClass(generateAdapter = true)
data class ApiResponse<T>(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "statusCode") val statusCode: Int? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "data") val data: T? = null,
    @Json(name = "success") val success: Boolean? = null
)

// ─────────────────────────────────────────────
// Wallet Models
// ─────────────────────────────────────────────
@JsonClass(generateAdapter = true)
data class WalletDto(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "userId") val userId: Long = 0,
    @Json(name = "name") val name: String = "",
    @Json(name = "type") val type: String = "PERSONAL",
    @Json(name = "balance") val balance: Double = 0.0,
    @Json(name = "currency") val currency: String = "VND",
    @Json(name = "icon") val icon: String? = null,
    @Json(name = "isActive") val isActive: Boolean = true,
    @Json(name = "familyId") val familyId: Long? = null
)

@JsonClass(generateAdapter = true)
data class CreateWalletRequest(
    @Json(name = "name") val name: String,
    @Json(name = "type") val type: String = "PERSONAL",
    @Json(name = "currency") val currency: String = "VND",
    @Json(name = "initialBalance") val initialBalance: Double = 0.0,
    @Json(name = "icon") val icon: String? = null,
    @Json(name = "familyId") val familyId: Long? = null
)

@JsonClass(generateAdapter = true)
data class ShareWalletRequest(
    @Json(name = "email") val email: String,
    @Json(name = "permissionLevel") val permissionLevel: String = "READ_WRITE" // READ_ONLY | READ_WRITE | FULL_ACCESS
)

@JsonClass(generateAdapter = true)
data class WalletPermissionDto(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "walletId") val walletId: Long = 0,
    @Json(name = "userId") val userId: Long = 0,
    @Json(name = "userEmail") val userEmail: String? = null,
    @Json(name = "userName") val userName: String? = null,
    @Json(name = "permissionLevel") val permissionLevel: String = "",
    @Json(name = "createdAt") val createdAt: String? = null
)

// ─────────────────────────────────────────────
// Family Models
// ─────────────────────────────────────────────
@JsonClass(generateAdapter = true)
data class FamilyDto(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "name") val name: String = "",
    @Json(name = "description") val description: String? = null,
    @Json(name = "createdAt") val createdAt: String? = null,
    @Json(name = "role") val role: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateFamilyRequest(
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String? = null
)

@JsonClass(generateAdapter = true)
data class FamilyMemberDto(
    @Json(name = "userId") val userId: Long = 0,
    @Json(name = "fullName") val fullName: String = "",
    @Json(name = "role") val role: String = "MEMBER",
    @Json(name = "joinedAt") val joinedAt: String? = null,
    @Json(name = "avatarUrl") val avatarUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class InviteMemberRequest(
    @Json(name = "email") val email: String,
    @Json(name = "role") val role: String = "MEMBER"
)

@JsonClass(generateAdapter = true)
data class FamilyInvitationDto(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "familyId") val familyId: Long? = null,
    @Json(name = "familyName") val familyName: String? = null,
    @Json(name = "inviterId") val inviterId: Long = 0,
    @Json(name = "inviteeEmail") val inviteeEmail: String = "",
    @Json(name = "role") val role: String = "MEMBER",
    @Json(name = "status") val status: String = "PENDING",
    @Json(name = "createdAt") val createdAt: String? = null
)

// ─────────────────────────────────────────────
// Transaction Models
// ─────────────────────────────────────────────
@JsonClass(generateAdapter = true)
data class TransactionDto(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "userId") val userId: Long = 0,
    @Json(name = "walletId") val walletId: Long = 0,
    @Json(name = "walletName") val walletName: String? = null,
    @Json(name = "categoryId") val categoryId: Long? = null,
    @Json(name = "categoryName") val categoryName: String? = null,  // server co the tra null
    @Json(name = "type") val type: String = "EXPENSE",   // INCOME | EXPENSE | TRANSFER
    @Json(name = "amount") val amount: Double = 0.0,
    @Json(name = "currency") val currency: String = "VND",
    @Json(name = "note") val note: String? = null,
    // Giao dich tao tu API/thong bao ngan hang chi co "description" (khong co "note")
    @Json(name = "description") val description: String? = null,
    @Json(name = "transactionDate") val transactionDate: String = "",
    @Json(name = "createdAt") val createdAt: String? = null,
    @Json(name = "attachments") val attachments: List<TransactionAttachmentDto> = emptyList(),
    // Muc 3 + 7
    @Json(name = "visibility") val visibility: String? = null,   // SHARED | PRIVATE | TOTAL_ONLY
    @Json(name = "source") val source: String? = null,           // MANUAL | BANK_AUTO
    @Json(name = "confirmedAt") val confirmedAt: String? = null  // null = giao dich tu ghi chua xac nhan
)

@JsonClass(generateAdapter = true)
data class TransactionAttachmentDto(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "fileName") val fileName: String = "",
    @Json(name = "fileUrl") val fileUrl: String = "",
    @Json(name = "fileType") val fileType: String? = null,
    @Json(name = "createdAt") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateTransactionRequest(
    @Json(name = "walletId") val walletId: Long,
    @Json(name = "categoryId") val categoryId: Long? = null,
    @Json(name = "categoryName") val categoryName: String,
    @Json(name = "type") val type: String,               // INCOME | EXPENSE | TRANSFER
    @Json(name = "amount") val amount: Double,
    @Json(name = "currency") val currency: String = "VND",
    @Json(name = "note") val note: String? = null,
    @Json(name = "transactionDate") val transactionDate: String,  // ISO 8601
    @Json(name = "visibility") val visibility: String? = null     // SHARED | PRIVATE | TOTAL_ONLY
)

@JsonClass(generateAdapter = true)
data class ConfirmTransactionRequest(
    @Json(name = "walletId") val walletId: Long? = null,
    @Json(name = "categoryId") val categoryId: Long? = null,
    @Json(name = "categoryName") val categoryName: String? = null,
    @Json(name = "visibility") val visibility: String? = null
)

@JsonClass(generateAdapter = true)
data class VisibilityRequest(@Json(name = "visibility") val visibility: String)

// ─────────────────────────────────────────────
// Ví Đôi (mục 7)
// ─────────────────────────────────────────────
@JsonClass(generateAdapter = true)
data class CouplePartnerDto(
    @Json(name = "userId") val userId: Long = 0,
    @Json(name = "username") val username: String? = null,
    @Json(name = "email") val email: String? = null
)

@JsonClass(generateAdapter = true)
data class CoupleOverviewDto(
    @Json(name = "partner") val partner: CouplePartnerDto? = null,
    @Json(name = "familyId") val familyId: Long? = null,
    @Json(name = "sharedWallets") val sharedWallets: List<WalletDto> = emptyList(),
    @Json(name = "partnerTransactions") val partnerTransactions: List<TransactionDto> = emptyList(),
    @Json(name = "partnerTotalOnlyIncome") val partnerTotalOnlyIncome: Double = 0.0,
    @Json(name = "partnerTotalOnlyExpense") val partnerTotalOnlyExpense: Double = 0.0
)

// Paginated list response
@JsonClass(generateAdapter = true)
data class PagedResponse<T>(
    @Json(name = "content") val content: List<T> = emptyList(),
    @Json(name = "totalElements") val totalElements: Long = 0,
    @Json(name = "totalPages") val totalPages: Int = 0,
    @Json(name = "number") val currentPage: Int = 0,
    @Json(name = "size") val size: Int = 20
)

// ─────────────────────────────────────────────
// Report Models
// ─────────────────────────────────────────────
@JsonClass(generateAdapter = true)
data class ChartDatasetDto(
    @Json(name = "label") val label: String = "",
    @Json(name = "data") val data: List<Double>? = emptyList(),
    @Json(name = "backgroundColor") val backgroundColor: List<String>? = null,
    @Json(name = "borderColor") val borderColor: List<String>? = null,
    @Json(name = "borderWidth") val borderWidth: Int? = null
)

@JsonClass(generateAdapter = true)
data class ChartDataResponse(
    @Json(name = "chartType") val chartType: String = "PIE",  // PIE | LINE | BAR
    @Json(name = "labels") val labels: List<String> = emptyList(),
    @Json(name = "datasets") val datasets: List<ChartDatasetDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BudgetComparisonDto(
    @Json(name = "categoryId") val categoryId: Long? = null,
    @Json(name = "categoryName") val categoryName: String = "",
    @Json(name = "budgetLimit") val budgetLimit: Double = 0.0,
    @Json(name = "actualSpending") val actualSpending: Double = 0.0,
    @Json(name = "difference") val difference: Double = 0.0,
    @Json(name = "usagePercent") val usagePercent: Double? = null,
    @Json(name = "status") val status: String = "NO_BUDGET" // ON_TRACK | WARNING | OVER_BUDGET | NO_BUDGET
)

@JsonClass(generateAdapter = true)
data class DashboardResponse(
    @Json(name = "userId") val userId: Long? = null,
    @Json(name = "yearMonth") val yearMonth: String? = null,
    @Json(name = "summary") val summary: DashboardSummaryDto? = null,
    @Json(name = "categoryBreakdowns") val categoryBreakdowns: List<CategoryBreakdownDto> = emptyList(),
    @Json(name = "budgetStatuses") val budgetStatuses: List<BudgetStatusDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DashboardSummaryDto(
    @Json(name = "totalIncome") val totalIncome: Double = 0.0,
    @Json(name = "totalExpense") val totalExpense: Double = 0.0,
    @Json(name = "netIncome") val netIncome: Double = 0.0,
    @Json(name = "transactionCount") val transactionCount: Int = 0,
    @Json(name = "avgDailyExpense") val avgDailyExpense: Double = 0.0,
    @Json(name = "topExpenseCategory") val topExpenseCategory: String? = null
)

@JsonClass(generateAdapter = true)
data class CategoryBreakdownDto(
    @Json(name = "categoryId") val categoryId: Long? = null,
    @Json(name = "categoryName") val categoryName: String = "",
    @Json(name = "type") val type: String = "",
    @Json(name = "amount") val amount: Double = 0.0,
    @Json(name = "transactionCount") val transactionCount: Int = 0,
    @Json(name = "percentage") val percentage: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class BudgetStatusDto(
    @Json(name = "categoryId") val categoryId: Long? = null,
    @Json(name = "categoryName") val categoryName: String = "",
    @Json(name = "amountLimit") val amountLimit: Double = 0.0,
    @Json(name = "amountUsed") val amountUsed: Double = 0.0,
    @Json(name = "remainingAmount") val remainingAmount: Double = 0.0,
    @Json(name = "usagePercentage") val usagePercentage: Double = 0.0,
    @Json(name = "status") val status: String = ""
)

// ─────────────────────────────────────────────
// Notification Models
// ─────────────────────────────────────────────
@JsonClass(generateAdapter = true)
data class NotificationDto(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "userId") val userId: Long = 0,
    @Json(name = "title") val title: String = "",
    @Json(name = "body") val body: String = "",
    @Json(name = "type") val type: String = "SYSTEM",
    @Json(name = "isRead") val isRead: Boolean = false,
    @Json(name = "createdAt") val createdAt: String = "",
    @Json(name = "payloadJson") val payloadJson: String? = null
)

@JsonClass(generateAdapter = true)
data class NotificationHistoryResponse(
    @Json(name = "content") val content: List<NotificationDto> = emptyList(),
    @Json(name = "totalElements") val totalElements: Long = 0,
    @Json(name = "totalPages") val totalPages: Int = 0,
    @Json(name = "currentPage") val currentPage: Int = 0,
    @Json(name = "unreadCount") val unreadCount: Long = 0
)

@JsonClass(generateAdapter = true)
data class FcmRegisterRequest(
    @Json(name = "userId") val userId: Long? = null,
    @Json(name = "deviceId") val deviceId: String,
    @Json(name = "fcmToken") val fcmToken: String,
    @Json(name = "deviceType") val deviceType: String = "ANDROID"
)

/**
 * Giao dich da boc tach TREN MAY (BankNotificationParser). Khong co noi dung thong bao goc,
 * khong co so du, chi 4 so cuoi tai khoan.
 */
@JsonClass(generateAdapter = true)
data class BankNotifReceiveRequest(
    @Json(name = "bankName") val bankName: String,
    @Json(name = "amount") val amount: Long,            // VND, so nguyen (Moshi khong co adapter BigDecimal)
    @Json(name = "type") val type: String,
    @Json(name = "accountLast4") val accountLast4: String? = null,
    @Json(name = "transactionRef") val transactionRef: String? = null,
    @Json(name = "note") val note: String? = null,
    @Json(name = "transactionTime") val transactionTime: String? = null,
    @Json(name = "checksum") val checksum: String
)

// ─────────────────────────────────────────────
// Budget Models
// ─────────────────────────────────────────────
@JsonClass(generateAdapter = true)
data class BudgetDto(
    @Json(name = "id") val id: Long = 0,
    @Json(name = "userId") val userId: Long = 0,
    @Json(name = "categoryId") val categoryId: Long? = null,
    @Json(name = "categoryName") val categoryName: String = "",
    @Json(name = "amountLimit") val amountLimit: Double = 0.0,
    @Json(name = "amountUsed") val amountUsed: Double = 0.0,
    @Json(name = "period") val period: String = "MONTHLY",
    @Json(name = "yearMonth") val yearMonth: String = "",
    @Json(name = "isActive") val isActive: Boolean = true,
    @Json(name = "usagePercentage") val usagePercentage: Double? = null
)

@JsonClass(generateAdapter = true)
data class CreateBudgetRequest(
    @Json(name = "categoryId") val categoryId: Long? = null,
    @Json(name = "categoryName") val categoryName: String,
    @Json(name = "amountLimit") val amountLimit: Double,
    @Json(name = "period") val period: String = "MONTHLY",
    @Json(name = "yearMonth") val yearMonth: String
)

// ─────────────────────────────────────────────
// High-Tech Models (AI & OCR)
// ─────────────────────────────────────────────
@JsonClass(generateAdapter = true)
data class OcrResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "rawText") val rawText: String? = null,
    @Json(name = "totalAmount") val totalAmount: Double? = null, // server tra null khi OCR that bai
    @Json(name = "merchantName") val merchantName: String? = null,
    @Json(name = "transactionDate") val transactionDate: String? = null,
    @Json(name = "errorMessage") val errorMessage: String? = null,
    @Json(name = "items") val items: List<ReceiptItemDto> = emptyList(),
    @Json(name = "itemsMatchTotal") val itemsMatchTotal: Boolean? = null, // null = khong so sanh duoc
    @Json(name = "engine") val engine: String? = null
)

/** Mot mon tren hoa don; needsReview = OCR co the doc sai, nguoi dung can kiem tra. */
@JsonClass(generateAdapter = true)
data class ReceiptItemDto(
    @Json(name = "name") val name: String,
    @Json(name = "quantity") val quantity: Int? = null,
    @Json(name = "unitPrice") val unitPrice: Double? = null,
    @Json(name = "amount") val amount: Double,
    @Json(name = "needsReview") val needsReview: Boolean = false
)

@JsonClass(generateAdapter = true)
data class AiRequest(
    @Json(name = "text") val text: String
)

@JsonClass(generateAdapter = true)
data class AiResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "intent") val intent: String? = null,
    @Json(name = "amount") val amount: Double? = null,       // server tra null khi chat thuong
    @Json(name = "category") val category: String? = null,
    @Json(name = "transactionDate") val transactionDate: String? = null,
    @Json(name = "rawText") val rawText: String? = null,
    @Json(name = "errorMessage") val errorMessage: String? = null,
    @Json(name = "anomaly") val isAnomaly: Boolean = false,  // Jackson serialize isAnomaly thanh "anomaly"
    @Json(name = "anomalyReason") val anomalyReason: String? = null
)
