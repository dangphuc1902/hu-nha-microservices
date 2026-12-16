package com.ptd.fpm_client.ui.ai

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.ptd.fpm_client.data.remote.models.OcrResponse
import com.ptd.fpm_client.data.remote.models.ReceiptItemDto
import com.ptd.fpm_client.ui.finance.FinanceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.util.Locale

private val vnd: NumberFormat = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"))
private fun money(value: Double?) = value?.let { "${vnd.format(it)} đ" } ?: "—"

/**
 * Quet hoa don: chup anh (app camera he thong) hoac chon anh, gui server doc,
 * hien so tong + danh sach mon de nguoi dung kiem tra, roi dien vao man them giao dich.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScannerScreen(
    viewModel: FinanceViewModel,
    onConfirmTransaction: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ocrResult by viewModel.ocrResult.collectAsState()
    val ocrError by viewModel.ocrError.collectAsState()
    val isScanning by viewModel.isAiLoading.collectAsState()
    var localError by remember { mutableStateOf<String?>(null) }
    // Giu qua luc mo app camera (Activity co the bi he thong thu hoi)
    var photoUri by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Uri?>(null) }

    // Ket qua cu (lan quet truoc) khong duoc hien lai
    LaunchedEffect(Unit) { viewModel.clearOcrResult() }

    fun scan(uri: Uri) {
        localError = null
        scope.launch {
            val jpeg = withContext(Dispatchers.IO) { runCatching { ReceiptImage.loadCompressed(context, uri) }.getOrNull() }
            if (jpeg == null) localError = "Không đọc được ảnh, hãy thử ảnh khác"
            else viewModel.scanReceipt(jpeg)
        }
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = photoUri
        if (saved && uri != null) scan(uri)
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scan(uri)
    }

    fun openCamera() {
        val file = File(context.cacheDir, "receipt_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        photoUri = uri
        runCatching { takePicture.launch(uri) }.onFailure { localError = "Không mở được camera" }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quét hóa đơn", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val result = ocrResult
            when {
                isScanning -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text("Đang đọc hóa đơn…")
                    }
                }
                result != null -> ReceiptResult(result, Modifier.weight(1f))
                else -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        "Chụp toàn bộ hóa đơn, đặt thẳng, đủ sáng.\nỨng dụng sẽ đọc tổng tiền và các món để bạn kiểm tra trước khi lưu.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            (localError ?: ocrError)?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
            }

            if (result != null && !isScanning) {
                Button(onClick = onConfirmTransaction, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Dùng kết quả này")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { openCamera() }, enabled = !isScanning, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (result == null) "Chụp ảnh" else "Chụp lại")
                }
                OutlinedButton(
                    onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    enabled = !isScanning,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Chọn ảnh")
                }
            }
        }
    }
}

@Composable
private fun ReceiptResult(result: OcrResponse, modifier: Modifier) {
    val reviewCount = result.items.count { it.needsReview }
    LazyColumn(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(result.merchantName ?: "Cửa hàng không xác định", fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Tổng tiền: ${money(receiptAmount(result))}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        if (result.itemsMatchTotal == false || reviewCount > 0) {
            item {
                Row(
                    Modifier.fillMaxWidth().background(Color(0x33FFB300), RoundedCornerShape(12.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFFB300))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (result.itemsMatchTotal == false) "Tổng các món không khớp tổng in trên hóa đơn. Hãy kiểm tra lại số tiền trước khi lưu."
                        else "Có $reviewCount món có thể đọc sai (đánh dấu ⚠). Hãy kiểm tra lại.",
                        fontSize = 13.sp
                    )
                }
            }
        }
        if (result.items.isEmpty()) {
            item { Text("Không tách được danh sách món, chỉ đọc được tổng tiền.", fontSize = 13.sp) }
        }
        items(result.items) { ReceiptItemRow(it) }
    }
}

@Composable
private fun ReceiptItemRow(item: ReceiptItemDto) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text((if (item.needsReview) "⚠ " else "") + item.name, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (item.quantity != null) {
                Text("${item.quantity} × ${money(item.unitPrice)}", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(money(item.amount), fontWeight = FontWeight.Bold)
    }
}
