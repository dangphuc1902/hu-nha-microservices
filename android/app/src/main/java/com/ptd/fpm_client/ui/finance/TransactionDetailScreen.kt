package com.ptd.fpm_client.ui.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ptd.fpm_client.ui.components.AtmosphericBackground
import com.ptd.fpm_client.ui.components.GlassCard
import com.ptd.fpm_client.ui.theme.PrimaryTeal
import com.ptd.fpm_client.ui.theme.AccentPink
import com.ptd.fpm_client.ui.theme.ColorIncome
import com.ptd.fpm_client.ui.theme.ColorExpense
import com.ptd.fpm_client.ui.theme.ColorTransfer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    transactionId: Long,
    viewModel: FinanceViewModel,
    onBackClick: () -> Unit,
    onEditClick: (Long) -> Unit = {}
) {
    val transactions by viewModel.transactions.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    
    val tx = transactions.find { it.id == transactionId }
    val wallet = wallets.find { it.id == tx?.walletId }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm && tx != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Xóa giao dịch?") },
            text = { Text("Số dư ví sẽ được hoàn lại. Không thể hoàn tác thao tác này.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.deleteTransaction(tx)
                    onBackClick()
                }) { Text("Xóa", color = ColorExpense) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Hủy") }
            }
        )
    }

    AtmosphericBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Chi tiết Giao dịch", color = com.ptd.fpm_client.ui.theme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = com.ptd.fpm_client.ui.theme.TextPrimary)
                        }
                    },
                    actions = {
                        if (tx != null) {
                            IconButton(onClick = { onEditClick(tx.id) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Sửa", tint = PrimaryTeal)
                            }
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ColorExpense)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            if (tx == null) {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("Giao dịch không tồn tại hoặc đã bị xóa.", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f))
                }
            } else {
                val isIncome = tx.type.name.uppercase() == "INCOME"
                val amountColor = if (isIncome) ColorIncome else ColorExpense
                val sign = if (isIncome) "+" else "-"
                
                val formattedDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(tx.date))
                val currencyFormat = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Category Icon & Amount
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 16.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(64.dp).clip(CircleShape).background(amountColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Paid, contentDescription = null, tint = amountColor, modifier = Modifier.size(32.dp))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(tx.category.uppercase(), color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.6f), fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$sign${currencyFormat.format(tx.amount)}",
                                color = amountColor,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Main info glass card
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            DetailRow("Tài khoản / Ví", wallet?.name ?: "Ví cá nhân")
                            Spacer(modifier = Modifier.height(12.dp))
                            DetailRow("Thời gian", formattedDate)
                            Spacer(modifier = Modifier.height(12.dp))
                            DetailRow("Loại giao dịch", if (isIncome) "Thu nhập" else "Khoản chi")
                            Spacer(modifier = Modifier.height(12.dp))
                            DetailRow("Ghi chú", tx.description.ifEmpty { "Không có ghi chú" })
                        }
                    }

                    // Da go the "Hoa don dinh kem": truoc day luon hien 1 anh mau tai tu URL ben ngoai kem dong
                    // "Da quet thanh cong bang AI OCR" cho MOI giao dich, du giao dich khong co hoa don nao.

                    item { Spacer(modifier = Modifier.height(30.dp)) }
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f), fontSize = 13.sp)
        Text(value, color = com.ptd.fpm_client.ui.theme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.End)
    }
}
