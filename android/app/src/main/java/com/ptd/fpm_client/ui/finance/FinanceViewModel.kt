package com.ptd.fpm_client.ui.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ptd.fpm_client.data.local.entities.Budget
import com.ptd.fpm_client.data.local.entities.Transaction
import com.ptd.fpm_client.data.local.entities.TransactionType
import com.ptd.fpm_client.data.local.entities.Wallet
import com.ptd.fpm_client.data.local.entities.WalletType
import com.ptd.fpm_client.data.remote.models.*
import com.ptd.fpm_client.data.repository.FinanceRepository
import com.ptd.fpm_client.data.repository.RemoteRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceViewModel(
    private val repository: FinanceRepository,
    private val remoteRepository: RemoteRepository? = null
) : ViewModel() {

    // 1. KHAI BÁO CÁC BIẾN TRẠNG THÁI (PHẢI Ở TRÊN CÙNG ĐỂ TRÁNH LỖI BIẾN NULL)
    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading

    private val _ocrResult = MutableStateFlow<OcrResponse?>(null)
    val ocrResult: StateFlow<OcrResponse?> = _ocrResult

    private val _aiResult = MutableStateFlow<AiResponse?>(null)
    val aiResult: StateFlow<AiResponse?> = _aiResult

    private val _sharedUsers = MutableStateFlow<List<WalletPermissionDto>>(emptyList())
    val sharedUsers: StateFlow<List<WalletPermissionDto>> get() = _sharedUsers

    private val _searchQuery = MutableStateFlow("")
    private val _filterCategory = MutableStateFlow<String?>(null)
    private val _filterType = MutableStateFlow<TransactionType?>(null)
    
    private val _currentMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH) + 1)
    private val _currentYear = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))

    // 2. DỮ LIỆU TỪ REPOSITORY
    val wallets: StateFlow<List<Wallet>> = repository.allWallets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalBalance: StateFlow<Double> = wallets
        .map { it.sumOf { wallet -> wallet.balance } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val transactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 3. CÁC FLOW TÍNH TOÁN
    val currentBudgets: StateFlow<List<Budget>> = combine(_currentMonth, _currentYear) { month, year ->
        repository.getBudgetsForMonth(month, year)
    }.flatMapLatest { it }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredTransactions: StateFlow<List<Transaction>> = combine(
        transactions, _searchQuery, _filterCategory, _filterType
    ) { list, query, category, type ->
        list.filter { transaction ->
            (query.isEmpty() || transaction.description.contains(query, ignoreCase = true) || transaction.category.contains(query, ignoreCase = true)) &&
            (category == null || transaction.category == category) &&
            (type == null || transaction.type == type)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incomeByMonth: StateFlow<Map<Int, Double>> = transactions.map { list ->
        list.filter { it.type == TransactionType.INCOME }
            .groupBy { 
                val cal = Calendar.getInstance().apply { timeInMillis = it.date }
                cal.get(Calendar.MONTH)
            }
            .mapValues { it.value.sumOf { tx -> tx.amount } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val expenseByMonth: StateFlow<Map<Int, Double>> = transactions.map { list ->
        list.filter { it.type == TransactionType.EXPENSE }
            .groupBy { 
                val cal = Calendar.getInstance().apply { timeInMillis = it.date }
                cal.get(Calendar.MONTH)
            }
            .mapValues { it.value.sumOf { tx -> tx.amount } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // 4. KHỐI INIT ĐẶT CUỐI CÙNG ĐỂ TRÁNH LỖI BIẾN NULL KHI MỞ APP
    init {
        syncFromServer()
    }

    // 5. CÁC HÀM CRUD (VÍ, GIAO DỊCH, NGÂN SÁCH)
    // Server truoc: server tao xong moi luu vao Room bang id cua server
    // -> id trong may luon trung id tren server (sua/xoa/chia se ve sau moi dung ban ghi).
    fun addWallet(wallet: Wallet, onResult: (String?) -> Unit = {}) {
        viewModelScope.launch {
            val remote = remoteRepository
            if (remote == null) { repository.insertWallet(wallet); onResult(null); return@launch }
            remote.createWallet(CreateWalletRequest(name = wallet.name, type = wallet.type.name, currency = "VND", initialBalance = wallet.balance, familyId = wallet.familyId))
                .onSuccess { dto ->
                    repository.insertWallet(wallet.copy(id = dto.id, userId = dto.userId, balance = dto.balance))
                    onResult(null)
                }
                .onFailure { onResult(readableError(it)) }
        }
    }

    fun updateWallet(wallet: Wallet) {
        viewModelScope.launch { repository.updateWallet(wallet) }
    }

    fun deleteWallet(wallet: Wallet) {
        viewModelScope.launch {
            repository.deleteWallet(wallet)
            remoteRepository?.deleteWallet(wallet.id)
        }
    }

    // Server truoc: server chap nhan (du tien, dung quyen) moi luu vao Room bang id cua server.
    // Server tu choi (vd 400 hu khong du tien) -> khong luu, tra loi loi cho man hinh hien thi.
    fun addTransaction(transaction: Transaction, visibility: String = "SHARED", onResult: (String?) -> Unit = {}) {
        viewModelScope.launch {
            val remote = remoteRepository
            if (remote == null) { repository.insertTransaction(transaction); onResult(null); return@launch }
            val iso = DateTimeFormatter.ISO_DATE_TIME
            // Server luu va tinh bao cao theo gio Viet Nam -> gui gio VN (khong phai UTC)
            val dateStr = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(transaction.date), VN_ZONE).withNano(0).format(iso)
            remote.createTransaction(
                CreateTransactionRequest(
                    walletId = transaction.walletId, categoryName = transaction.category,
                    type = transaction.type.name, amount = transaction.amount, currency = "VND",
                    note = transaction.description, transactionDate = dateStr, visibility = visibility
                )
            ).onSuccess { dto ->
                // insertTransaction cap nhat so du hu + ngan sach trong may giong server
                repository.insertTransaction(transaction.copy(id = dto.id, userId = dto.userId))
                _visibilityById.update { it + (dto.id to (dto.visibility ?: visibility)) }
                onResult(null)
            }.onFailure { onResult(readableError(it)) }
        }
    }

    /** Muc 1: sua giao dich. Server tinh lai so du; sau do dong bo lai hu + giao dich tu server. */
    fun updateTransaction(id: Long, transaction: Transaction, visibility: String, onResult: (String?) -> Unit = {}) {
        val remote = remoteRepository ?: run { onResult("Cần kết nối máy chủ để sửa giao dịch"); return }
        viewModelScope.launch {
            val dateStr = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(transaction.date), VN_ZONE)
                .withNano(0).format(DateTimeFormatter.ISO_DATE_TIME)
            remote.updateTransaction(id, CreateTransactionRequest(
                walletId = transaction.walletId, categoryName = transaction.category,
                type = transaction.type.name, amount = transaction.amount, currency = "VND",
                note = transaction.description, transactionDate = dateStr, visibility = visibility
            )).onSuccess {
                syncFromServer()
                onResult(null)
            }.onFailure { onResult(readableError(it)) }
        }
    }

    /** Muc 1: bat/tat hu luu len server (truoc day chi doi trong may). */
    fun toggleWalletActive(wallet: Wallet) {
        val remote = remoteRepository ?: run { updateWallet(wallet.copy(isActive = !wallet.isActive)); return }
        viewModelScope.launch {
            remote.toggleWalletActive(wallet.id)
                .onSuccess { dto -> repository.updateWallet(wallet.copy(isActive = dto.isActive)) }
                .onFailure { _syncError.value = readableError(it) }
        }
    }

    // Muc 7: muc hien thi cua tung giao dich (khong luu trong Room, lay tu server moi lan dong bo)
    private val _visibilityById = MutableStateFlow<Map<Long, String>>(emptyMap())
    val visibilityById: StateFlow<Map<Long, String>> = _visibilityById.asStateFlow()

    // Muc 3: giao dich tu ghi tu thong bao ngan hang chua xac nhan
    private val _pending = MutableStateFlow<List<TransactionDto>>(emptyList())
    val pendingTransactions: StateFlow<List<TransactionDto>> = _pending.asStateFlow()

    fun loadPending() {
        val remote = remoteRepository ?: return
        viewModelScope.launch { remote.getPendingTransactions().onSuccess { _pending.value = it } }
    }

    /** Mot cham: xac nhan nguyen trang. Co the doi hu / danh muc / muc hien thi truoc khi xac nhan. */
    fun confirmPending(
        tx: TransactionDto, walletId: Long? = null, categoryName: String? = null, visibility: String? = null,
        onResult: (String?) -> Unit = {}
    ) {
        val remote = remoteRepository ?: return
        viewModelScope.launch {
            remote.confirmTransaction(tx.id, ConfirmTransactionRequest(
                walletId = walletId?.takeIf { it != tx.walletId }, categoryName = categoryName, visibility = visibility
            )).onSuccess {
                _pending.update { list -> list.filterNot { p -> p.id == tx.id } }
                // Doi hu thi so du 2 hu doi tren server -> lay lai
                if (walletId != null && walletId != tx.walletId || categoryName != null) syncFromServer()
                visibility?.let { v -> _visibilityById.update { m -> m + (tx.id to v) } }
                onResult(null)
            }.onFailure { onResult(readableError(it)) }
        }
    }

    // Muc 7: Ví Đôi
    private val _couple = MutableStateFlow<CoupleOverviewDto?>(null)
    val coupleOverview: StateFlow<CoupleOverviewDto?> = _couple.asStateFlow()
    private val _coupleError = MutableStateFlow<String?>(null)
    val coupleError: StateFlow<String?> = _coupleError.asStateFlow()

    fun loadCoupleOverview(month: String? = null) {
        val remote = remoteRepository ?: return
        viewModelScope.launch {
            remote.getCoupleOverview(month)
                .onSuccess { _couple.value = it; _coupleError.value = null }
                .onFailure { _coupleError.value = readableError(it) }
        }
    }

    // Lay cau "message" trong body loi cua server (BaseResponse), mat mang thi bao ro
    private fun readableError(e: Throwable): String {
        if (e is java.io.IOException) return "Không kết nối được máy chủ. Kiểm tra mạng rồi thử lại."
        val raw = e.message ?: return "Có lỗi xảy ra, vui lòng thử lại."
        return runCatching { org.json.JSONObject(raw).optString("message") }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: raw
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            remoteRepository?.deleteTransaction(transaction.id)
        }
    }

    fun addBudget(budget: Budget) {
        viewModelScope.launch {
            val monthStr = String.format(Locale.US, "%02d", budget.month)
            val created = remoteRepository?.createBudget(
                CreateBudgetRequest(
                    categoryName = budget.category, amountLimit = budget.limitAmount,
                    yearMonth = "${budget.year}-$monthStr"
                )
            )?.getOrNull()
            // Luu ban cua server (id + muc da chi tinh tu giao dich) de lan dong bo sau khong bi trung
            repository.insertBudget(
                if (created != null) budget.copy(id = created.id, categoryId = created.categoryId, spentAmount = created.amountUsed)
                else budget
            )
        }
    }

    // 6. ĐỒNG BỘ VÀ AI
    fun syncFromServer() {
        val remote = remoteRepository ?: return
        viewModelScope.launch {
            try {
                _isSyncing.value = true
                val knownWalletIds = mutableSetOf<Long>()
                remote.getWallets().onSuccess { list ->
                    knownWalletIds += list.map { it.id }
                    // Server la nguon dung: xoa hu chi co trong may (tao bang id local truoc day)
                    repository.deleteWalletsNotIn(list.map { it.id })
                    list.forEach { dto ->
                        repository.insertWallet(Wallet(
                            id = dto.id, name = dto.name,
                            type = runCatching { WalletType.valueOf(dto.type) }.getOrElse { WalletType.BANK },
                            balance = dto.balance, isActive = dto.isActive, familyId = dto.familyId
                        ))
                    }
                }
                // Tai het cac trang (server gioi han 100/trang): truoc day chi lay 50 giao dich moi nhat
                // nen "Thu/Chi thang nay" va bieu do sai khi thang co nhieu giao dich
                val synced = mutableListOf<com.ptd.fpm_client.data.remote.models.TransactionDto>()
                var complete = false
                for (page in 0 until 10) {
                    val paged = remote.getTransactions(page = page, size = 100).getOrNull() ?: break
                    synced += paged.content
                    if (paged.content.isEmpty() || synced.size >= paged.totalElements) { complete = true; break }
                }
                run {
                    // Chi don khi da lay du toan bo giao dich (tranh xoa nham giao dich o trang sau)
                    if (complete) {
                        repository.deleteTransactionsNotIn(synced.map { it.id })
                    }
                    // Giao dich cua vi da xoa: bang Room co khoa ngoai toi vi -> chen se nem loi
                    // va lam dung ca dot dong bo. Bo qua nhung giao dich nay.
                    _visibilityById.value = synced.associate { it.id to (it.visibility ?: "SHARED") }
                    synced.filter { knownWalletIds.isEmpty() || it.walletId in knownWalletIds }.forEach { dto ->
                        repository.insertTransactionFromSync(Transaction(
                            id = dto.id, userId = dto.userId, walletId = dto.walletId, amount = dto.amount,
                            type = if (dto.type == "INCOME") TransactionType.INCOME else TransactionType.EXPENSE,
                            category = dto.categoryName ?: "Other", description = dto.note?.takeIf { it.isNotBlank() } ?: dto.description ?: "",
                            date = runCatching { LocalDateTime.parse(dto.transactionDate, DateTimeFormatter.ISO_DATE_TIME).atZone(VN_ZONE).toInstant().toEpochMilli() }.getOrElse { System.currentTimeMillis() }
                        ))
                    }
                }
                remote.getPendingTransactions().onSuccess { _pending.value = it }
                // Ngan sach: truoc day chi doc tu Room nen ngan sach tren server (va muc da chi) khong bao gio hien
                remote.getBudgets().onSuccess { list ->
                    val active = list.filter { it.isActive && it.yearMonth.length == 7 }
                    repository.deleteBudgetsNotIn(active.map { it.id })
                    active.forEach { dto ->
                        repository.insertBudget(Budget(
                            id = dto.id, categoryId = dto.categoryId, category = dto.categoryName,
                            limitAmount = dto.amountLimit, spentAmount = dto.amountUsed,
                            year = dto.yearMonth.substring(0, 4).toInt(),
                            month = dto.yearMonth.substring(5, 7).toInt()
                        ))
                    }
                }
            } catch (e: Exception) {
                _syncError.value = "Sync failed: ${e.message}"
            } finally { _isSyncing.value = false }
        }
    }

    private val _ocrError = MutableStateFlow<String?>(null)
    val ocrError: StateFlow<String?> = _ocrError

    /** Gui anh hoa don (JPEG da nen) len server de doc so tien va danh sach mon. */
    fun scanReceipt(jpeg: ByteArray) {
        viewModelScope.launch {
            _isAiLoading.value = true
            _ocrError.value = null
            _ocrResult.value = null
            val part = okhttp3.MultipartBody.Part.createFormData(
                "file", "receipt.jpg", jpeg.toRequestBody("image/jpeg".toMediaType())
            )
            val result = remoteRepository?.extractReceipt(part)
            if (result == null) {
                _ocrError.value = "Chưa kết nối máy chủ"
            } else {
                result.onSuccess { response ->
                    if (response.success) _ocrResult.value = response
                    else _ocrError.value = "Không đọc được hóa đơn. Hãy chụp lại rõ hơn, đủ sáng và thẳng."
                }.onFailure { _ocrError.value = it.message ?: "Không gửi được ảnh hóa đơn" }
            }
            _isAiLoading.value = false
        }
    }

    /** Da dien ket qua vao man them giao dich: xoa de lan sau khong dien lai. */
    fun clearOcrResult() {
        _ocrResult.value = null
        _ocrError.value = null
    }

    fun fillWithAi(text: String) {
        viewModelScope.launch {
            _isAiLoading.value = true
            remoteRepository?.processNlp(text)?.onSuccess { _aiResult.value = it }
            _isAiLoading.value = false
        }
    }

    fun chatWithAssistant(prompt: String) {
        viewModelScope.launch {
            _isAiLoading.value = true
            remoteRepository?.chatAi("Số dư: ${totalBalance.value}. $prompt")?.onSuccess { _aiResult.value = it }
            _isAiLoading.value = false
        }
    }

    // 7. QUẢN LÝ CHIA SẺ VÍ
    fun loadSharedUsers(walletId: Long) {
        viewModelScope.launch {
            remoteRepository?.getSharedUsers(walletId)?.onSuccess { _sharedUsers.value = it }
        }
    }

    /** Muc 2: chia se bang email nguoi nhan (server tim tai khoan theo email). Mac dinh duoc ghi giao dich. */
    fun shareWallet(walletId: Long, email: String, permissionLevel: String = "READ_WRITE") {
        viewModelScope.launch {
            remoteRepository?.shareWallet(walletId, ShareWalletRequest(email.trim(), permissionLevel))
                ?.onSuccess { _shareError.value = null; loadSharedUsers(walletId) }
                ?.onFailure { _shareError.value = it.message ?: "Không chia sẻ được. Kiểm tra email người nhận." }
        }
    }

    private val _shareError = MutableStateFlow<String?>(null)
    val shareError: StateFlow<String?> = _shareError.asStateFlow()

    fun removeShare(walletId: Long, userId: Long) {
        viewModelScope.launch {
            remoteRepository?.removeShare(walletId, userId)?.onSuccess { loadSharedUsers(walletId) }
        }
    }

    // 8. HELPERS
    private companion object { val VN_ZONE: java.time.ZoneId = java.time.ZoneId.of("Asia/Ho_Chi_Minh") }

    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setFilterType(type: TransactionType?) { _filterType.value = type }
    fun clearSyncError() { _syncError.value = null }
}
