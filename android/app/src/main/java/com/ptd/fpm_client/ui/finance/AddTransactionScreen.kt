package com.ptd.fpm_client.ui.finance

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.data.local.entities.Transaction
import com.ptd.fpm_client.data.local.entities.TransactionType
import com.ptd.fpm_client.data.local.entities.Wallet
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    viewModel: FinanceViewModel,
    onBackClick: () -> Unit,
    onScanReceiptClick: () -> Unit,
    onTransactionSuccess: (Double, String) -> Unit = { _, _ -> },
    editTransactionId: Long? = null // Muc 1: co id -> che do sua giao dich
) {
    val wallets by viewModel.wallets.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val visibilityById by viewModel.visibilityById.collectAsState()
    val editing = remember(editTransactionId, transactions) { editTransactionId?.let { id -> transactions.find { it.id == id } } }
    var visibility by remember { mutableStateOf("SHARED") }
    var prefilled by remember { mutableStateOf(false) }
    
    var amount by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf("Food") }
    var description by remember { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf<Wallet?>(null) }
    var date by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var location by remember { mutableStateOf("") }

    var walletExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = date)
    var showDatePicker by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }

    val categories = listOf("Food", "Transport", "Shopping", "Bills", "Entertainment", "Health", "Education", "Other")

    LaunchedEffect(wallets) {
        if (selectedWallet == null && wallets.isNotEmpty() && editTransactionId == null) {
            selectedWallet = wallets.first()
        }
    }

    // Sua: dien san tu giao dich dang co (mot lan)
    LaunchedEffect(editing, wallets) {
        val tx = editing ?: return@LaunchedEffect
        if (prefilled || wallets.isEmpty()) return@LaunchedEffect
        amount = if (tx.amount % 1.0 == 0.0) tx.amount.toLong().toString() else tx.amount.toString()
        selectedType = tx.type
        category = tx.category
        description = tx.description
        date = tx.date
        location = tx.location ?: ""
        selectedWallet = wallets.find { it.id == tx.walletId } ?: wallets.first()
        visibility = visibilityById[tx.id] ?: "SHARED"
        prefilled = true
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    date = datePickerState.selectedDateMillis ?: date
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Hủy") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (editTransactionId != null) "Sửa giao dịch" else "Thêm giao dịch", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(androidx.compose.foundation.rememberScrollState()) // co dong loi van cuon toi nut Luu
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Transaction Type Toggle
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedType == TransactionType.EXPENSE,
                    onClick = {
                        if (selectedType != TransactionType.EXPENSE) category = "Food"
                        selectedType = TransactionType.EXPENSE
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text("Khoản chi")
                }
                SegmentedButton(
                    selected = selectedType == TransactionType.INCOME,
                    onClick = {
                        if (selectedType != TransactionType.INCOME) category = "Other"
                        selectedType = TransactionType.INCOME
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text("Khoản thu")
                }
            }

            // AI & Scan Action Buttons (an trong MVP, xem FeatureFlags)
            if (com.ptd.fpm_client.FeatureFlags.AI || com.ptd.fpm_client.FeatureFlags.OCR) Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (com.ptd.fpm_client.FeatureFlags.OCR) OutlinedButton(
                    onClick = onScanReceiptClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Quét hóa đơn")
                }
                if (com.ptd.fpm_client.FeatureFlags.AI) OutlinedButton(
                    onClick = { 
                        if (description.isNotBlank()) viewModel.fillWithAi(description)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("AI Tự điền")
                }
            }

            val ocrResult by viewModel.ocrResult.collectAsState()
            val aiResult by viewModel.aiResult.collectAsState()

            LaunchedEffect(ocrResult) {
                ocrResult?.let {
                    // Hoa don la khoan chi; nguoi dung kiem tra/sua cac o nay truoc khi luu
                    selectedType = TransactionType.EXPENSE
                    com.ptd.fpm_client.ui.ai.receiptAmount(it)?.let { total ->
                        amount = if (total % 1.0 == 0.0) total.toLong().toString() else total.toString()
                    }
                    location = it.merchantName ?: location
                    com.ptd.fpm_client.ui.ai.receiptNote(it).takeIf { note -> note.isNotBlank() }?.let { note -> description = note }
                    category = "Shopping" // Default
                    viewModel.clearOcrResult()
                }
            }

            LaunchedEffect(aiResult) {
                aiResult?.let {
                    amount = it.amount?.takeIf { a -> a > 0 }?.toString() ?: amount
                    category = it.category ?: category
                    description = it.rawText ?: description
                }
            }

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it; saveError = null },
                label = { Text("Số tiền") },
                prefix = { Text("đ ") },
                trailingIcon = {
                    IconButton(onClick = { showCalculator = true }) {
                        Icon(Icons.Default.Calculate, contentDescription = "Calculator")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Wallet Selection
            ExposedDropdownMenuBox(
                expanded = walletExpanded,
                onExpandedChange = { walletExpanded = !walletExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedWallet?.name ?: "Chọn ví",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Ví") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = walletExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = walletExpanded,
                    onDismissRequest = { walletExpanded = false }
                ) {
                    wallets.forEach { wallet ->
                        DropdownMenuItem(
                            text = { Text(wallet.name) },
                            onClick = {
                                selectedWallet = wallet
                                walletExpanded = false
                            }
                        )
                    }
                }
            }

            // Category Selection
            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Danh mục") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(date)),
                onValueChange = {},
                readOnly = true,
                label = { Text("Ngày") },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.DateRange, contentDescription = "Select Date")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Địa điểm (không bắt buộc)") },
                leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Ghi chú") },
                modifier = Modifier.fillMaxWidth()
            )

            VisibilitySelector(value = visibility, onChange = { visibility = it }, modifier = Modifier.fillMaxWidth())

            Spacer(modifier = Modifier.weight(1f))

            saveError?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
            }

            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    selectedWallet?.let { wallet ->
                        // So tien khong hop le -> khong luu (truoc day luu voi so tien 0)
                        if (amt <= 0.0) {
                            saveError = "Số tiền không hợp lệ"
                            return@let
                        }
                        // Cach A: ghi tay khong duoc chi vuot so tien trong hu (BR-WALLET-02, BR-TXN-02)
                        // Khi sua, so tien cu da tru khoi hu nay se duoc hoan lai truoc
                        val refund = editing?.takeIf { it.walletId == wallet.id && it.type == TransactionType.EXPENSE }?.amount ?: 0.0
                        if (selectedType == TransactionType.EXPENSE && amt > wallet.balance + refund) {
                            val left = String.format(java.util.Locale.forLanguageTag("vi-VN"), "%,.0f", wallet.balance)
                            saveError = "Hũ \"${wallet.name}\" không đủ tiền (còn $left đ). Hãy chọn hũ khác hoặc chuyển thêm tiền vào hũ."
                            return@let
                        }
                        saveError = null
                        saving = true
                        val tx = Transaction(
                            walletId = wallet.id,
                            amount = amt,
                            type = selectedType,
                            category = category,
                            description = description,
                            date = date,
                            location = if (location.isBlank()) null else location
                        )
                        val done: (String?) -> Unit = { err ->
                            saving = false
                            if (err == null) onTransactionSuccess(amt, category) else saveError = err
                        }
                        if (editTransactionId != null) viewModel.updateTransaction(editTransactionId, tx, visibility, done)
                        else viewModel.addTransaction(tx, visibility, done)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = amount.isNotBlank() && selectedWallet != null && !saving
            ) {
                Text(if (saving) "Đang lưu..." else "Lưu giao dịch", fontSize = 18.sp)
            }
        }
    }

    if (showCalculator) {
        ModalBottomSheet(
            onDismissRequest = { showCalculator = false },
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer
        ) {
            com.ptd.fpm_client.ui.components.CalculatorPad(
                onValueChange = { amount = it },
                onConfirm = { showCalculator = false }
            )
        }
    }
}
