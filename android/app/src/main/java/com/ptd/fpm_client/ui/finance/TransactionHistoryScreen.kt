package com.ptd.fpm_client.ui.finance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.data.local.entities.TransactionType
import com.ptd.fpm_client.ui.components.GlassCard
import com.ptd.fpm_client.ui.components.TransactionRow
import com.ptd.fpm_client.ui.theme.AccentPink
import com.ptd.fpm_client.ui.theme.ColorExpense
import com.ptd.fpm_client.ui.theme.ColorIncome
import com.ptd.fpm_client.ui.theme.DarkBackgroundStart
import com.ptd.fpm_client.ui.theme.PrimaryTeal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryScreen(
    viewModel: FinanceViewModel,
    onBackClick: () -> Unit,
    onTransactionClick: (Long) -> Unit = {}
) {
    val transactions by viewModel.filteredTransactions.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<com.ptd.fpm_client.data.local.entities.Transaction?>(null) }

    pendingDelete?.let { transaction ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Xóa giao dịch?") },
            text = { Text("Số dư ví sẽ được hoàn lại. Không thể hoàn tác thao tác này.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTransaction(transaction)
                    pendingDelete = null
                }) { Text("Xóa", color = ColorExpense) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Hủy") }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DarkBackgroundStart, com.ptd.fpm_client.ui.theme.DarkBackgroundEnd)
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Lịch sử giao dịch",
                            fontWeight = FontWeight.ExtraBold,
                            color = com.ptd.fpm_client.ui.theme.TextPrimary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = com.ptd.fpm_client.ui.theme.TextPrimary
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showFilters = !showFilters }) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Bộ lọc",
                                tint = if (showFilters) PrimaryTeal else com.ptd.fpm_client.ui.theme.TextPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Glassmorphic Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        viewModel.setSearchQuery(it)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text("Tìm kiếm giao dịch...", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.3f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                viewModel.setSearchQuery("")
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Xóa", tint = com.ptd.fpm_client.ui.theme.TextPrimary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary,
                        unfocusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary,
                        focusedBorderColor = PrimaryTeal,
                        unfocusedBorderColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f)
                    )
                )

                if (showFilters) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        FilterSection(viewModel)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (transactions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Không tìm thấy giao dịch nào",
                            color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(transactions) { transaction ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    TransactionRow(
                                        categoryName = transaction.category,
                                        note = transaction.description,
                                        amount = transaction.amount,
                                        type = transaction.type.name,
                                        walletName = wallets.find { it.id == transaction.walletId }?.name ?: "Ví #${transaction.walletId}",
                                        dateStr = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(transaction.date)),
                                        onClick = { onTransactionClick(transaction.id) }
                                    )
                                }
                                
                                Spacer(modifier = Modifier.width(8.dp))
                                
                                IconButton(
                                    onClick = { pendingDelete = transaction },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(ColorExpense.copy(alpha = 0.12f), CircleShape)
                                        .border(BorderStroke(1.dp, ColorExpense.copy(alpha = 0.25f)), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Xóa",
                                        tint = ColorExpense,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterSection(viewModel: FinanceViewModel) {
    var selectedType by remember { mutableStateOf<TransactionType?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Lọc theo loại giao dịch",
            fontWeight = FontWeight.Bold,
            color = com.ptd.fpm_client.ui.theme.TextPrimary,
            fontSize = 13.sp
        )
        
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                null to "Tất cả",
                TransactionType.INCOME to "Thu nhập",
                TransactionType.EXPENSE to "Chi tiêu"
            )
            
            filters.forEach { (type, label) ->
                val isSelected = selectedType == type
                val chipBg = if (isSelected) PrimaryTeal else com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.05f)
                val chipText = if (isSelected) Color.Black else com.ptd.fpm_client.ui.theme.TextPrimary
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(chipBg)
                        .clickable {
                            selectedType = type
                            viewModel.setFilterType(type)
                        }
                        .border(
                            BorderStroke(
                                1.dp,
                                if (isSelected) PrimaryTeal else com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f)
                            ),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = chipText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
