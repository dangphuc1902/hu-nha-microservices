package com.ptd.fpm_client.ui.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Shield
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
import com.ptd.fpm_client.ui.theme.PrimaryTeal
import com.ptd.fpm_client.ui.theme.AccentPink
import com.ptd.fpm_client.ui.theme.ColorExpense

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletPermissionScreen(
    walletId: Long,
    viewModel: FinanceViewModel,
    onBackClick: () -> Unit
) {
    val wallets by viewModel.wallets.collectAsState()
    val sharedUsers by viewModel.sharedUsers.collectAsState()
    val shareError by viewModel.shareError.collectAsState()
    
    val wallet = wallets.find { it.id == walletId }
    var targetEmailOrId by remember { mutableStateOf("") }

    LaunchedEffect(walletId) {
        viewModel.loadSharedUsers(walletId)
    }

    AtmosphericBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Phân quyền ví", color = com.ptd.fpm_client.ui.theme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = com.ptd.fpm_client.ui.theme.TextPrimary)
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
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Heading Box
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Box(
                                    modifier = Modifier.size(44.dp).clip(CircleShape).background(PrimaryTeal.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Shield, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(22.dp))
                                }
                                Column {
                                    Text(wallet.name, color = com.ptd.fpm_client.ui.theme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text("Quản lý danh sách thành viên được truy cập ví", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f), fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Add Share member
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("CHIA SẺ TRUY CẬP MỚI", color = PrimaryTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = targetEmailOrId,
                                    onValueChange = { targetEmailOrId = it },
                                    placeholder = { Text("Email người nhận", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.25f)) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PrimaryTeal,
                                        unfocusedBorderColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f),
                                        focusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary,
                                        unfocusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary
                                    ),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    onClick = {
                                        if (android.util.Patterns.EMAIL_ADDRESS.matcher(targetEmailOrId.trim()).matches()) {
                                            viewModel.shareWallet(walletId, targetEmailOrId)
                                            targetEmailOrId = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(56.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add", tint = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                            shareError?.let {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(it, color = ColorExpense, fontSize = 13.sp)
                            }
                        }
                    }

                    // Shared Users List
                    item {
                        Text(
                            text = "Danh sách được chia sẻ",
                            color = com.ptd.fpm_client.ui.theme.TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    if (sharedUsers.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth().height(100.dp)) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Chưa chia sẻ ví này cho ai.", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f), fontSize = 13.sp)
                                }
                            }
                        }
                    } else {
                        items(sharedUsers) { permission ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Box(
                                            modifier = Modifier.size(36.dp).clip(CircleShape).background(AccentPink.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Group, contentDescription = null, tint = AccentPink, modifier = Modifier.size(18.dp))
                                        }
                                        Column {
                                            Text("Thành viên ID: ${permission.userId}", color = com.ptd.fpm_client.ui.theme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text(
                                                text = "Quyền hạn: ${permission.permissionLevel}",
                                                color = PrimaryTeal,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }

                                    IconButton(onClick = { viewModel.removeShare(walletId, permission.userId) }) {
                                        Icon(
                                            imageVector = Icons.Default.RemoveCircleOutline,
                                            contentDescription = "Remove Access",
                                            tint = ColorExpense
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(30.dp)) }
                }
            }
        }
    }
}
