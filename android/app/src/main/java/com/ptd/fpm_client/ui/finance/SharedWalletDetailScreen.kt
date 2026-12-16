package com.ptd.fpm_client.ui.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.ui.components.AtmosphericBackground
import com.ptd.fpm_client.ui.components.GlassCard
import com.ptd.fpm_client.ui.auth.AuthViewModel
import com.ptd.fpm_client.ui.components.AvatarStack
import com.ptd.fpm_client.ui.components.BalanceText
import com.ptd.fpm_client.ui.components.TransactionRow
import com.ptd.fpm_client.ui.theme.PrimaryTeal
import com.ptd.fpm_client.ui.theme.AccentPink
import com.ptd.fpm_client.ui.theme.ColorIncome
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedWalletDetailScreen(
    walletId: Long,
    viewModel: FinanceViewModel,
    authViewModel: AuthViewModel,
    onBackClick: () -> Unit,
    onManagePermissionsClick: (Long) -> Unit
) {
    val wallets by viewModel.wallets.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val sharedUsers by viewModel.sharedUsers.collectAsState()
    val userProfile by authViewModel.userProfile.collectAsState()
    val currentUserId = userProfile?.id?.toLongOrNull() ?: 0L
    
    val wallet = wallets.find { it.id == walletId }
    val walletTransactions = transactions.filter { it.walletId == walletId }

    LaunchedEffect(walletId) {
        viewModel.loadSharedUsers(walletId)
    }

    AtmosphericBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(wallet?.name ?: "Ví liên kết", color = com.ptd.fpm_client.ui.theme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = com.ptd.fpm_client.ui.theme.TextPrimary)
                        }
                    },
                    actions = {
                        IconButton(onClick = { onManagePermissionsClick(walletId) }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings Permissions", tint = PrimaryTeal)
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            if (wallet == null) {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryTeal)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Wallet Balance
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier.size(50.dp).clip(CircleShape).background(PrimaryTeal.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Group, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(24.dp))
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("SỐ DƯ VÍ CHUNG", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                BalanceText(
                                    amount = wallet.balance,
                                    color = com.ptd.fpm_client.ui.theme.TextPrimary,
                                    style = LocalTextStyle.current.copy(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                // Shared users avatars stack
                                val avatarNames = mutableListOf<String>()
                                val ownerName = if (wallet.userId == currentUserId) {
                                    userProfile?.username ?: "Tôi"
                                } else {
                                    "Chủ ví"
                                }
                                avatarNames.add(ownerName)
                                sharedUsers.forEach {
                                    avatarNames.add(it.userName ?: it.userEmail ?: "Thành viên")
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AvatarStack(names = avatarNames, avatarSize = 28.dp)
                                    val countText = if (sharedUsers.isEmpty()) {
                                        "Chưa chia sẻ với thành viên nào"
                                    } else {
                                        "Được chia sẻ với ${sharedUsers.size} thành viên"
                                    }
                                    Text(countText, color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.6f), fontSize = 12.sp)
                                }
                            }
                        }
                    }
 
                    // Quick contribution summary card
                    item {
                        val expenses = walletTransactions.filter { it.type == com.ptd.fpm_client.data.local.entities.TransactionType.EXPENSE }
                        val contributionsMap = expenses.groupBy { it.userId }
                            .mapValues { entry -> entry.value.sumOf { it.amount } }

                        // Construct contributors list
                        data class Contributor(val name: String, val amount: Double, val color: Color)
                        val contributorsList = mutableListOf<Contributor>()

                        // 1. Owner
                        val ownerLabel = if (wallet.userId == currentUserId) {
                            "${userProfile?.username ?: "Tôi"} (Chủ hộ)"
                        } else {
                            "Chủ ví (Chủ hộ)"
                        }
                        contributorsList.add(
                            Contributor(
                                ownerLabel,
                                contributionsMap[wallet.userId] ?: 0.0,
                                AccentPink
                            )
                        )

                        // 2. Shared Users
                        val memberColors = listOf(PrimaryTeal, Color.Yellow, Color(0xFF2196F3), Color(0xFF4CAF50), Color(0xFF9C27B0))
                        sharedUsers.forEachIndexed { index, user ->
                            val color = memberColors.getOrElse(index) { Color.Gray }
                            contributorsList.add(
                                Contributor(
                                    "${user.userName ?: user.userEmail ?: "Thành viên"} (Thành viên)",
                                    contributionsMap[user.userId] ?: 0.0,
                                    color
                                )
                            )
                        }

                        // 3. Other contributors (if any)
                        var otherIndex = 0
                        contributionsMap.forEach { (uid, amt) ->
                            if (uid != wallet.userId && sharedUsers.none { it.userId == uid }) {
                                val color = memberColors.getOrElse(sharedUsers.size + otherIndex) { Color.Gray }
                                contributorsList.add(
                                    Contributor(
                                        "Thành viên khác",
                                        amt,
                                        color
                                    )
                                )
                                otherIndex++
                            }
                        }

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("ĐÓNG GÓP TIÊU DÙNG", color = PrimaryTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            contributorsList.forEachIndexed { index, contributor ->
                                ContributionRow(contributor.name, contributor.amount, contributor.color)
                                if (index < contributorsList.lastIndex) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                    }

                    // Transactions header
                    item {
                        Text(
                            text = "Lịch sử chi tiêu của ví",
                            color = com.ptd.fpm_client.ui.theme.TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    // Wallet specific transactions list
                    if (walletTransactions.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Chưa có giao dịch nào từ ví này", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f), fontSize = 13.sp)
                                }
                            }
                        }
                    } else {
                        items(walletTransactions) { tx ->
                            val formattedDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(tx.date))
                            TransactionRow(
                                categoryName = tx.category,
                                note = tx.description,
                                amount = tx.amount,
                                type = tx.type.name,
                                walletName = wallet.name,
                                dateStr = formattedDate
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(30.dp)) }
                }
            }
        }
    }
}

@Composable
fun ContributionRow(name: String, amount: Double, color: Color) {
    val formatter = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
            Text(name, color = com.ptd.fpm_client.ui.theme.TextPrimary, fontSize = 13.sp)
        }
        Text(formatter.format(amount), color = ColorIncome, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}
